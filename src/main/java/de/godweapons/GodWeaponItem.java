package de.godweapons;

import net.minecraft.world.item.Item;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class GodWeaponItem extends Item implements GodWeapon {
    private final Weapon weapon;

    public GodWeaponItem(Weapon weapon, Properties properties) {
        super(properties);
        this.weapon = weapon;
    }

    @Override
    public Weapon weapon() {
        return weapon;
    }

    @Override
    public Component getName(ItemStack stack) {
        return GodWeapon.title(weapon);
    }
}
