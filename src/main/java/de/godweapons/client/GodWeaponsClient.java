package de.godweapons.client;

import com.mojang.blaze3d.platform.InputConstants;
import de.godweapons.GodWeapon;
import de.godweapons.GodWeapons;
import de.godweapons.Gear;
import de.godweapons.Targeting;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import de.godweapons.Payloads;
import de.godweapons.Weapon;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.particle.EndRodParticle;
import net.minecraft.client.particle.FlameParticle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public class GodWeaponsClient implements ClientModInitializer {
    private final int[] cooldowns = new int[6];
    private KeyMapping sonicKey;
    private KeyMapping shieldKey;
    private boolean jumpWasDown;
    private boolean wasOnGround = true;
    private boolean jumped;
    private int skyfall;
    private int skyfallAge;
    private KeyMapping key;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(GodWeapons.id("main"));
        key = bind("ability", GLFW.GLFW_KEY_R, category);
        sonicKey = bind("sonic_boom", GLFW.GLFW_KEY_G, category);
        shieldKey = bind("shockwave", GLFW.GLFW_KEY_V, category);

        ParticleFactoryRegistry.getInstance().register(GodWeapons.SPARK, EndRodParticle.Provider::new);
        ParticleFactoryRegistry.getInstance().register(GodWeapons.VOID, FlameParticle.Provider::new);

        ClientPlayNetworking.registerGlobalReceiver(Payloads.Cooldowns.TYPE, (p, context) -> {
            for (int i = 0; i < cooldowns.length && i < p.ticks().size(); i++) cooldowns[i] = p.ticks().get(i);
        });
        ClientPlayNetworking.registerGlobalReceiver(Payloads.Skyfall.TYPE, (p, context) -> {
            skyfall = p.ticks();
            skyfallAge = 0;
        });
        ClientPlayNetworking.registerGlobalReceiver(Payloads.Totem.TYPE, (p, context) ->
                Minecraft.getInstance().gameRenderer.displayItemActivation(new ItemStack(Gear.TOTEM)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            java.util.Arrays.fill(cooldowns, 0);
            ClientTarget.current = null;
            skyfall = 0;
        });
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.addLast(GodWeapons.id("ability"), this::render);
    }

    private void tick(Minecraft client) {
        press(client, key, 0);
        press(client, sonicKey, 1);
        press(client, shieldKey, 2);
        if (client.isPaused()) return;
        for (int i = 0; i < cooldowns.length; i++) if (cooldowns[i] > 0) cooldowns[i]--;
        steer(client);
        doubleJump(client);
        selectTarget(client);
    }

    // Outline the target that the sword or spear ability would hit right now.
    private void selectTarget(Minecraft client) {
        ClientTarget.current = null;
        LocalPlayer p = client.player;
        if (p == null) return;
        Weapon w = null;
        if (p.getMainHandItem().getItem() instanceof GodWeapon main) w = main.weapon();
        else if (p.getOffhandItem().getItem() instanceof GodWeapon off) w = off.weapon();
        if ((w == Weapon.SWORD || w == Weapon.SPEAR) && cooldowns[w.ordinal()] <= 0) {
            ClientTarget.current = Targeting.find(p);
        }
    }

    private static KeyMapping bind(String name, int code, KeyMapping.Category category) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.godweapons." + name, InputConstants.Type.KEYSYM, code, category));
    }

    private static void press(Minecraft client, KeyMapping mapping, int kind) {
        while (mapping.consumeClick()) {
            if (client.player != null && ClientPlayNetworking.canSend(Payloads.Activate.TYPE)) {
                ClientPlayNetworking.send(new Payloads.Activate(kind));
            }
        }
    }

    // A new press of the jump key after at least one full tick in the air.
    private void doubleJump(Minecraft client) {
        LocalPlayer p = client.player;
        if (p == null) return;
        boolean down = client.options.keyJump.isDown();
        boolean ground = p.onGround() || p.isInWater() || p.onClimbable();
        if (ground) jumped = false;
        if (down && !jumpWasDown && !ground && !wasOnGround && !jumped && !p.getAbilities().mayfly
                && !p.isPassenger() && !p.isFallFlying()
                && Gear.wears(p, EquipmentSlot.FEET, Gear.BOOTS)
                && ClientPlayNetworking.canSend(Payloads.DoubleJump.TYPE)) {
            jumped = true;
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(v.x, 0.55, v.z);
            ClientPlayNetworking.send(new Payloads.DoubleJump());
        }
        jumpWasDown = down;
        wasOnGround = ground;
    }

    // Player movement is client-authoritative, so steering happens here.
    private void steer(Minecraft client) {
        LocalPlayer p = client.player;
        if (p == null || skyfall <= 0) return;
        skyfall--;
        if (++skyfallAge > 8 && (p.onGround() || p.isInWater())) {
            skyfall = 0;
            return;
        }
        double yaw = Math.toRadians(p.getYRot());
        Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        Vec3 wish = Vec3.ZERO;
        if (client.options.keyUp.isDown()) wish = wish.add(forward);
        if (client.options.keyDown.isDown()) wish = wish.subtract(forward);
        if (client.options.keyRight.isDown()) wish = wish.add(right);
        if (client.options.keyLeft.isDown()) wish = wish.subtract(right);
        Vec3 v = p.getDeltaMovement();
        Vec3 flat = new Vec3(v.x, 0, v.z);
        if (wish.lengthSqr() > 0) flat = flat.scale(0.85).add(wish.normalize().scale(0.13));
        double y = client.options.keyShift.isDown() && skyfallAge > 8 ? Math.max(v.y - 0.15, -2.5) : v.y;
        p.setDeltaMovement(flat.x, y, flat.z);
    }

    private void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.options.hideGui) return;
        Weapon w = null;
        if (client.player.getMainHandItem().getItem() instanceof GodWeapon main) w = main.weapon();
        else if (client.player.getOffhandItem().getItem() instanceof GodWeapon off) w = off.weapon();

        int y = g.guiHeight() - 40;
        if (w != null) {
            panel(g, client, w.ability, key, cooldowns[w.ordinal()], w.cooldownTicks, y);
            y -= 34;
        }
        if (Gear.holdsShield(client.player)) {
            panel(g, client, "shockwave", shieldKey, cooldowns[5], 600, y);
            y -= 34;
        }
        if (Gear.fullSet(client.player)) panel(g, client, "sonic_boom", sonicKey, cooldowns[4], 1200, y);
    }

    private void panel(GuiGraphics g, Minecraft client, String ability, KeyMapping mapping, int left, int total, int y) {
        Component name = Component.translatable("ability.godweapons." + ability);
        Component status = left > 0
                ? Component.translatable("hud.godweapons.cooldown", (left + 19) / 20)
                : Component.translatable("hud.godweapons.ready", mapping.getTranslatedKeyMessage());
        int width = Math.max(100, Math.max(client.font.width(name), client.font.width(status)) + 12);
        int x = g.guiWidth() - width - 6;
        g.fill(x - 1, y - 1, x + width + 1, y + 30, 0xFFC9A227);
        g.fill(x, y, x + width, y + 29, 0xE60C0A0F);
        g.drawString(client.font, name, x + 6, y + 4, 0xFFFFD54A, true);
        g.drawString(client.font, status, x + 6, y + 15, left > 0 ? 0xFFAAAAAA : 0xFFFFFFFF, true);
        int filled = (int) ((width - 12) * (1.0 - (double) left / total));
        g.fill(x + 6, y + 25, x + width - 6, y + 27, 0xFF2A2530);
        g.fill(x + 6, y + 25, x + 6 + filled, y + 27, 0xFFFFC82E);
    }
}
