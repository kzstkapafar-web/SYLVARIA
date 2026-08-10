package net.sylvariamod.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Подвесной светящийся нарост - крепится к НИЖНЕЙ стороне листвы/веток дерева Sylvaria
 * (в отличие от SylvariaGlowMushroomBlock, который растёт снизу вверх с земли, этот
 * блок растёт сверху вниз, поэтому canSurvive проверяет блок НАД собой, а не под).
 *
 * Геометрия и эмиссивное свечение (светящийся кончик + "споры" на теле стручка)
 * полностью переиспользуют механику родителя SylvariaGlowMushroomBlock -
 * см. models/block/sylvaria_glow_pod(_emissive).json и SylvariaGlowMushroomRenderer,
 * который уже строит путь к эмиссивной модели по ID блока автоматически.
 *
 * neighborChanged переопределён отдельно от родителя (у грибов/кристалла его нет и
 * менять их поведение сейчас не нужно): если опора (лист/бревно) над стручком исчезает -
 * например, лист сгнил или его сломали - стручок сразу разрушается и роняет себя как
 * предмет (через свою лут-таблицу sylvaria_glow_pod.json), как ванильные факелы/цветы
 * при потере опоры.
 */
public class SylvariaHangingGrowthBlock extends SylvariaGlowMushroomBlock {

    // ИСПРАВЛЕНО: без собственного codec() этот класс молча наследовал CODEC родителя
    // (SylvariaGlowMushroomBlock), который создаёт SylvariaGlowMushroomBlock::new, а не
    // SylvariaHangingGrowthBlock::new - несоответствие типа блока и его codec(), тот же класс
    // ошибок, которого явно избегают SylvariaFlowerBlock и сам SylvariaGlowMushroomBlock (см. их
    // комментарии: "любой конкретный наследник Block обязан переопределить codec()").
    public static final MapCodec<SylvariaHangingGrowthBlock> CODEC =
            simpleCodec(SylvariaHangingGrowthBlock::new);

    // Single-arg constructor so simpleCodec(...) above has a matching Properties-only
    // constructor to bind to, same as the parent class does with its own two constructors.
    public SylvariaHangingGrowthBlock(BlockBehaviour.Properties properties) {
        this(properties, DEFAULT_SHAPE);
    }

    public SylvariaHangingGrowthBlock(BlockBehaviour.Properties properties, VoxelShape shape) {
        super(properties, shape);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        return above.is(ModBlocks.SYLVARIA_LEAVES.get()) || above.is(ModBlocks.SYLVARIA_LOG.get());
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                 BlockPos neighborPos, boolean movedByPiston) {
        if (!this.canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
            return;
        }
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
    }
}
