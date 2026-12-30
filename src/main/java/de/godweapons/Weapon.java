package de.godweapons;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

public enum Weapon {
    SWORD("sword", "time_freeze", 60, MobEffects.STRENGTH, 1),
    AXE("axe", "gravity_crush", 30, MobEffects.RESISTANCE, 1),
    MACE("mace", "skyfall", 15, MobEffects.FIRE_RESISTANCE, 0),
    SPEAR("spear", "lightning_spear", 60, MobEffects.SPEED, 1);

    public final String id;
    public final String ability;
    public final int cooldownTicks;
    public final Holder<MobEffect> effect;
    public final int amplifier;

    Weapon(String id, String ability, int seconds, Holder<MobEffect> effect, int amplifier) {
        this.id = id;
        this.ability = ability;
        this.cooldownTicks = seconds * 20;
        this.effect = effect;
        this.amplifier = amplifier;
    }
}
