package net.sylvariamod.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.client.SylvariaAtmosphere;
import net.sylvariamod.client.state.ClientDeathZoneState;
import net.sylvariamod.particle.ModParticles;

/** Атмосфера вокруг игрока: у каждого биома свой набор частиц. Регистрируется из ClientSetup. */
public class SylvariaHazeSpawner {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.isPaused()) return;
        Player player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) return;
        if (level.dimension().location().toString().equals("sylvaria:prison")) {
            // холодные блики в темноте темницы
            spawnDust(level, player.blockPosition());
            return;
        }
        if (!SylvariaAtmosphere.inSylvaria(mc)) return;

        SylvariaAtmosphere.tick(level, player, ClientDeathZoneState.isBloodMoonActive());
        RandomSource random = level.random;
        BlockPos center = player.blockPosition();

        // эффект, число попыток, радиус, высота над землёй (от, до)
        switch (SylvariaAtmosphere.biome()) {
            case "sylvaria_moon_grove" -> {
                spawn(level, random, center, ModParticles.PETAL.get(), 3.0F, 20, 2, 11);
                spawn(level, random, center, ModParticles.SYLVARIA_HAZE.get(), 0.4F, 24, 0.5, 5);
            }
            case "sylvaria_marsh" -> {
                spawn(level, random, center, ModParticles.WISP.get(), 0.15F, 24, 0.6, 2.5);
                spawn(level, random, center, ModParticles.SYLVARIA_HAZE.get(), 1.0F, 20, 0.3, 3);
                spawn(level, random, center, ModParticles.SYLVARIA_MIST.get(), 1.6F, 18, 0.1, 1.2);
            }
            case "sylvaria_crystal_highlands" -> spawn(level, random, center, ModParticles.GLINT.get(), 3.0F, 24, 0.2, 9);
            case "sylvaria_dead_grove" -> {
                spawn(level, random, center, ModParticles.ASH.get(), 4.0F, 20, 0.2, 9);
                spawn(level, random, center, ModParticles.SYLVARIA_MIST.get(), 0.7F, 18, 0.1, 1.5);
            }
            default -> {
                spawn(level, random, center, ModParticles.SYLVARIA_HAZE.get(), 1.4F, 26, 0.4, 8);
                spawn(level, random, center, ModParticles.LEAF.get(), 0.7F, 18, 5, 14);
                spawn(level, random, center, ModParticles.SYLVARIA_MIST.get(), 0.3F, 16, 0.1, 1.0);
            }
        }
    }

    private static void spawnDust(ClientLevel level, BlockPos center) {
        RandomSource random = level.random;
        for (int i = 0; i < 2; i++) {
            BlockPos pos = center.offset(random.nextInt(32) - 16, random.nextInt(12) - 2, random.nextInt(32) - 16);
            if (level.getBlockState(pos).isAir()) {
                level.addParticle(ModParticles.GLINT.get(), pos.getX() + random.nextDouble(),
                        pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(), 0, 0, 0);
            }
        }
    }

    private static void spawn(ClientLevel level, RandomSource random, BlockPos center, SimpleParticleType type,
                              float rate, int radius, double low, double high) {
        int attempts = (int) rate + (random.nextFloat() < rate - (int) rate ? 1 : 0);
        for (int i = 0; i < attempts; i++) {
            int x = center.getX() + random.nextInt(radius * 2) - radius;
            int z = center.getZ() + random.nextInt(radius * 2) - radius;
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)
                    + low + random.nextDouble() * (high - low);
            BlockPos pos = BlockPos.containing(x + 0.5, y, z + 0.5);
            if (!level.getBlockState(pos).isAir() || !level.getFluidState(pos).isEmpty()) continue;
            level.addParticle(type, x + random.nextDouble(), y, z + random.nextDouble(), 0, 0, 0);
        }
    }
}
