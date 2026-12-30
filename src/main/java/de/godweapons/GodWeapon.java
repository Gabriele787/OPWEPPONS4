package de.godweapons;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public interface GodWeapon {
    Weapon weapon();

    static Component title(Weapon weapon) {
        return Component.translatable("item.godweapons." + weapon.id)
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }
}
