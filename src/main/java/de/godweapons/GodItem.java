package de.godweapons;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class GodItem extends Item {
    private final String id;

    public GodItem(String id, Properties properties) {
        super(properties);
        this.id = id;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.godweapons." + id).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }
}
