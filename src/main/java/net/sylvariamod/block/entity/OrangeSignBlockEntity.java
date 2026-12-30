package net.sylvariamod.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class OrangeSignBlockEntity extends SignBlockEntity {

    public OrangeSignBlockEntity(BlockPos pos, BlockState state) {
        super(OrangeBlockEntities.SIGN.get(), pos, state);
    }
}
