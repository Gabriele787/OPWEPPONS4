package de.godweapons;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;

/** Must be a ShieldItem: otherwise the first-person view uses the tilted sword-blocking pose. */
public class GodShieldItem extends ShieldItem {
    public GodShieldItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.godweapons.shield").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }
}
