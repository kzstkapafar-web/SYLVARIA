package net.sylvariamod.prison;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.sylvariamod.block.ModBlocks;
import net.sylvariamod.block.SylvariaPortalBlock;

/**
 * Темница демона-миньона. Координаты относительно origin: x - вбок, y - вверх (0 - уровень пола),
 * z - вглубь: комната прибытия (0..12), коридор с камерами (13..30), зал колонн (31..75), врата (76..80).
 * Один и тот же код строит темницу в игре и в 3D-стенде.
 */
public final class PrisonBuilder {

    public static final BlockPos ORIGIN = new BlockPos(0, 64, 0);
    public static final BlockPos ARRIVAL = ORIGIN.offset(0, 1, 5);
    /** Точка, где будет прикован миньон: между колоннами над ритуальным кругом. */
    public static final BlockPos MINION = ORIGIN.offset(0, 6, 56);
    public static final BlockPos[] SEALS = {ORIGIN.offset(-10, 2, 52), ORIGIN.offset(10, 2, 52)};
    /** Всё, что дальше этой линии, - выход в Сильварию. */
    public static final int EXIT_Z = 70;

    private static final int HALL_HALF = 18;
    private static final int HALL_TOP = 24;
    private static final int PILLAR_X = 12;
    private static final int PILLAR_Z = 56;

    private final WorldGenLevel level;
    private final RandomSource random = RandomSource.create(4117L);

    private PrisonBuilder(WorldGenLevel level) {
        this.level = level;
    }

    public static void build(WorldGenLevel level) {
        PrisonBuilder b = new PrisonBuilder(level);
        b.arrival();
        b.corridor();
        b.hall();
        b.pillars();
        b.bindings();
        b.gate();
    }

    /** Убирает врата перед порталом. */
    public static void openGate(WorldGenLevel level) {
        for (int x = -2; x <= 2; x++) {
            for (int y = 1; y <= 6; y++) {
                level.setBlock(ORIGIN.offset(x, y, 76), Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    // ---------------------------------------------------------------- помещения

    private void arrival() {
        room(-6, 6, 0, 8, 0, 12);
        // портал назад в обычный мир
        portal(0, 1);
        for (int x : new int[]{-4, 4}) {
            brazier(x, 1, 3);
            brazier(x, 1, 9);
        }
        set(0, 0, 6, rune());
        for (int x = -2; x <= 2; x++) set(x, 8, 6, rune());
        rubble(-4, 10, 6);
    }

    private void corridor() {
        room(-3, 3, 0, 6, 13, 30);
        opening(-2, 2, 1, 4, 12, 13);
        for (int z = 15; z <= 27; z += 6) {
            for (int side = -1; side <= 1; side += 2) {
                // камера за решёткой
                int near = side * 4;
                int far = side * 8;
                room(Math.min(near, far), Math.max(near, far), 0, 5, z, z + 4);
                for (int dz = 1; dz <= 3; dz++) {
                    for (int y = 1; y <= 3; y++) {
                        boolean broken = side > 0 && z == 21 && dz >= 2;
                        set(side * 3, y, z + dz, broken ? air() : bars());
                        set(side * 4, y, z + dz, air());
                    }
                }
                // следы тех, кто не дождался
                set(side * 7, 1, z + 1 + random.nextInt(3), Blocks.BONE_BLOCK.defaultBlockState()
                        .setValue(RotatedPillarBlock.AXIS, random.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z));
                set(side * 7, 4, z + 1, Blocks.COBWEB.defaultBlockState());
                chainDown(side * 6, 4, z + 2, 2);
            }
        }
        // арки и холодный свет
        for (int z = 13; z <= 30; z += 6) {
            for (int y = 1; y <= 5; y++) {
                set(-3, y, z, pillar(Direction.Axis.Y));
                set(3, y, z, pillar(Direction.Axis.Y));
            }
            for (int x = -2; x <= 2; x++) set(x, 5, z, Math.abs(x) == 2 ? brick() : rune());
            set(-2, 4, z, stairs(Direction.WEST));
            set(2, 4, z, stairs(Direction.EAST));
        }
        for (int z = 17; z <= 29; z += 6) {
            brazier(-2, 1, z);
            set(2, 5, z, Blocks.COBWEB.defaultBlockState());
        }
    }

    private void hall() {
        room(-HALL_HALF, HALL_HALF, 0, HALL_TOP, 31, 75);
        opening(-2, 2, 1, 4, 30, 31);
        // контрфорсы вдоль стен с галереями
        for (int z = 35; z <= 71; z += 9) {
            for (int side = -1; side <= 1; side += 2) {
                int wall = side * HALL_HALF;
                for (int y = 1; y < HALL_TOP; y++) {
                    set(wall - side, y, z, brickOld());
                    set(wall - side, y, z + 1, brickOld());
                    if (y < 6) set(wall - side * 2, y, z, brickOld());
                }
                set(wall - side * 2, 6, z, stairs(side < 0 ? Direction.WEST : Direction.EAST));
                set(wall - side, 8, z - 1, rune());
                brazier(wall - side * 2, 1, z + 2);
                // решётчатые ниши
                for (int dz = 3; dz <= 7 && z + dz <= 74; dz++) {
                    for (int y = 1; y <= 5; y++) set(wall - side, y, z + dz, bars());
                    set(wall - side, 6, z + dz, ModBlocks.SYLVARIA_PRISON_BRICK_SLAB.get().defaultBlockState());
                }
                // балкон, часть которого обрушилась
                for (int dz = 2; dz <= 8 && z + dz <= 74; dz++) {
                    if (random.nextInt(4) != 0) {
                        set(wall - side, 12, z + dz, brickOld());
                        set(wall - side * 2, 12, z + dz, brickOld());
                        if (random.nextInt(3) != 0) set(wall - side * 2, 13, z + dz, bars());
                    } else {
                        rubble(wall - side * (2 + random.nextInt(3)), z + dz, 2);
                    }
                }
            }
        }
        // рёбра свода и свисающие цепи
        for (int z = 35; z <= 71; z += 9) {
            for (int x = -HALL_HALF + 1; x < HALL_HALF; x++) {
                int drop = Math.abs(x) * Math.abs(x) / 36;
                set(x, HALL_TOP - 1 - drop, z, x % 6 == 0 ? rune() : brickOld());
            }
        }
        for (int i = 0; i < 26; i++) {
            int x = random.nextInt(29) - 14;
            int z = 34 + random.nextInt(38);
            if (Math.abs(Math.abs(x) - PILLAR_X) < 5 && Math.abs(z - PILLAR_Z) < 6) continue;
            if (random.nextInt(4) == 0) set(x, HALL_TOP - 1, z, Blocks.COBWEB.defaultBlockState());
            else chainDown(x, HALL_TOP - 1, z, 2 + random.nextInt(7));
        }
        // круг оков под пленником
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (Math.abs(d - 8.5) < 0.55 || Math.abs(d - 5.0) < 0.55 || (d < 8.5 && (x == 0 || z == 0))) {
                    set(x, 0, PILLAR_Z + z, rune());
                } else if (d < 8.5) {
                    set(x, 0, PILLAR_Z + z, brickOld());
                }
            }
        }
        // дорожка от входа и память о проклятом храме
        for (int z = 31; z < PILLAR_Z - 9; z++) {
            for (int x = -2; x <= 2; x++) set(x, 0, z, Math.abs(x) == 2 ? brick() : ModBlocks.SYLVARIA_PRISON_TILES.get().defaultBlockState());
        }
        for (int z = 34; z <= 44; z += 5) {
            for (int side = -1; side <= 1; side += 2) {
                for (int y = 1; y <= 3; y++) set(side * 4, y, z, ModBlocks.SYLVARIA_TEMPLE_PILLAR.get().defaultBlockState());
                set(side * 4, 4, z, ModBlocks.SYLVARIA_DARK_BRICKS_RUNED.get().defaultBlockState());
            }
        }
        for (int i = 0; i < 40; i++) {
            int x = random.nextInt(31) - 15;
            int z = 33 + random.nextInt(40);
            if (Math.abs(x) > 3 && Math.sqrt(x * x + (z - PILLAR_Z) * (z - PILLAR_Z)) > 10) rubble(x, z, 1);
        }
    }

    /** Две исполинские колонны, к которым прикован демон. */
    private void pillars() {
        for (int side = -1; side <= 1; side += 2) {
            int cx = side * PILLAR_X;
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    int ax = Math.abs(x);
                    int az = Math.abs(z);
                    if (ax == 4 && az == 4) continue;
                    // широкое основание и капитель
                    for (int y = 1; y <= 2; y++) set(cx + x, y, PILLAR_Z + z, y == 1 ? brickOld() : brick());
                    for (int y = HALL_TOP - 2; y < HALL_TOP; y++) set(cx + x, y, PILLAR_Z + z, brickOld());
                    if (ax <= 3 && az <= 3 && !(ax == 3 && az == 3)) {
                        for (int y = 3; y < HALL_TOP - 2; y++) {
                            boolean band = y == 6 || y == 12 || y == 18;
                            boolean edge = ax == 3 || az == 3;
                            BlockState s = band ? (edge ? rune() : brick())
                                    : edge && random.nextInt(14) == 0 ? ModBlocks.SYLVARIA_PRISON_BRICKS_CRACKED.get().defaultBlockState()
                                    : pillar(Direction.Axis.Y);
                            set(cx + x, y, PILLAR_Z + z, s);
                        }
                    }
                }
            }
            // выступающие пояса
            for (int y : new int[]{6, 12, 18}) {
                for (int i = -2; i <= 2; i++) {
                    set(cx + i, y, PILLAR_Z - 4, slab());
                    set(cx + i, y, PILLAR_Z + 4, slab());
                    set(cx - side * 4, y, PILLAR_Z + i, slab());
                }
            }
        }
    }

    /** Цепи от колонн к кандалам, печати и пустое пока место пленника. */
    private void bindings() {
        for (int side = -1; side <= 1; side += 2) {
            // запястья на высоте 8, щиколотки на высоте 3
            for (int[] anchor : new int[][]{{8, 3}, {3, 4}}) {
                int y = anchor[0];
                int end = anchor[1];
                for (int x = PILLAR_X - 4; x > end; x--) set(side * x, y, PILLAR_Z, chain(Direction.Axis.X));
                set(side * end, y, PILLAR_Z, ModBlocks.SYLVARIA_PRISON_SHACKLE.get().defaultBlockState());
                set(side * (PILLAR_X - 3), y, PILLAR_Z, rune());
                set(side * (PILLAR_X - 3), y, PILLAR_Z - 1, brick());
                set(side * (PILLAR_X - 3), y, PILLAR_Z + 1, brick());
            }
            // верхняя цепь на плечи идёт из свода
            chainDown(side * 2, HALL_TOP - 1, PILLAR_Z, HALL_TOP - 12);
            set(side * 2, 11, PILLAR_Z, ModBlocks.SYLVARIA_PRISON_SHACKLE.get().defaultBlockState());
        }
        for (BlockPos seal : SEALS) {
            level.setBlock(seal, ModBlocks.SYLVARIA_PRISON_SEAL.get().defaultBlockState(), 2);
            level.setBlock(seal.below(), rune(), 2);
        }
        for (int x : new int[]{-7, 7}) {
            for (int z : new int[]{PILLAR_Z - 7, PILLAR_Z + 7}) {
                set(x, 1, z, brick());
                brazier(x, 2, z);
            }
        }
    }

    private void gate() {
        room(-4, 4, 0, 9, 76, 80);
        opening(-2, 2, 1, 6, 75, 75);
        portal(79, -1);
        for (int y = 1; y <= 8; y++) {
            set(-3, y, 75, pillar(Direction.Axis.Y));
            set(3, y, 75, pillar(Direction.Axis.Y));
        }
        for (int x = -3; x <= 3; x++) set(x, 7, 75, rune());
        for (int x = -2; x <= 2; x++) {
            for (int y = 1; y <= 6; y++) set(x, y, 76, ModBlocks.SYLVARIA_PRISON_GATE.get().defaultBlockState());
        }
    }

    // ---------------------------------------------------------------- кирпичики

    private void set(int x, int y, int z, BlockState state) {
        level.setBlock(ORIGIN.offset(x, y, z), state, 2);
    }

    /** Пустое помещение с глухой оболочкой в два блока. */
    private void room(int x1, int x2, int y1, int y2, int z1, int z2) {
        for (int x = x1 - 1; x <= x2 + 1; x++) {
            for (int y = y1 - 1; y <= y2 + 1; y++) {
                for (int z = z1 - 1; z <= z2 + 1; z++) {
                    boolean inside = x >= x1 && x <= x2 && y > y1 && y < y2 && z >= z1 && z <= z2;
                    if (inside) {
                        set(x, y, z, air());
                    } else if (level.getBlockState(ORIGIN.offset(x, y, z)).isAir()) {
                        // уже вырытые соседние помещения не замуровываем
                        boolean floor = y == y1 && x >= x1 && x <= x2 && z >= z1 && z <= z2;
                        set(x, y, z, floor ? ModBlocks.SYLVARIA_PRISON_TILES.get().defaultBlockState() : brickOld());
                    }
                }
            }
        }
    }

    private void opening(int x1, int x2, int y1, int y2, int z1, int z2) {
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) set(x, y, z, air());
            }
        }
    }

    private void portal(int z, int facing) {
        BlockState frame = ModBlocks.PORTAL_FRAME.get().defaultBlockState();
        BlockState portal = ModBlocks.SYLVARIA_PORTAL.get().defaultBlockState()
                .setValue(SylvariaPortalBlock.AXIS, Direction.Axis.X);
        for (int x = -2; x <= 2; x++) {
            for (int y = 0; y <= 5; y++) {
                boolean border = Math.abs(x) == 2 || y == 0 || y == 5;
                set(x, y, z, border ? frame : portal);
            }
        }
    }

    private void rubble(int x, int z, int size) {
        for (int i = 0; i < size; i++) {
            int dx = x + random.nextInt(3) - 1;
            int dz = z + random.nextInt(3) - 1;
            if (!level.getBlockState(ORIGIN.offset(dx, 1, dz)).isAir()
                    || level.getBlockState(ORIGIN.offset(dx, 0, dz)).isAir()) continue;
            int kind = random.nextInt(4);
            set(dx, 1, dz, kind == 0 ? ModBlocks.SYLVARIA_PRISON_BRICKS_CRACKED.get().defaultBlockState()
                    : kind == 1 ? stairs(Direction.Plane.HORIZONTAL.getRandomDirection(random)) : slab());
        }
    }

    private void chainDown(int x, int top, int z, int length) {
        for (int i = 0; i < length; i++) set(x, top - i, z, chain(Direction.Axis.Y));
    }

    private void brazier(int x, int y, int z) {
        set(x, y, z, ModBlocks.SYLVARIA_PRISON_BRAZIER.get().defaultBlockState());
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    private static BlockState brick() {
        return ModBlocks.SYLVARIA_PRISON_BRICKS.get().defaultBlockState();
    }

    private BlockState brickOld() {
        int roll = random.nextInt(20);
        Block block = roll < 3 ? ModBlocks.SYLVARIA_PRISON_BRICKS_CRACKED.get()
                : roll < 5 ? ModBlocks.SYLVARIA_PRISON_BRICKS_MOSSY.get() : ModBlocks.SYLVARIA_PRISON_BRICKS.get();
        return block.defaultBlockState();
    }

    private static BlockState rune() {
        return ModBlocks.SYLVARIA_PRISON_RUNE.get().defaultBlockState();
    }

    private static BlockState slab() {
        return ModBlocks.SYLVARIA_PRISON_BRICK_SLAB.get().defaultBlockState();
    }

    private static BlockState stairs(Direction facing) {
        return ModBlocks.SYLVARIA_PRISON_BRICK_STAIRS.get().defaultBlockState().setValue(ChestBlock.FACING, facing);
    }

    private static BlockState pillar(Direction.Axis axis) {
        return ModBlocks.SYLVARIA_PRISON_PILLAR.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static BlockState chain(Direction.Axis axis) {
        return ModBlocks.SYLVARIA_PRISON_CHAIN.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    /** Секции решётки идут вдоль оси z. */
    private static BlockState bars() {
        return ModBlocks.SYLVARIA_PRISON_BARS.get().defaultBlockState()
                .setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(Direction.NORTH), true)
                .setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(Direction.SOUTH), true);
    }
}
