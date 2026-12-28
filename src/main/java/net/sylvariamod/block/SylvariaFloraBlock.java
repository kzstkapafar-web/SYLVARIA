package net.sylvariamod.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.sylvariamod.particle.ModParticles;

/** Вся наземная флора: без коллизии, ломается вместе с опорой. */
public class SylvariaFloraBlock extends BushBlock {

    public static final MapCodec<SylvariaFloraBlock> CODEC =
            simpleCodec(p -> new SylvariaFloraBlock(p, Block.box(3, 0, 3, 13, 13, 13), false));

    private final VoxelShape shape;
    private final boolean haze;

    public SylvariaFloraBlock(Properties properties, VoxelShape shape, boolean haze) {
        super(properties);
        this.shape = shape;
        this.haze = haze;
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.LOGS) || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(Blocks.CALCITE) || state.is(Blocks.FARMLAND)
                || state.is(ModBlocks.SYLVARIA_CRYSTAL_BLOCK.get());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return mayPlaceOn(level.getBlockState(below), level, below);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (haze && random.nextInt(3) == 0) {
            level.addParticle(ModParticles.SYLVARIA_HAZE.get(),
                    pos.getX() + 0.2D + random.nextDouble() * 0.6D,
                    pos.getY() + 0.3D + random.nextDouble(),
                    pos.getZ() + 0.2D + random.nextDouble() * 0.6D, 0, 0, 0);
        }
    }
}
