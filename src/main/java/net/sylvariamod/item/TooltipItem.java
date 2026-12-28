package net.sylvariamod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Предмет с поясняющей строкой. */
public class TooltipItem extends Item {

    private final String key;

    public TooltipItem(String key, Properties properties) {
        super(properties);
        this.key = key;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.sylvaria." + key).withStyle(ChatFormatting.GRAY));
    }
}
