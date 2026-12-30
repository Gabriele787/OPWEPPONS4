package de.godweapons;

import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.RemoveStatusEffectsConsumeEffect;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class Gear {
    /** In registration order, keyed by item id and command name. */
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    public static Item HELMET, CHESTPLATE, LEGGINGS, BOOTS, SHIELD, CARROT, APPLE, TOTEM;

    public static void register() {
        // Netherite protection values with our own worn texture.
        ArmorMaterial n = ArmorMaterials.NETHERITE;
        ArmorMaterial god = new ArmorMaterial(n.durability(), n.defense(), n.enchantmentValue(), n.equipSound(),
                n.toughness(), n.knockbackResistance(), n.repairIngredient(),
                ResourceKey.create(EquipmentAssets.ROOT_ID, GodWeapons.id("god")));

        HELMET = add("helmet", p -> p.humanoidArmor(god, ArmorType.HELMET)
                .attributes(god.createAttributes(ArmorType.HELMET).withModifierAdded(Attributes.MAX_HEALTH,
                        new AttributeModifier(GodWeapons.id("helmet_health"), 20, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.HEAD)));
        CHESTPLATE = add("chestplate", p -> p.humanoidArmor(god, ArmorType.CHESTPLATE));
        // Movement efficiency 1 cancels the soul sand slowdown. Cobwebs are handled by PlayerMixin.
        LEGGINGS = add("leggings", p -> p.humanoidArmor(god, ArmorType.LEGGINGS)
                .attributes(god.createAttributes(ArmorType.LEGGINGS).withModifierAdded(Attributes.MOVEMENT_EFFICIENCY,
                        new AttributeModifier(GodWeapons.id("leggings_stride"), 1, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.LEGS)));
        BOOTS = add("boots", p -> p.humanoidArmor(god, ArmorType.BOOTS));

        SHIELD = add("shield", p -> p.durability(336)
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                .component(DataComponents.BLOCKS_ATTACKS, Items.SHIELD.components().get(DataComponents.BLOCKS_ATTACKS))
                .equippableUnswappable(EquipmentSlot.OFFHAND));

        Consumable carrot = Consumables.defaultFood()
                .onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                        new MobEffectInstance(MobEffects.SATURATION, 200, 0),
                        new MobEffectInstance(MobEffects.REGENERATION, 40, 1))))
                .build();
        CARROT = add("carrot", p -> p.food(
                new FoodProperties.Builder().nutrition(20).saturationModifier(1.0F).alwaysEdible().build(), carrot));

        Consumable apple = Consumables.defaultFood()
                .onConsume(new RemoveStatusEffectsConsumeEffect(
                        HolderSet.direct(MobEffects.SLOWNESS, MobEffects.POISON, MobEffects.WEAKNESS)))
                .onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                        new MobEffectInstance(MobEffects.REGENERATION, 140, 1),
                        // 5 minutes of level I plus the 3 s during which level II covers it
                        new MobEffectInstance(MobEffects.RESISTANCE, 6060, 0),
                        new MobEffectInstance(MobEffects.RESISTANCE, 60, 1),
                        new MobEffectInstance(MobEffects.STRENGTH, 60, 2),
                        new MobEffectInstance(MobEffects.ABSORPTION, 2400, 3))))
                .build();
        APPLE = add("apple", p -> p.food(
                new FoodProperties.Builder().nutrition(4).saturationModifier(1.2F).alwaysEdible().build(), apple));

        TOTEM = add("totem", p -> p.stacksTo(1));
    }

    private static Item add(String id, Function<Item.Properties, Item.Properties> setup) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, GodWeapons.id(id));
        Item.Properties props = setup.apply(new Item.Properties().setId(key).fireResistant()
                .component(DataComponents.LORE, new ItemLore(List.of((Component) Component
                        .translatable("lore.godweapons." + id)
                        .withStyle(s -> s.withColor(ChatFormatting.YELLOW).withItalic(false))))));
        if (id.equals("helmet") || id.equals("chestplate") || id.equals("leggings") || id.equals("boots")) {
            props.component(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        }
        Item item = Registry.register(BuiltInRegistries.ITEM, key,
                id.equals("shield") ? new GodShieldItem(props) : new GodItem(id, props));
        ITEMS.put(id, item);
        return item;
    }

    public static boolean wears(LivingEntity e, EquipmentSlot slot, Item item) {
        return e.getItemBySlot(slot).is(item);
    }

    public static boolean fullSet(LivingEntity e) {
        return wears(e, EquipmentSlot.HEAD, HELMET) && wears(e, EquipmentSlot.CHEST, CHESTPLATE)
                && wears(e, EquipmentSlot.LEGS, LEGGINGS) && wears(e, EquipmentSlot.FEET, BOOTS);
    }

    public static boolean holdsShield(LivingEntity e) {
        return e.getMainHandItem().is(SHIELD) || e.getOffhandItem().is(SHIELD);
    }
}
