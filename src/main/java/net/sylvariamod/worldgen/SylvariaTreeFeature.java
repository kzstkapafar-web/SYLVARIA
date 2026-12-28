package net.sylvariamod.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;
import net.sylvariamod.block.ModBlocks;
import net.sylvariamod.block.OrangeLeavesBlock;
import net.sylvariamod.block.SylvariaStrandBlock;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Дерево из изогнутых сужающихся ветвей: толстые части - блоки коры, тонкие - блоки-ветви,
 * на концах рваные облака листвы. Четыре породы отличаются формой и материалом.
 */
public class SylvariaTreeFeature extends SylvariaFeature {

    private static final int ORANGE_FRUIT_MIN = 26;

    public enum Kind { ANCIENT, MOON, WILLOW, WITHERED, ORANGE }

    private final Kind kind;

    public SylvariaTreeFeature(Kind kind) {
        this.kind = kind;
    }

    /** Всё, из чего состоит одно дерево, до записи в мир. */
    private static final class Plan {
        final Map<BlockPos, Direction.Axis> wood = new LinkedHashMap<>();
        final Set<BlockPos> twigs = new LinkedHashSet<>();
        final Set<BlockPos> leaves = new LinkedHashSet<>();
        final List<BlockPos> tips = new ArrayList<>();
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (!onSoil(level, origin)) return false;

        Plan plan = new Plan();
        Vec3 base = Vec3.atCenterOf(origin);
        double turn = random.nextDouble() * Math.PI * 2;
        double height = switch (kind) {
            case ANCIENT -> 12 + random.nextInt(9);
            case MOON -> 7 + random.nextInt(5);
            case WILLOW -> 6 + random.nextInt(4);
            case WITHERED -> 7 + random.nextInt(6);
            case ORANGE -> 8 + random.nextInt(3);
        };
        double girth = kind == Kind.ORANGE ? 1.25 : kind == Kind.ANCIENT ? 1.7 : kind == Kind.WILLOW ? 1.1 : 0.9;

        // ствол: лёгкий изгиб в случайную сторону
        Vec3 lean = new Vec3(Math.cos(turn), 0, Math.sin(turn)).scale(kind == Kind.ANCIENT ? 1.5 : 2.5);
        Vec3 top = kind == Kind.ORANGE ? twistedTrunk(plan, base, height, turn)
                : limb(plan, base, base.add(lean.x, height, lean.z), lean.scale(-0.6), girth, girth * 0.55);

        // корни расползаются по земле
        int roots = kind == Kind.ANCIENT ? 7 : kind == Kind.ORANGE ? 6 : 4;
        for (int i = 0; i < roots; i++) {
            double a = turn + i * Math.PI * 2 / roots + random.nextDouble() * 0.6;
            double len = girth * 1.5 + 1 + random.nextDouble() * 3;
            limb(plan, base.add(0, 1.2 * girth, 0), base.add(Math.cos(a) * len, -1.2, Math.sin(a) * len),
                    new Vec3(0, -0.8, 0), girth * 0.55, 0.42);
        }

        int limbs = switch (kind) {
            case ANCIENT -> 6 + random.nextInt(3);
            case MOON -> 4 + random.nextInt(3);
            case WILLOW -> 5 + random.nextInt(3);
            case WITHERED -> 3 + random.nextInt(3);
            case ORANGE -> 6 + random.nextInt(2);
        };
        for (int i = 0; i < limbs; i++) {
            double a = turn + i * 2.399963 + random.nextDouble() * 0.5; // золотой угол: ветви не совпадают
            double t = (kind == Kind.ORANGE ? 0.55 : 0.4) + (kind == Kind.ORANGE ? 0.45 : 0.6) * i / limbs;
            Vec3 from = base.lerp(top, t);
            double len = (kind == Kind.ANCIENT ? 6.5 : kind == Kind.ORANGE ? 4.8 : 4.5) + random.nextDouble() * 3.5 * (1.2 - t * 0.5);
            double rise = kind == Kind.WILLOW ? 2.0 : kind == Kind.ORANGE ? 0.8 + random.nextDouble() * 2 : 1.5 + random.nextDouble() * 3;
            Vec3 to = from.add(Math.cos(a) * len, rise, Math.sin(a) * len);
            Vec3 bend = new Vec3(0, kind == Kind.WITHERED ? -1.5 : kind == Kind.ORANGE ? 2.2 : 1.8, 0);
            limb(plan, from, to, bend, Math.max(0.5, girth * 0.45), 0.25);
            plan.tips.add(BlockPos.containing(to));
            // боковая веточка
            Vec3 mid = from.lerp(to, 0.6).add(0, bend.y * 0.5, 0);
            double a2 = a + (random.nextBoolean() ? 1.1 : -1.1);
            Vec3 side = mid.add(Math.cos(a2) * len * 0.45, 1 + random.nextDouble() * 1.5, Math.sin(a2) * len * 0.45);
            limb(plan, mid, side, Vec3.ZERO, 0.25, 0.2);
            plan.tips.add(BlockPos.containing(side));
        }
        plan.tips.add(BlockPos.containing(top));

        if (kind != Kind.WITHERED) {
            for (BlockPos tip : plan.tips) {
                switch (kind) {
                    case ANCIENT -> cloud(plan, tip.above(), 2.4 + random.nextDouble() * 1.2, 1.2, random);
                    case ORANGE -> cloud(plan, tip.above(), 2.2 + random.nextDouble() * 0.7, 1.3, random);
                    case MOON -> cloud(plan, tip, 1.9 + random.nextDouble() * 0.7, 1.1, random);
                    default -> cloud(plan, tip.above(), 2.1 + random.nextDouble() * 0.8, 1.0, random);
                }
            }
        }
        write(level, random, plan);
        return true;
    }

    /** Два ствола, свитые друг с другом, расходятся от корней и сходятся под кроной. */
    private static Vec3 twistedTrunk(Plan plan, Vec3 base, double height, double turn) {
        int parts = 8;
        for (int strand = 0; strand < 2; strand++) {
            Vec3 prev = base;
            for (int i = 1; i <= parts; i++) {
                double t = (double) i / parts;
                double angle = turn + strand * Math.PI + t * Math.PI * 1.7;
                double spread = 1.35 * Math.sin(t * Math.PI);
                Vec3 next = base.add(Math.cos(angle) * spread, height * t, Math.sin(angle) * spread);
                limb(plan, prev, next, Vec3.ZERO, 0.85 - 0.3 * t, 0.85 - 0.3 * (t + 1.0 / parts));
                prev = next;
            }
        }
        return base.add(0, height, 0);
    }

    /** Плоды на наружной листве; часть ещё в цвету. */
    private static void hangFruit(WorldGenLevel level, RandomSource random, List<BlockPos> leaves) {
        List<BlockPos> outside = new ArrayList<>();
        for (BlockPos leaf : leaves) {
            for (Direction dir : Direction.values()) {
                if (dir != Direction.UP && level.getBlockState(leaf.relative(dir)).isAir()) {
                    outside.add(leaf);
                    break;
                }
            }
        }
        int left = ORANGE_FRUIT_MIN + random.nextInt(14);
        while (left > 0 && !outside.isEmpty()) {
            BlockPos p = outside.remove(random.nextInt(outside.size()));
            level.setBlock(p, level.getBlockState(p).setValue(OrangeLeavesBlock.FRUIT, random.nextInt(5) == 0 ? 1 : 2), 2);
            left--;
        }
    }

    /** Мох у корней выделяет редкое плодовое дерево среди леса. */
    private static void mossRing(WorldGenLevel level, RandomSource random, Plan plan) {
        BlockPos first = plan.wood.keySet().iterator().next();
        BlockState moss = ModBlocks.SYLVARIA_MOSS_CARPET.get().defaultBlockState();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                BlockPos p = first.offset(x, 0, z);
                if (x * x + z * z <= 18 && random.nextInt(3) != 0 && level.ensureCanWrite(p)
                        && level.getBlockState(p).isAir() && onSoil(level, p)) {
                    level.setBlock(p, moss, 2);
                }
            }
        }
    }

    /** Ветвь по дуге от a к b; радиус плавно убывает. Возвращает конец. */
    private static Vec3 limb(Plan plan, Vec3 a, Vec3 b, Vec3 bend, double r0, double r1) {
        int steps = (int) Math.ceil(a.distanceTo(b) * 3) + 1;
        BlockPos prev = BlockPos.containing(a);
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            Vec3 p = a.lerp(b, t).add(bend.scale(Math.sin(t * Math.PI)));
            double r = r0 + (r1 - r0) * t;
            BlockPos cur = BlockPos.containing(p);
            Vec3 d = b.subtract(a);
            Direction.Axis axis = Math.abs(d.y) >= Math.max(Math.abs(d.x), Math.abs(d.z)) ? Direction.Axis.Y
                    : Math.abs(d.x) > Math.abs(d.z) ? Direction.Axis.X : Direction.Axis.Z;
            // идём по одной оси за раз, чтобы соседние блоки касались гранями
            BlockPos step = prev;
            while (true) {
                if (r >= 0.4) {
                    int reach = (int) Math.ceil(r);
                    for (BlockPos q : BlockPos.betweenClosed(step.offset(-reach, 0, -reach), step.offset(reach, 0, reach))) {
                        double dx = q.getX() + 0.5 - p.x;
                        double dz = q.getZ() + 0.5 - p.z;
                        if (q.equals(step) || (r > 0.75 && dx * dx + dz * dz <= r * r)) {
                            plan.wood.putIfAbsent(q.immutable(), axis);
                        }
                    }
                } else {
                    plan.twigs.add(step);
                }
                if (step.equals(cur)) break;
                if (step.getX() != cur.getX()) step = step.offset(Integer.signum(cur.getX() - step.getX()), 0, 0);
                else if (step.getZ() != cur.getZ()) step = step.offset(0, 0, Integer.signum(cur.getZ() - step.getZ()));
                else step = step.offset(0, Integer.signum(cur.getY() - step.getY()), 0);
            }
            prev = cur;
        }
        return b;
    }

    private static void cloud(Plan plan, BlockPos center, double radius, double half, RandomSource random) {
        int r = (int) Math.ceil(radius);
        int h = (int) Math.ceil(half);
        for (int x = -r; x <= r; x++) {
            for (int y = -h; y <= h; y++) {
                for (int z = -r; z <= r; z++) {
                    double d = (x * x + z * z) / (radius * radius) + (y * y) / (half * half);
                    if (d <= 1.0 && (d < 0.55 || random.nextFloat() < 0.55F)) {
                        plan.leaves.add(center.offset(x, y, z));
                    }
                }
            }
        }
    }

    private void write(WorldGenLevel level, RandomSource random, Plan plan) {
        Block log = switch (kind) {
            case MOON -> ModBlocks.SYLVARIA_MOON_LOG.get();
            case WITHERED -> ModBlocks.SYLVARIA_WITHERED_LOG.get();
            case ORANGE -> ModBlocks.SYLVARIA_ORANGE_LOG.get();
            default -> ModBlocks.SYLVARIA_WOOD.get();
        };
        Block twig = switch (kind) {
            case MOON -> ModBlocks.SYLVARIA_MOON_BRANCH.get();
            case WITHERED -> ModBlocks.SYLVARIA_WITHERED_BRANCH.get();
            case ORANGE -> ModBlocks.SYLVARIA_ORANGE_BRANCH.get();
            default -> ModBlocks.SYLVARIA_BRANCH.get();
        };
        plan.wood.forEach((pos, axis) -> put(level, pos, log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis)));

        Set<BlockPos> skeleton = new LinkedHashSet<>(plan.wood.keySet());
        skeleton.addAll(plan.twigs);
        for (BlockPos pos : plan.twigs) {
            if (plan.wood.containsKey(pos)) continue;
            BlockState state = twig.defaultBlockState();
            for (Direction dir : Direction.values()) {
                state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(dir), skeleton.contains(pos.relative(dir)));
            }
            put(level, pos, state);
        }
        if (kind == Kind.WITHERED) return;

        BlockState leaf = (kind == Kind.MOON ? ModBlocks.SYLVARIA_BLOSSOM_LEAVES.get()
                : kind == Kind.WILLOW ? ModBlocks.SYLVARIA_MARSH_LEAVES.get()
                : kind == Kind.ORANGE ? ModBlocks.SYLVARIA_ORANGE_LEAVES.get()
                : ModBlocks.SYLVARIA_LEAVES.get()).defaultBlockState();

        // листва волнами от древесины с честным distance: не опадает, пока дерево стоит
        List<BlockPos> frontier = new ArrayList<>(skeleton);
        List<BlockPos> placed = new ArrayList<>();
        for (int distance = 1; distance <= 6 && !frontier.isEmpty(); distance++) {
            List<BlockPos> next = new ArrayList<>();
            for (BlockPos from : frontier) {
                for (Direction dir : Direction.values()) {
                    BlockPos p = from.relative(dir);
                    if (plan.leaves.remove(p) && level.ensureCanWrite(p) && level.getBlockState(p).isAir()) {
                        level.setBlock(p, leaf.setValue(LeavesBlock.DISTANCE, distance), 2);
                        next.add(p);
                        placed.add(p);
                    }
                }
            }
            frontier = next;
        }

        if (kind == Kind.ORANGE) {
            hangFruit(level, random, placed);
            mossRing(level, random, plan);
            return;
        }

        // свисающие пряди у ивы и лунного дерева
        int chance = kind == Kind.WILLOW ? 3 : kind == Kind.MOON ? 4 : 30;
        BlockState strand = ModBlocks.SYLVARIA_WILLOW_STRAND.get().defaultBlockState();
        for (BlockPos pos : placed) {
            if (random.nextInt(chance) != 0 || !level.getBlockState(pos.below()).isAir()) continue;
            int length = 1 + random.nextInt(kind == Kind.WILLOW ? 5 : 3);
            BlockPos p = pos.below();
            for (int i = 0; i < length && level.ensureCanWrite(p) && level.getBlockState(p).isAir(); i++) {
                boolean tip = i == length - 1 || !level.getBlockState(p.below()).isAir();
                level.setBlock(p, strand.setValue(SylvariaStrandBlock.TIP, tip), 2);
                if (tip) break;
                p = p.below();
            }
        }
    }
}
