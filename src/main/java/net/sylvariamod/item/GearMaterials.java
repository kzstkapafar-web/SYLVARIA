package net.sylvariamod.item;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ForgeTier;
import net.sylvariamod.SylvariaMod;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Два уровня снаряжения: теневое железо (между железом и алмазом) и проклятое (выше алмаза). */
public final class GearMaterials {

    public static final Tier UMBRITE = new ForgeTier(520, 7.0F, 2.5F, 14, BlockTags.NEEDS_IRON_TOOL,
            () -> Ingredient.of(ModItems.UMBRITE_INGOT.get()), BlockTags.INCORRECT_FOR_IRON_TOOL);

    public static final Tier CURSED = new ForgeTier(1900, 8.5F, 3.5F, 18, BlockTags.NEEDS_DIAMOND_TOOL,
            () -> Ingredient.of(ModItems.CURSED_INGOT.get()), BlockTags.INCORRECT_FOR_DIAMOND_TOOL);

    public static final Holder<ArmorMaterial> UMBRITE_ARMOR = armor("umbrite", 2, 6, 5, 2, 14,
            SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.of(ModItems.UMBRITE_INGOT.get()), 1.0F, 0.0F);

    public static final Holder<ArmorMaterial> CURSED_ARMOR = armor("cursed", 3, 8, 6, 3, 18,
            SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(ModItems.CURSED_INGOT.get()), 2.5F, 0.1F);

    private GearMaterials() {
    }

    private static Holder<ArmorMaterial> armor(String name, int helmet, int chest, int legs, int boots, int enchant,
                                               Holder<SoundEvent> sound, Supplier<Ingredient> repair,
                                               float toughness, float knockback) {
        Map<ArmorItem.Type, Integer> defense = Map.of(ArmorItem.Type.HELMET, helmet, ArmorItem.Type.CHESTPLATE, chest,
                ArmorItem.Type.LEGGINGS, legs, ArmorItem.Type.BOOTS, boots, ArmorItem.Type.BODY, chest);
        return Holder.direct(new ArmorMaterial(defense, enchant, sound, repair,
                List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, name))),
                toughness, knockback));
    }
}
