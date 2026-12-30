package net.sylvariamod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.sylvariamod.client.model.SylvariaArmorModels;

import java.util.List;
import java.util.function.Consumer;

/** Броня Сильварии со своей объёмной моделью. */
public class SylvariaArmorItem extends ArmorItem {

    private final String set;

    public SylvariaArmorItem(String set, Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
        this.set = set;
    }

    public String set() {
        return set;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (set.equals("cursed")) {
            tooltip.add(Component.translatable("tooltip.sylvaria.cursed_set").withStyle(ChatFormatting.DARK_RED));
            tooltip.add(Component.translatable("tooltip.sylvaria.cursed_demon").withStyle(ChatFormatting.RED));
        }
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                                                          HumanoidModel<?> original) {
                // поножи используют обычную форму со своей текстурой
                if (slot == EquipmentSlot.LEGS) {
                    return original;
                }
                return SylvariaArmorModels.get(set + "_" + getType().getName());
            }
        });
    }
}
