package net.sylvariamod.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Декоративный цветок Sylvaria - X-образный крест из 2 плоскостей (как ванильные цветы).
 * Наследуется от BushBlock, а не от BaseEntityBlock/SylvariaGlowMushroomBlock, потому что
 * BushBlock уже сам возвращает Shapes.empty() из getCollisionShape - то есть отсутствие
 * коллизии ("сквозь цветы можно проходить") получаем бесплатно, без переопределения.
 * getShape (не коллизия, а именно контур для наведения/выделения/добычи) свой на каждый
 * цветок - маленький, под конкретную высоту модели.
 */
public class SylvariaFlowerBlock extends BushBlock {

    private static final VoxelShape DEFAULT_SHAPE = net.minecraft.world.level.block.Block.box(3.0D, 0.0D, 3.0D, 13.0D, 13.0D, 13.0D);

    // Требование этой версии Minecraft: любой конкретный (не абстрактный) наследник Block
    // обязан переопределить codec() - тот же паттерн, что уже используется в
    // SylvariaGlowMushroomBlock. DEFAULT_SHAPE обязательно должен быть объявлен ВЫШЕ этого
    // поля - Java требует, чтобы static-поле было объявлено текстуально раньше места, где на
    // него ссылаются в инициализаторе другого static-поля того же класса (даже внутри лямбды).
    public static final MapCodec<SylvariaFlowerBlock> CODEC =
            simpleCodec(props -> new SylvariaFlowerBlock(props, DEFAULT_SHAPE));

    private final VoxelShape shape;

    public SylvariaFlowerBlock(BlockBehaviour.Properties properties, VoxelShape shape) {
        super(properties);
        this.shape = shape;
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
        // Тот же набор "почвы биома", что уже используется для гриба/кристалла в ворлдгене -
        // ванильный BushBlock по умолчанию проверяет только BlockTags.DIRT, а нам нужно
        // ещё и мох/мицелий/траву/подзол, на которых и генерируется этот биом.
        return state.is(BlockTags.DIRT)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.FARMLAND);
    }
}
