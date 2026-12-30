package de.godweapons;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class GodWeapons implements ModInitializer {
    public static final String MOD_ID = "godweapons";
    public static final Map<Weapon, Item> ITEMS = new EnumMap<>(Weapon.class);
    public static final SimpleParticleType SPARK = FabricParticleTypes.simple();
    public static final SimpleParticleType VOID = FabricParticleTypes.simple();

    public static final SoundEvent TIME_FREEZE = sound("time_freeze");
    public static final SoundEvent GRAVITY_CRUSH = sound("gravity_crush");
    public static final SoundEvent SKYFALL = sound("skyfall");
    public static final SoundEvent METEOR = sound("meteor_strike");
    public static final SoundEvent LIGHTNING = sound("lightning_spear");
    public static final SoundEvent LIFE_STEAL = sound("life_steal");
    public static final SoundEvent BERSERK = sound("berserker");
    public static final SoundEvent SHOCK = sound("shock_absorb");
    public static final SoundEvent WIND = sound("wind_ward");
    public static final SoundEvent READY = sound("ready");
    public static final SoundEvent SONIC = sound("sonic_boom");
    public static final SoundEvent SHOCKWAVE = sound("shockwave");
    public static final SoundEvent DOUBLE_JUMP = sound("double_jump");
    public static final SoundEvent TOTEM_SOUND = sound("totem");

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    private static SoundEvent sound(String name) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id(name), SoundEvent.createVariableRangeEvent(id(name)));
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("divine_spark"), SPARK);
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("void_mote"), VOID);
        for (Weapon w : Weapon.values()) register(w);
        Gear.register();

        PayloadTypeRegistry.playC2S().register(Payloads.Activate.TYPE, Payloads.Activate.CODEC);
        PayloadTypeRegistry.playS2C().register(Payloads.Cooldowns.TYPE, Payloads.Cooldowns.CODEC);
        PayloadTypeRegistry.playS2C().register(Payloads.Skyfall.TYPE, Payloads.Skyfall.CODEC);
        PayloadTypeRegistry.playS2C().register(Payloads.Totem.TYPE, Payloads.Totem.CODEC);
        PayloadTypeRegistry.playC2S().register(Payloads.DoubleJump.TYPE, Payloads.DoubleJump.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Payloads.Activate.TYPE,
                (payload, context) -> Abilities.activate(context.player(), payload.kind()));
        ServerPlayNetworking.registerGlobalReceiver(Payloads.DoubleJump.TYPE,
                (payload, context) -> Abilities.doubleJump(context.player()));

        Abilities.register();
        registerCommands();
    }

    private static void register(Weapon w) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(w.id));
        ItemLore lore = new ItemLore(List.of(
                line(w, "flavor", ChatFormatting.DARK_PURPLE),
                line(w, "active", ChatFormatting.GOLD),
                line(w, "passive", ChatFormatting.YELLOW),
                line(w, "effect", ChatFormatting.GRAY)));
        Item.Properties props = new Item.Properties().setId(key)
                .fireResistant()
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                .component(DataComponents.LORE, lore);
        // Each weapon is set up exactly like its netherite (or vanilla mace) counterpart.
        Item item = switch (w) {
            case SWORD -> new GodWeaponItem(w, props.sword(ToolMaterial.NETHERITE, 3.0F, -2.4F));
            case AXE -> new GodAxeItem(props);
            case MACE -> new GodMaceItem(props
                    .durability(500)
                    .component(DataComponents.TOOL, MaceItem.createToolProperties())
                    .attributes(MaceItem.createAttributes())
                    .enchantable(15)
                    .component(DataComponents.WEAPON, new net.minecraft.world.item.component.Weapon(1)));
            case SPEAR -> new GodWeaponItem(w, props.spear(ToolMaterial.NETHERITE,
                    1.15F, 1.2F, 0.4F, 2.5F, 9.0F, 5.5F, 5.1F, 8.75F, 4.6F));
        };
        ITEMS.put(w, Registry.register(BuiltInRegistries.ITEM, key, item));
    }

    private static Component line(Weapon w, String kind, ChatFormatting color) {
        return Component.translatable("lore.godweapons." + w.id + "." + kind)
                .withStyle(s -> s.withColor(color).withItalic(false));
    }

    private static void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(MOD_ID);
            List<Item> everything = new ArrayList<>();
            for (Weapon w : Weapon.values()) {
                Item item = ITEMS.get(w);
                everything.add(item);
                root.then(Commands.literal(w.id).executes(c -> give(c, List.of(item))));
            }
            Gear.ITEMS.forEach((name, item) -> {
                everything.add(item);
                root.then(Commands.literal(name).executes(c -> give(c, List.of(item))));
            });
            root.then(Commands.literal("armor").executes(c ->
                    give(c, List.of(Gear.HELMET, Gear.CHESTPLATE, Gear.LEGGINGS, Gear.BOOTS))));
            root.then(Commands.literal("all").executes(c -> give(c, everything)));
            dispatcher.register(root);
        });
    }

    // Checked here instead of requires(), so that non-OPs get a readable error message.
    private static int give(CommandContext<CommandSourceStack> context, List<Item> items) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!Commands.LEVEL_GAMEMASTERS.check(source.permissions())) {
            source.sendFailure(Component.translatable("command.godweapons.no_permission"));
            return 0;
        }
        ServerPlayer player = source.getPlayerOrException();
        for (Item item : items) {
            ItemStack stack = new ItemStack(item);
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        }
        source.sendSuccess(() -> Component.translatable("command.godweapons.given", items.size()), true);
        return items.size();
    }
}
