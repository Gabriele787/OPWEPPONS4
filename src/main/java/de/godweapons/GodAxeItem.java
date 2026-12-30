package de.godweapons;

import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class GodAxeItem extends AxeItem implements GodWeapon {
    public GodAxeItem(Properties properties) {
        super(ToolMaterial.NETHERITE, 5.0F, -3.0F, properties);
    }

    @Override
    public Weapon weapon() {
        return Weapon.AXE;
    }

    @Override
    public Component getName(ItemStack stack) {
        return GodWeapon.title(Weapon.AXE);
    }
}
