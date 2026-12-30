package de.godweapons;

import net.minecraft.world.item.MaceItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class GodMaceItem extends MaceItem implements GodWeapon {
    public GodMaceItem(Properties properties) {
        super(properties);
    }

    @Override
    public Weapon weapon() {
        return Weapon.MACE;
    }

    @Override
    public Component getName(ItemStack stack) {
        return GodWeapon.title(Weapon.MACE);
    }
}
