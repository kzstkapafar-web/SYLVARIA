package net.sylvariamod.block;

import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/** Тип апельсиновой древесины: звуки дверей и кнопок, текстуры табличек. */
public final class OrangeWood {
    public static final BlockSetType SET = BlockSetType.register(new BlockSetType("sylvaria:orange"));
    public static final WoodType TYPE = WoodType.register(new WoodType("sylvaria:orange", SET));

    private OrangeWood() {
    }
}
