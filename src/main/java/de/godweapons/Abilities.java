package de.godweapons;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Abilities {
    private static final ResourceKey<DamageType> SHOCKWAVE_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, GodWeapons.id("shockwave"));

    private record Freeze(LivingEntity target, Vec3 pos, float yRot, float xRot, long end) {}
    private record Crush(ServerPlayer caster, ServerLevel level, Vec3 center, long end) {}

    private static final class State {
        ServerLevel level;
        Vec3 lastPos = Vec3.ZERO;
        double peakY;
        boolean airborne;
        final boolean[] cooling = new boolean[Cooldowns.SLOTS];
        boolean jumped;
        float healed;
        long healWindow;
        long berserkSound;
    }

    private static final Map<UUID, Freeze> FROZEN = new HashMap<>();
    private static final List<Crush> CRUSHES = new ArrayList<>();
    private static final Map<UUID, State> STATES = new HashMap<>();

    public static boolean isFrozen(Entity e) {
        Freeze f = FROZEN.get(e.getUUID());
        return f != null && f.target == e && e.isAlive();
    }

    // ---------- helpers ----------

    private static Weapon weaponOf(ItemStack stack) {
        return stack.getItem() instanceof GodWeapon item ? item.weapon() : null;
    }

    public static boolean holds(LivingEntity e, Weapon w) {
        return weaponOf(e.getMainHandItem()) == w || weaponOf(e.getOffhandItem()) == w;
    }

    private static HitResult blockRay(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        return p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
    }

    private static List<LivingEntity> nearby(ServerPlayer caster, ServerLevel level, Vec3 c, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r),
                e -> Targeting.valid(caster, e) && e.position().distanceTo(c) <= r);
    }

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    private static void sync(ServerPlayer p) {
        MinecraftServer s = p.level().getServer();
        List<Integer> left = new ArrayList<>();
        for (int i = 0; i < Cooldowns.SLOTS; i++) left.add(Cooldowns.remaining(s, p.getUUID(), i));
        ServerPlayNetworking.send(p, new Payloads.Cooldowns(left));
    }

    // ---------- activation ----------

    public static void activate(ServerPlayer p, int kind) {
        if (!p.isAlive() || p.isSpectator() || isFrozen(p)) return;
        if (kind == 1) {
            if (Gear.fullSet(p) && ready(p, Cooldowns.SONIC, 1200)) sonicBoom(p, p.level());
            return;
        }
        if (kind == 2) {
            if (Gear.holdsShield(p) && ready(p, Cooldowns.SHIELD, 600)) shockwave(p, p.level());
            return;
        }
        Weapon w = weaponOf(p.getMainHandItem());
        if (w == null) w = weaponOf(p.getOffhandItem());
        if (w == null) return;

        ServerLevel level = p.level();
        MinecraftServer server = level.getServer();
        if (Cooldowns.remaining(server, p.getUUID(), w.ordinal()) > 0) {
            sync(p);
            return;
        }
        boolean used = switch (w) {
            case SWORD -> timeFreeze(p, level);
            case AXE -> gravityCrush(p, level);
            case MACE -> skyfall(p, level);
            case SPEAR -> lightning(p, level);
        };
        if (!used) {
            p.displayClientMessage(Component.translatable("message.godweapons.no_target"), true);
            return;
        }
        Cooldowns.start(server, p.getUUID(), w.ordinal(), w.cooldownTicks);
        sync(p);
    }

    private static boolean ready(ServerPlayer p, int slot, int ticks) {
        MinecraftServer server = p.level().getServer();
        boolean free = Cooldowns.remaining(server, p.getUUID(), slot) <= 0;
        if (free) Cooldowns.start(server, p.getUUID(), slot, ticks);
        sync(p);
        return free;
    }

    private static void sonicBoom(ServerPlayer p, ServerLevel level) {
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        double length = blockRay(p, 20).getLocation().distanceTo(eye);
        Vec3 side = dir.cross(Math.abs(dir.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(dir).normalize();
        for (double d = 1.5; d <= length; d += 1.2) {
            Vec3 c = eye.add(dir.scale(d));
            Fx.burst(level, GodWeapons.SPARK, c, 2, 0.05, 0);
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16;
                Vec3 pos = c.add(side.scale(Math.cos(a) * 0.9)).add(up.scale(Math.sin(a) * 0.9));
                Fx.burst(level, i % 2 == 0 ? Fx.GOLD : Fx.BLACK, pos, 1, 0, 0);
            }
        }
        Fx.sound(level, p.position(), GodWeapons.SONIC, 2.5F, 1.0F);
        for (LivingEntity e : nearby(p, level, eye, length + 1)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double along = to.dot(dir);
            if (along < 0 || along > length + 1 || to.subtract(dir.scale(along)).length() > 1.5) continue;
            if (e.hurtServer(level, level.damageSources().sonicBoom(p), 10.0F)) {
                e.push(dir.x * 1.5, 0.4, dir.z * 1.5);
                e.hurtMarked = true;
            }
        }
    }

    private static void shockwave(ServerPlayer p, ServerLevel level) {
        Vec3 c = p.position();
        Fx.sound(level, c, GodWeapons.SHOCKWAVE, 2.0F, 1.0F);
        for (double r = 1.5; r <= 6; r += 1.5) {
            Fx.ring(level, Fx.GOLD, c.add(0, 0.3, 0), r, 0);
            Fx.ring(level, Fx.BLACK, c.add(0, 0.8, 0), r - 0.7, 0.2);
        }
        DamageSource source = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
                .getOrThrow(SHOCKWAVE_DAMAGE), p);
        for (LivingEntity e : nearby(p, level, c, 6)) {
            e.hurtServer(level, source, 2.0F); // always exactly one heart
            knockAway(e, c, 1.6);
        }
    }

    private static void knockAway(LivingEntity e, Vec3 from, double strength) {
        Vec3 away = e.position().subtract(from);
        away = new Vec3(away.x, 0, away.z).normalize().scale(strength);
        e.setDeltaMovement(away.x, 0.6, away.z);
        e.hurtMarked = true;
    }

    public static void doubleJump(ServerPlayer p) {
        State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        if (s.jumped || p.onGround() || !p.isAlive() || p.isSpectator() || isFrozen(p)
                || !Gear.wears(p, EquipmentSlot.FEET, Gear.BOOTS)) return;
        s.jumped = true;
        s.airborne = false; // fall height counts from the second jump
        p.resetFallDistance();
        ServerLevel level = p.level();
        Fx.sound(level, p.position(), GodWeapons.DOUBLE_JUMP, 0.8F, 1.0F);
        Fx.ring(level, Fx.GOLD, p.position(), 0.8, 0);
        Fx.burst(level, GodWeapons.VOID, p.position(), 12, 0.3, 0.02);
    }

    /** God Totem: replaces death while held in a hand. */
    private static boolean allowDeath(LivingEntity victim, DamageSource source, float amount) {
        if (!(victim instanceof ServerPlayer p) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        ItemStack totem = p.getMainHandItem().is(Gear.TOTEM) ? p.getMainHandItem() : p.getOffhandItem();
        if (!totem.is(Gear.TOTEM)) return true;
        totem.shrink(1);
        ServerLevel level = p.level();
        for (var effect : List.of(MobEffects.WEAKNESS, MobEffects.SLOWNESS, MobEffects.POISON, MobEffects.JUMP_BOOST,
                MobEffects.INVISIBILITY, MobEffects.SLOW_FALLING, MobEffects.HUNGER)) {
            p.removeEffect(effect);
        }
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(20);
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 800, 0));
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0));
        p.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1));
        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 3));
        p.clearFire();
        Vec3 c = p.position();
        for (LivingEntity e : nearby(p, level, c, 6)) knockAway(e, c, 1.8);
        Fx.sound(level, c, GodWeapons.TOTEM_SOUND, 2.0F, 1.0F);
        Fx.burst(level, GodWeapons.SPARK, c.add(0, 1, 0), 100, 0.5, 0.5);
        new TeleportRandomlyConsumeEffect().apply(level, new ItemStack(Gear.TOTEM), p);
        p.resetFallDistance();
        ServerPlayNetworking.send(p, new Payloads.Totem());
        return false;
    }

    private static boolean timeFreeze(ServerPlayer p, ServerLevel level) {
        LivingEntity t = Targeting.find(p);
        if (t == null) return false;
        t.stopRiding();
        t.setDeltaMovement(Vec3.ZERO);
        FROZEN.put(t.getUUID(), new Freeze(t, t.position(), t.getYRot(), t.getXRot(), now(level.getServer()) + 100));
        Fx.sound(level, t.position(), GodWeapons.TIME_FREEZE, 1.5F, 1.0F);
        Fx.burst(level, GodWeapons.SPARK, t.position().add(0, 1, 0), 60, 0.6, 0.15);
        return true;
    }

    private static boolean gravityCrush(ServerPlayer p, ServerLevel level) {
        Vec3 center = blockRay(p, 10).getLocation();
        // Pull the point slightly back so it is not inside a wall.
        center = center.subtract(p.getLookAngle().scale(0.6));
        CRUSHES.add(new Crush(p, level, center, now(level.getServer()) + 60));
        Fx.sound(level, center, GodWeapons.GRAVITY_CRUSH, 1.5F, 1.0F);
        Fx.burst(level, GodWeapons.VOID, center, 80, 1.0, 0.1);
        return true;
    }

    private static boolean skyfall(ServerPlayer p, ServerLevel level) {
        p.stopRiding();
        p.setDeltaMovement(p.getDeltaMovement().x, 2.2, p.getDeltaMovement().z);
        p.hurtMarked = true;
        ServerPlayNetworking.send(p, new Payloads.Skyfall(200));
        Fx.sound(level, p.position(), GodWeapons.SKYFALL, 1.5F, 1.0F);
        Fx.ring(level, Fx.GOLD, p.position(), 2.0, 0);
        Fx.burst(level, GodWeapons.VOID, p.position(), 50, 0.5, 0.2);
        return true;
    }

    private static boolean lightning(ServerPlayer p, ServerLevel level) {
        LivingEntity t = Targeting.find(p);
        if (t == null) return false;
        Vec3 pos = t.position();
        Fx.bolt(level, pos);
        Fx.sound(level, pos, GodWeapons.LIGHTNING, 3.0F, 1.0F);
        Fx.burst(level, GodWeapons.SPARK, pos.add(0, 1, 0), 80, 0.3, 0.4);
        t.hurtServer(level, level.damageSources().playerAttack(p), 36.0F);
        if (t.isAlive()) t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 140, 0), p);
        return true;
    }

    // ---------- events ----------

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            FROZEN.clear();
            CRUSHES.clear();
            STATES.clear();
            Cooldowns.load(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(Cooldowns::save);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            STATES.remove(handler.player.getUUID());
            FROZEN.remove(handler.player.getUUID());
        });
        ServerTickEvents.END_SERVER_TICK.register(Abilities::tick);

        // Frozen players cannot attack or interact.
        AttackEntityCallback.EVENT.register((p, level, hand, entity, hit) -> blockIfFrozen(p));
        UseEntityCallback.EVENT.register((p, level, hand, entity, hit) -> blockIfFrozen(p));
        AttackBlockCallback.EVENT.register((p, level, hand, pos, dir) -> blockIfFrozen(p));
        UseBlockCallback.EVENT.register((p, level, hand, hit) -> blockIfFrozen(p));
        UseItemCallback.EVENT.register((p, level, hand) -> blockIfFrozen(p));

        ServerLivingEntityEvents.ALLOW_DAMAGE.register(Abilities::allowDamage);
        ServerLivingEntityEvents.ALLOW_DEATH.register(Abilities::allowDeath);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, base, taken, blocked) -> {
            if (blocked) return;
            onHit(victim, source, taken);
            // God Chestplate: return 15 % of the damage taken.
            if (taken > 0 && !source.is(DamageTypes.THORNS) && source.getEntity() instanceof LivingEntity attacker
                    && attacker != victim && victim.level() instanceof ServerLevel level
                    && Gear.wears(victim, EquipmentSlot.CHEST, Gear.CHESTPLATE)) {
                attacker.hurtServer(level, level.damageSources().thorns(victim), taken * 0.15F);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> onHit(victim, source, 8.0F));
    }

    private static InteractionResult blockIfFrozen(Player p) {
        return isFrozen(p) ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    private static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        if (source.getEntity() instanceof Player attacker && source.getDirectEntity() == attacker && isFrozen(attacker)) {
            return false;
        }
        if (!(victim instanceof ServerPlayer p)) return true;
        ServerLevel level = p.level();
        if (source.is(DamageTypeTags.IS_FALL) && holds(p, Weapon.MACE)) {
            Fx.sound(level, p.position(), GodWeapons.SHOCK, 0.8F, 1.0F);
            Fx.ring(level, Fx.GOLD, p.position(), 1.2, 0);
            return false;
        }
        // God Shield: 5 % chance that an unblocked hit does nothing.
        if (source.getEntity() != null && source.getEntity() != p && Gear.holdsShield(p) && !p.isBlocking()
                && !source.is(SHOCKWAVE_DAMAGE) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && level.random.nextFloat() < 0.05F) {
            Fx.sound(level, p.position(), GodWeapons.SHOCK, 0.8F, 1.6F);
            Fx.burst(level, Fx.GOLD, p.position().add(0, 1, 0), 20, 0.5, 0);
            return false;
        }
        Entity direct = source.getDirectEntity();
        if (direct != null && source.getEntity() != p && holds(p, Weapon.SPEAR)
                && (direct.getType() == EntityType.WIND_CHARGE || direct.getType() == EntityType.BREEZE_WIND_CHARGE)) {
            windWard(p);
            return false;
        }
        return true;
    }

    public static void windWard(Player p) {
        if (p.level() instanceof ServerLevel level) {
            Fx.sound(level, p.position(), GodWeapons.WIND, 0.8F, 1.0F);
            Fx.ring(level, GodWeapons.SPARK, p.position().add(0, 1, 0), 1.0, 0);
        }
    }

    private static void onHit(LivingEntity victim, DamageSource source, float taken) {
        if (!(source.getEntity() instanceof ServerPlayer p) || source.getDirectEntity() != p || victim == p || taken <= 0 || source.is(DamageTypes.THORNS)) return;
        ServerLevel level = p.level();
        long time = now(level.getServer());
        State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());

        if (holds(p, Weapon.SWORD) && p.isAlive() && p.getHealth() < p.getMaxHealth()) {
            if (time - s.healWindow >= 20) {
                s.healWindow = time;
                s.healed = 0;
            }
            float heal = Math.min(taken * 0.2F, 3.0F - s.healed); // at most 1.5 hearts per second
            if (heal > 0) {
                s.healed += heal;
                p.heal(heal);
                Fx.sound(level, p.position(), GodWeapons.LIFE_STEAL, 0.5F, 1.0F);
                Fx.burst(level, Fx.GOLD, p.position().add(0, 1, 0), 8, 0.4, 0);
            }
        }
        if (holds(p, Weapon.AXE) && time - s.berserkSound >= 30) {
            s.berserkSound = time;
            Fx.sound(level, p.position(), GodWeapons.BERSERK, 0.5F, 1.0F);
            Fx.burst(level, Fx.BLACK, victim.position().add(0, 1, 0), 12, 0.4, 0);
        }
    }

    // ---------- ticking ----------

    private static void tick(MinecraftServer server) {
        long time = now(server);
        tickFreezes(time);
        tickCrushes(time);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) tickPlayer(server, p, time);
    }

    private static void tickFreezes(long time) {
        FROZEN.values().removeIf(f -> {
            LivingEntity t = f.target;
            if (t.isRemoved() || !t.isAlive() || time >= f.end) {
                return true;
            }
            t.setDeltaMovement(Vec3.ZERO);
            if (t instanceof ServerPlayer p) {
                p.stopUsingItem();
                p.connection.teleport(f.pos.x, f.pos.y, f.pos.z, f.yRot, f.xRot);
            } else {
                // The mixin skips this entity's tick, so keep hit timers running here.
                if (t.invulnerableTime > 0) t.invulnerableTime--;
                if (t.hurtTime > 0) t.hurtTime--;
            }
            if (time % 5 == 0 && t.level() instanceof ServerLevel level) {
                Fx.ring(level, Fx.GOLD, t.position().add(0, 0.2, 0), t.getBbWidth() + 0.3, time * 0.1);
                Fx.ring(level, Fx.BLACK, t.position().add(0, t.getBbHeight(), 0), t.getBbWidth() + 0.3, -time * 0.1);
            }
            return false;
        });
    }

    private static void tickCrushes(long time) {
        CRUSHES.removeIf(c -> {
            if (time >= c.end || c.caster.isRemoved()) return true;
            for (LivingEntity e : nearby(c.caster, c.level, c.center, 10)) {
                if (isFrozen(e)) continue;
                Vec3 to = c.center.subtract(e.position().add(0, e.getBbHeight() / 2, 0));
                e.setDeltaMovement(to.length() < 0.8 ? to.scale(0.2) : to.normalize().scale(Math.min(0.55, to.length() * 0.25)));
                e.hurtMarked = true;
                e.fallDistance = 0;
            }
            if (time % 3 == 0) {
                double r = 6.0 * ((c.end - time) % 20) / 20.0 + 0.5;
                Fx.ring(c.level, Fx.GOLD, c.center, r, time * 0.2);
                Fx.ring(c.level, Fx.BLACK, c.center.add(0, 0.6, 0), r * 0.6, -time * 0.2);
                Fx.burst(c.level, GodWeapons.VOID, c.center, 10, 0.3, 0.02);
            }
            return false;
        });
    }

    private static void tickPlayer(MinecraftServer server, ServerPlayer p, long time) {
        State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        if (!p.isAlive()) {
            s.airborne = false;
            return;
        }
        ServerLevel level = p.level();

        if (p.onGround() || p.isInWater() || p.onClimbable()) s.jumped = false;

        // God Shield: re-applied only when it ran out, so Regeneration keeps its normal healing rate.
        if (Gear.holdsShield(p) && !p.hasEffect(MobEffects.REGENERATION)) {
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, true, false, true));
        }
        // Full armor set.
        if (time % 20 == 0 && Gear.fullSet(p)) {
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, true, false, true));
            p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 60, 0, true, false, true));
        }

        // Permanent effects: any slot of the inventory counts. They expire by themselves within 3 s.
        if (time % 20 == 0) {
            boolean[] owned = new boolean[Weapon.values().length];
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                Weapon w = weaponOf(p.getInventory().getItem(i));
                if (w != null) owned[w.ordinal()] = true;
            }
            Weapon carried = weaponOf(p.containerMenu.getCarried());
            if (carried != null) owned[carried.ordinal()] = true;
            for (Weapon w : Weapon.values()) {
                if (owned[w.ordinal()]) {
                    p.addEffect(new MobEffectInstance(w.effect, 60, w.amplifier, true, false, true));
                }
            }
            sync(p);
        }

        // Berserker: only while held, stronger below half health.
        boolean axe = holds(p, Weapon.AXE);
        boolean low = p.getHealth() <= p.getMaxHealth() / 2;
        modifier(p.getAttribute(Attributes.ATTACK_DAMAGE), axe ? (low ? 4.0 : 2.0) : 0, AttributeModifier.Operation.ADD_VALUE);
        if (axe && low && time % 10 == 0) Fx.burst(level, Fx.BLACK, p.position().add(0, 1, 0), 4, 0.4, 0);

        // Meteor Strike: a landing after falling at least 3 blocks. No real explosion, so no block damage.
        boolean reset = s.level != level || p.position().distanceToSqr(s.lastPos) > 100 || p.isInWater()
                || p.onClimbable() || p.isFallFlying() || p.getAbilities().flying || p.isPassenger() || isFrozen(p);
        s.level = level;
        s.lastPos = p.position();
        if (reset) {
            s.airborne = false;
        } else if (!p.onGround()) {
            s.peakY = s.airborne ? Math.max(s.peakY, p.getY()) : p.getY();
            s.airborne = true;
            if (holds(p, Weapon.MACE) && time % 3 == 0) Fx.burst(level, GodWeapons.SPARK, p.position(), 3, 0.2, 0.01);
        } else if (s.airborne) {
            s.airborne = false;
            if (s.peakY - p.getY() >= 3 && holds(p, Weapon.MACE)) meteor(p, level);
        }

        // Cooldown finished.
        for (int slot = 0; slot < Cooldowns.SLOTS; slot++) {
            boolean cooling = Cooldowns.remaining(server, p.getUUID(), slot) > 0;
            if (s.cooling[slot] && !cooling) {
                Fx.sound(level, p.position(), GodWeapons.READY, 0.7F, 1.0F);
                Fx.ring(level, GodWeapons.SPARK, p.position().add(0, 0.2, 0), 0.9, 0);
                sync(p);
            }
            s.cooling[slot] = cooling;
        }
    }

    private static void modifier(AttributeInstance attribute, double amount, AttributeModifier.Operation op) {
        if (attribute == null) return;
        if (amount == 0) {
            attribute.removeModifier(GodWeapons.id("berserker"));
        } else {
            attribute.addOrUpdateTransientModifier(new AttributeModifier(GodWeapons.id("berserker"), amount, op));
        }
    }

    private static void meteor(ServerPlayer p, ServerLevel level) {
        Vec3 c = p.position();
        Fx.sound(level, c, GodWeapons.METEOR, 1.5F, 1.0F);
        Fx.ring(level, Fx.GOLD, c.add(0, 0.2, 0), 2.0, 0);
        Fx.ring(level, Fx.BLACK, c.add(0, 0.2, 0), 4.0, 0);
        Fx.burst(level, net.minecraft.core.particles.ParticleTypes.EXPLOSION, c, 3, 1.0, 0);
        Fx.burst(level, GodWeapons.VOID, c, 40, 1.2, 0.2);
        for (LivingEntity e : nearby(p, level, c, 4)) {
            if (e.hurtServer(level, level.damageSources().playerAttack(p), 6.0F)) {
                Vec3 away = e.position().subtract(c).normalize();
                e.push(away.x * 0.8, 0.4, away.z * 0.8);
                e.hurtMarked = true;
            }
        }
    }
}
