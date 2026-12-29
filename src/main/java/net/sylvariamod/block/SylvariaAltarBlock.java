package net.sylvariamod.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SylvariaAltarBlock extends Block {

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 3, 15), Block.box(4, 3, 4, 12, 11, 12), Block.box(0, 11, 0, 16, 14, 16));

    public SylvariaAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double angle = random.nextDouble() * Math.PI * 2;
        level.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                pos.getX() + 0.5 + Math.cos(angle) * 0.45, pos.getY() + 1.0 + random.nextDouble() * 0.5,
                pos.getZ() + 0.5 + Math.sin(angle) * 0.45, 0, 0.01, 0);
    }
}
