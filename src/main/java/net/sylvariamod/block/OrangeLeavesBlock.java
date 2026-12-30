package net.sylvariamod.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.sylvariamod.item.ModItems;
import net.sylvariamod.particle.ModParticles;

/** Апельсиновая листва: апельсины растут прямо на ней и собираются правой кнопкой. */
public class OrangeLeavesBlock extends SylvariaLeavesBlock {

    /** 0 - листва, 1 - цветы, 2 - спелые апельсины. */
    public static final IntegerProperty FRUIT = IntegerProperty.create("fruit", 0, 2);

    private static final float SAPLING_CHANCE = 0.10F;     // 10%
    private static final float ROYAL_CHANCE = 0.001F;      // 0,10%

    public OrangeLeavesBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FRUIT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FRUIT);
    }

    /** Солнечные феи появляются только у наружной листвы, поэтому кружат вокруг кроны. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (random.nextInt(110) != 0) return;
        double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 3.0;
        double y = pos.getY() - 0.5 + (random.nextDouble() - 0.6) * 2.5;
        double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 3.0;
        if (level.getBlockState(BlockPos.containing(x, y, z)).isAir()) {
            level.addParticle(ModParticles.FAIRY.get(), x, y, z, 0, 0, 0);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (state.getValue(FRUIT) < 2) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            // выбрасываем с той стороны, по которой кликнули, иначе предмет застревает в листве
            BlockPos out = pos.relative(hit.getDirection());
            popResource(level, out, new ItemStack(ModItems.ORANGE.get()));
            if (level.random.nextFloat() < SAPLING_CHANCE) {
                popResource(level, out, new ItemStack(ModBlocks.SYLVARIA_ORANGE_SAPLING.get()));
            }
            if (level.random.nextFloat() < ROYAL_CHANCE) {
                popResource(level, out, new ItemStack(ModItems.ROYAL_ORANGE.get()));
            }
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F,
                    0.8F + level.random.nextFloat() * 0.4F);
            level.setBlock(pos, state.setValue(FRUIT, 0), 2);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(PERSISTENT) || state.getValue(FRUIT) == 1;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random); // опадание
        BlockState now = level.getBlockState(pos);
        if (!now.is(this)) {
            return;
        }
        int fruit = now.getValue(FRUIT);
        if (fruit == 1 && random.nextInt(8) == 0) {
            level.setBlock(pos, now.setValue(FRUIT, 2), 2);
        } else if (fruit == 0 && random.nextInt(60) == 0 && isOutside(level, pos)) {
            level.setBlock(pos, now.setValue(FRUIT, 1), 2);
        }
    }

    private static boolean isOutside(ServerLevel level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            if (level.getBlockState(pos.relative(dir)).isAir()) return true;
        }
        return false;
    }
}
