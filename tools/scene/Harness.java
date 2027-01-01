import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.sylvariamod.block.ModBlocks;
import net.sylvariamod.worldgen.*;

/** Строит участок мира по заданию и запускает настоящие фичи мода. */
public class Harness implements WorldGenLevel {
    final Map<BlockPos, BlockState> world = new HashMap<>();
    final Map<Long, Integer> top = new HashMap<>();
    int size, chunkX, chunkZ, outside;
    boolean unlimited;

    public BlockState getBlockState(BlockPos p) { return world.getOrDefault(p, Blocks.AIR.defaultBlockState()); }
    private boolean writable(BlockPos p) {
        return unlimited || Math.abs((p.getX() >> 4) - chunkX) <= 1 && Math.abs((p.getZ() >> 4) - chunkZ) <= 1;
    }
    public boolean ensureCanWrite(BlockPos p) { return writable(p); }
    public boolean setBlock(BlockPos p, BlockState s, int flags) {
        if (!writable(p)) { outside++; return false; }
        if (!unlimited && (p.getX() < 0 || p.getZ() < 0 || p.getX() >= size || p.getZ() >= size)) return false;
        if (s.isAir()) { world.remove(p); return true; }
        world.put(p, s);
        top.merge(key(p.getX(), p.getZ()), p.getY(), Math::max);
        return true;
    }
    static long key(int x, int z) { return ((long) x << 32) ^ (z & 0xffffffffL); }
    public long getSeed() { return 1234L; }
    public int getHeight(Heightmap.Types t, int x, int z) {
        for (int y = top.getOrDefault(key(x, z), 0); y > 0; y--) {
            BlockState s = getBlockState(new BlockPos(x, y, z));
            boolean water = !s.getFluidState().isEmpty();
            boolean counts = switch (t) {
                case OCEAN_FLOOR, OCEAN_FLOOR_WG -> s.isSolid();
                case MOTION_BLOCKING -> s.isSolid() || water;
                case MOTION_BLOCKING_NO_LEAVES -> (s.isSolid() || water) && !s.is("leaves");
                default -> !s.isAir();
            };
            if (counts) return y + 1;
        }
        return 0;
    }

    static Feature<?> feature(String n) {
        return switch (n) {
            case "ancient_tree" -> new SylvariaTreeFeature(SylvariaTreeFeature.Kind.ANCIENT);
            case "moon_tree" -> new SylvariaTreeFeature(SylvariaTreeFeature.Kind.MOON);
            case "willow_tree" -> new SylvariaTreeFeature(SylvariaTreeFeature.Kind.WILLOW);
            case "withered_tree" -> new SylvariaTreeFeature(SylvariaTreeFeature.Kind.WITHERED);
            case "ancient_cover" -> new GroundCoverFeature(GroundCoverFeature.Theme.ANCIENT);
            case "moon_cover" -> new GroundCoverFeature(GroundCoverFeature.Theme.MOON);
            case "marsh_cover" -> new GroundCoverFeature(GroundCoverFeature.Theme.MARSH);
            case "crystal_cover" -> new GroundCoverFeature(GroundCoverFeature.Theme.CRYSTAL);
            case "withered_cover" -> new GroundCoverFeature(GroundCoverFeature.Theme.WITHERED);
            case "crystal_cluster" -> new CrystalClusterFeature();
            case "boulder" -> new BoulderFeature();
            case "smooth_slope" -> new SmoothSlopeFeature();
            case "orange_tree" -> new OrangeTreeFeature();
            case "fallen_log" -> new FallenLogFeature();
            case "grand_temple" -> new GrandTempleFeature();
            case "flower_alley" -> new FlowerAlleyFeature(null);
            case "hanging_pod" -> new HangingPodFeature(null);
            default -> null;
        };
    }

    static Block block(String n) throws Exception {
        if (n.equals("water")) return Blocks.WATER;
        if (n.equals("gravel")) return Blocks.GRAVEL;
        return ((ModBlocks.Reg) ModBlocks.class.getField("SYLVARIA_" + n.toUpperCase()).get(null)).get();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) throws Exception {
        Harness h = new Harness();
        RandomSource random = RandomSource.create(Long.parseLong(args[2]));
        for (String line : Files.readAllLines(Path.of(args[0]))) {
            String[] a = line.split(" ");
            if (a[0].equals("size")) h.size = Integer.parseInt(a[1]);
            else if (a[0].equals("prison")) {
                h.unlimited = true;
                net.sylvariamod.prison.PrisonBuilder.build(h);
                if (a.length > 1) net.sylvariamod.prison.PrisonBuilder.openGate(h);
            }
            else if (a[0].equals("col")) {           // col x z height top under water
                int x = Integer.parseInt(a[1]), z = Integer.parseInt(a[2]), y = Integer.parseInt(a[3]);
                h.chunkX = x >> 4; h.chunkZ = z >> 4;
                for (int i = Math.max(1, y - 5); i <= y; i++)
                    h.setBlock(new BlockPos(x, i, z), block(i == y ? a[4] : a[5]).defaultBlockState(), 2);
                for (int i = y + 1; i <= Integer.parseInt(a[6]); i++)
                    h.setBlock(new BlockPos(x, i, z), Blocks.WATER.defaultBlockState(), 2);
            } else if (a[0].equals("run")) {         // run feature x z heightmap
                int x = Integer.parseInt(a[2]), z = Integer.parseInt(a[3]);
                h.chunkX = x >> 4; h.chunkZ = z >> 4;
                Feature f = feature(a[1]);
                if (f == null) continue;
                int y = a[4].equals("NONE") ? 0 : h.getHeight(Heightmap.Types.valueOf(a[4]), x, z);
                f.place(new FeaturePlaceContext(h, random, new BlockPos(x, y, z)));
            }
        }
        // проверки, которые в игре проявились бы сломанными блоками
        Map<String, Integer> floating = new TreeMap<>();
        for (var e : h.world.entrySet()) {
            BlockState s = e.getValue(); String n = s.block.name; BlockPos p = e.getKey();
            boolean bad = false;
            if (s.block instanceof BushBlock && !n.equals("willow_strand") && !n.equals("glow_pod")) {
                bad = "upper".equals(String.valueOf(s.values.get("half"))) ? h.getBlockState(p.below()).block != s.block
                        : !s.block.survives(h, p);
            } else if (n.equals("willow_strand") || n.equals("glow_pod")) {
                BlockState up = h.getBlockState(p.above());
                bad = !(up.is("leaves") || up.is("logs") || up.block == s.block);
            }
            if (bad) floating.merge(n, 1, Integer::sum);
        }
        System.out.println("outside=" + h.outside + " floating=" + floating);
        try (PrintWriter w = new PrintWriter(args[1])) {
            h.world.forEach((p, s) -> {
                if (s.isAir()) return;
                StringBuilder b = new StringBuilder(p.getX() + " " + p.getY() + " " + p.getZ() + " " + s.block.name);
                s.values.forEach((k, v) -> b.append(' ').append(k).append('=').append(v.toString().toLowerCase()));
                w.println(b);
            });
        }
    }
}
