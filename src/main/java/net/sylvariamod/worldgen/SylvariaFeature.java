package net.sylvariamod.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Общая основа фич Сильварии: все записи проверяются на доступность чанка. */
public abstract class SylvariaFeature extends Feature<NoneFeatureConfiguration> {

    protected SylvariaFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    protected static boolean isSoftAt(WorldGenLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.isAir() || s.canBeReplaced() || s.is(BlockTags.LEAVES) || s.getBlock() instanceof BushBlock;
    }

    /** Ставит блок только поверх воздуха и растительности. */
    protected static boolean put(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (!level.ensureCanWrite(pos) || !isSoftAt(level, pos)) return false;
        level.setBlock(pos, state, 2);
        return true;
    }

    protected static boolean onSoil(WorldGenLevel level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(BlockTags.DIRT);
    }

    /** Дотягивает столб вниз до земли, чтобы на склонах ничего не висело. */
    protected static void rootDown(WorldGenLevel level, BlockPos pos, BlockState state, int max) {
        BlockPos p = pos.below();
        for (int i = 0; i < max && put(level, p, state); i++) {
            p = p.below();
        }
    }
}
