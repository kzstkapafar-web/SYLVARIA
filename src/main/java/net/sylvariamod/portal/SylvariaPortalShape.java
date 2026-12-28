package net.sylvariamod.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.sylvariamod.block.ModBlocks;
import net.sylvariamod.block.SylvariaPortalBlock;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Вся геометрия портала Sylvaria: поиск валидной рамки, её зажигание,
 * замер уже зажжённого портала и "тушение" при поломке рамки.
 *
 * Рамка - сплошной прямоугольный периметр из sylvaria:portal_frame,
 * проём внутри - воздух. Внутренний проём: от 2x2 до 19x19 (итоговая
 * рамка снаружи - до 21x21), ориентация по оси X или Z, как у портала
 * в Нижний мир.
 */
public final class SylvariaPortalShape {

    public static final int MIN_INTERIOR = 2;
    public static final int MAX_SIZE = 21;

    private SylvariaPortalShape() {
    }

    /** bottomLeft - блок РАМКИ (не воздуха) в нижнем левом углу периметра. */
    public record Shape(BlockPos bottomLeft, Direction.Axis axis, int width, int height) {
        /** Нижний левый блок проёма. */
        public BlockPos interior() {
            return bottomLeft.above().relative(sideOf(axis));
        }
    }

    // ---------------------------------------------------------------- поджиг

    /** Клик кремнём и огнивом по ЛЮБОМУ блоку рамки. */
    @Nullable
    public static Shape tryIgnite(Level level, BlockPos framePos) {
        for (Direction dir : Direction.values()) {
            BlockPos inside = framePos.relative(dir);
            if (!level.getBlockState(inside).isAir()) {
                continue;
            }
            for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
                Shape shape = scan(level, inside, axis);
                if (shape != null) {
                    fill(level, shape);
                    return shape;
                }
            }
        }
        return null;
    }

    private static Shape scan(Level level, BlockPos inside, Direction.Axis axis) {
        Direction side = sideOf(axis);

        // спускаемся и уходим влево, пока воздух
        BlockPos start = inside;
        for (int i = 0; i < MAX_SIZE && level.getBlockState(start.below()).isAir(); i++) {
            start = start.below();
        }
        for (int i = 0; i < MAX_SIZE && level.getBlockState(start.relative(side.getOpposite())).isAir(); i++) {
            start = start.relative(side.getOpposite());
        }

        int width = 0;
        while (width <= MAX_SIZE - 2 && level.getBlockState(start.relative(side, width)).isAir()) {
            width++;
        }
        int height = 0;
        while (height <= MAX_SIZE - 2 && level.getBlockState(start.above(height)).isAir()) {
            height++;
        }
        if (width < MIN_INTERIOR || width > MAX_SIZE - 2 || height < MIN_INTERIOR || height > MAX_SIZE - 2) {
            return null;
        }

        // периметр из рамки (углы не обязательны, как у портала в Нижний мир), внутри только воздух
        for (int w = -1; w <= width; w++) {
            for (int h = -1; h <= height; h++) {
                boolean borderW = w == -1 || w == width;
                boolean borderH = h == -1 || h == height;
                BlockPos p = start.relative(side, w).above(h);
                if (borderW && borderH) {
                    continue;
                }
                if (borderW || borderH) {
                    if (!isFrame(level, p)) {
                        return null;
                    }
                } else if (!level.getBlockState(p).isAir()) {
                    return null;
                }
            }
        }

        return new Shape(start.below().relative(side.getOpposite()), axis, width, height);
    }

    private static void fill(Level level, Shape shape) {
        Direction side = sideOf(shape.axis());
        BlockPos innerBottomLeft = shape.bottomLeft().above().relative(side);
        BlockState portalState = ModBlocks.SYLVARIA_PORTAL.get().defaultBlockState()
                .setValue(SylvariaPortalBlock.AXIS, shape.axis());

        for (int w = 0; w < shape.width(); w++) {
            for (int h = 0; h < shape.height(); h++) {
                level.setBlock(innerBottomLeft.relative(side, w).above(h), portalState, 2 | 16);
            }
        }
        level.playSound(null, shape.bottomLeft(), SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    // ------------------------------------------------------------- измерение

    /** Замеряет уже существующий зажжённый портал, начиная с любого его блока. */
    @Nullable
    public static Shape measureIgnited(Level level, BlockPos portalPos) {
        BlockState state = level.getBlockState(portalPos);
        if (!(state.getBlock() instanceof SylvariaPortalBlock)) {
            return null;
        }
        Direction.Axis axis = state.getValue(SylvariaPortalBlock.AXIS);
        Direction side = sideOf(axis);

        BlockPos left = portalPos;
        int guard = 0;
        while (isPortal(level, left.relative(side.getOpposite()), axis) && guard++ < MAX_SIZE) {
            left = left.relative(side.getOpposite());
        }
        BlockPos bottom = left;
        guard = 0;
        while (isPortal(level, bottom.below(), axis) && guard++ < MAX_SIZE) {
            bottom = bottom.below();
        }

        int width = 1;
        while (isPortal(level, bottom.relative(side, width), axis) && width < MAX_SIZE) {
            width++;
        }
        int height = 1;
        while (isPortal(level, bottom.above(height), axis) && height < MAX_SIZE) {
            height++;
        }

        // bottomLeft здесь - это блок рамки под/слева от портала, а не сам портал
        BlockPos frameCorner = bottom.below().relative(side.getOpposite());
        return new Shape(frameCorner, axis, width, height);
    }

    // ------------------------------------------------------------- тушение

    /**
     * Вызывается для соседа сломанной рамки. Если это блок портала - находит
     * весь связанный "пузырь" таких блоков и, если после поломки периметр
     * рамки где-то нарушен, гасит весь пузырь (заменяет на воздух).
     */
    public static void clearIfBroken(Level level, BlockPos start) {
        BlockState startState = level.getBlockState(start);
        if (!(startState.getBlock() instanceof SylvariaPortalBlock)) {
            return;
        }
        Direction.Axis axis = startState.getValue(SylvariaPortalBlock.AXIS);
        Direction side = sideOf(axis);

        Set<BlockPos> blob = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start.immutable());

        Direction[] withinPortal = {Direction.UP, Direction.DOWN, side, side.getOpposite()};

        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            if (!blob.add(p)) {
                continue;
            }
            if (blob.size() > MAX_SIZE * MAX_SIZE) {
                break; // защита от аномально большого/испорченного портала
            }
            for (Direction dir : withinPortal) {
                BlockPos n = p.relative(dir);
                if (!blob.contains(n) && isPortal(level, n, axis)) {
                    queue.add(n);
                }
            }
        }

        boolean valid = true;
        outer:
        for (BlockPos p : blob) {
            for (Direction dir : Direction.values()) {
                BlockPos n = p.relative(dir);
                if (blob.contains(n)) {
                    continue;
                }
                boolean shouldBeFrame = dir == Direction.UP || dir == Direction.DOWN || dir == side || dir == side.getOpposite();
                if (shouldBeFrame && !isFrame(level, n)) {
                    valid = false;
                    break outer;
                }
            }
        }

        if (!valid) {
            for (BlockPos p : blob) {
                level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            }
        }
    }

    // --------------------------------------------------------------- утилиты

    private static Direction sideOf(Direction.Axis axis) {
        return axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
    }

    private static boolean isFrame(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.PORTAL_FRAME.get());
    }

    private static boolean isPortal(Level level, BlockPos pos, Direction.Axis axis) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof SylvariaPortalBlock && state.getValue(SylvariaPortalBlock.AXIS) == axis;
    }
}
