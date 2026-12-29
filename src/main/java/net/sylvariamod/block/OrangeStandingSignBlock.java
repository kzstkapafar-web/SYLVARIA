package net.sylvariamod.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.sylvariamod.block.entity.OrangeSignBlockEntity;

public class OrangeStandingSignBlock extends StandingSignBlock {

    public OrangeStandingSignBlock(Properties properties) {
        super(OrangeWood.TYPE, properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OrangeSignBlockEntity(pos, state);
    }
}
