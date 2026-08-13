package net.sylvariamod.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.sylvariamod.dimension.ModDimensions;
import net.sylvariamod.portal.SylvariaPortalShape;
import net.sylvariamod.portal.SylvariaTeleporter;
import org.joml.Vector3f;

public class SylvariaPortalBlock extends Block {

    // Только горизонтальные оси - портал стоит "стеной", как портал в Нижний мир.
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    // Цвета частиц взяты из палитры биома sylvaria_forest: мшисто-зелёный -> фиолетовое свечение.
    private static final Vector3f COLOR_MOSS = new Vector3f(0.31f, 0.78f, 0.36f);
    private static final Vector3f COLOR_GLOW = new Vector3f(0.56f, 0.36f, 0.85f);

    public SylvariaPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(8) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS,
                    0.25F, 0.9F + random.nextFloat() * 0.2F, false);
        }
        double x = pos.getX() + random.nextDouble();
        double y = pos.getY() + random.nextDouble();
        double z = pos.getZ() + random.nextDouble();
        level.addParticle(new DustColorTransitionOptions(COLOR_MOSS, COLOR_GLOW, 1.2F), x, y, z, 0.0, 0.0, 0.0);
    }

    /**
     * ИСПРАВЛЕНО (найдено по диагностическому логу - настоящая причина "падаю в пустоту"):
     * раньше resolve() + entity.changeDimension(transition) вызывались СИНХРОННО прямо
     * внутри entityInside() - а это колбэк коллизии блока, срабатывающий ПОСРЕДИ цикла тика
     * сущностей движка. Лог чётко показал: постройка портала и пол под точкой появления
     * были корректны (grass_block на месте, чанк загружен), НО entityInside на исходном
     * портале в оверворлде продолжал срабатывать ЕЩЁ НЕСКОЛЬКО ТИКОВ ПОСЛЕ вызова
     * changeDimension() - то есть игрок физически не покидал исходное измерение сразу же,
     * несмотря на то что резолв уже отработал. Это ровно та причина, по которой ванильный
     * портал в Незер тоже не телепортирует мгновенно изнутри своего аналога entityInside, а
     * копит "portalTime" и переносит игрока позже, в более безопасной точке тика.
     *
     * Фикс: кулдаун выставляется СРАЗУ (синхронно, как и раньше - иначе будет цикл), но сам
     * тяжёлый резолв позиции + changeDimension() откладывается на следующий серверный тик
     * через TickTask - то есть выполняется уже ВНЕ цикла тика сущностей, в безопасной точке,
     * как это делает и ванильный код.
     */
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (entity.isOnPortalCooldown() || !entity.canChangeDimensions(serverLevel, serverLevel)) {
            return;
        }

        boolean inSylvaria = serverLevel.dimension().equals(ModDimensions.SYLVARIA_LEVEL);
        var destinationKey = inSylvaria ? Level.OVERWORLD : ModDimensions.SYLVARIA_LEVEL;
        ServerLevel destination = serverLevel.getServer().getLevel(destinationKey);
        if (destination == null) {
            return;
        }

        // Кулдаун СРАЗУ, синхронно, до планирования отложенной задачи - иначе за оставшиеся
        // тики этого же вызова entityInside успеет сработать ещё раз и запланирует телепорт
        // повторно.
        entity.setPortalCooldown();

        // Если портал был честно зажжён в рамке - используем её реальный размер/ось,
        // иначе (например, блок выдан командой без рамки) - разумные значения по умолчанию.
        // Замеряем СЕЙЧАС (а не в отложенной задаче) - рамка гарантированно на месте именно
        // в этот момент, пока игрок ещё стоит в портале.
        SylvariaPortalShape.Shape shape = SylvariaPortalShape.measureIgnited(serverLevel, pos);
        Direction.Axis axis = shape != null ? shape.axis() : state.getValue(AXIS);
        int width = shape != null ? shape.width() : 2;
        int height = shape != null ? shape.height() : 3;

        serverLevel.getServer().tell(new TickTask(serverLevel.getServer().getTickCount() + 1, () -> {
            // Отложенная часть - строит портал на другой стороне и телепортирует. Сущность
            // могла успеть покинуть мир/умереть за этот один тик - на всякий случай проверяем.
            if (!entity.isAlive() || entity.isRemoved()) {
                return;
            }

            SylvariaTeleporter.Destination dest = SylvariaTeleporter.resolve(destination, pos, axis, width, height);

            DimensionTransition transition = new DimensionTransition(
                    destination,
                    new Vec3(dest.standPos().getX() + 0.5, dest.standPos().getY(), dest.standPos().getZ() + 0.5),
                    Vec3.ZERO,
                    entity.getYRot(),
                    entity.getXRot(),
                    false,
                    DimensionTransition.DO_NOTHING
            );

            entity.changeDimension(transition);
        }));
    }
}
