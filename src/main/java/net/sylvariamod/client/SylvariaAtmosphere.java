package net.sylvariamod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.sylvariamod.SylvariaMod;

/** Палитры неба и тумана по биомам с плавным переходом между ними. */
public final class SylvariaAtmosphere {

    /** Цвета: зенит, горизонт (он же туман), сияние; aurora - его яркость 0..1. */
    public record Palette(float[] zenith, float[] horizon, float[] aurora, float strength) {
    }

    private static Palette of(int zenith, int horizon, int aurora, float strength) {
        return new Palette(rgb(zenith), rgb(horizon), rgb(aurora), strength);
    }

    private static float[] rgb(int c) {
        return new float[]{(c >> 16 & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F};
    }

    private static final Palette ANCIENT = of(0x120C36, 0x3D2D6E, 0x3FE0B0, 0.45F);
    private static final Palette MOON = of(0x241A52, 0x8A6AA8, 0xF2A6E8, 0.55F);
    private static final Palette MARSH = of(0x07202C, 0x24525A, 0x6FF2C8, 0.30F);
    private static final Palette CRYSTAL = of(0x07143A, 0x2C5B8C, 0x55D8FF, 0.90F);
    private static final Palette WITHERED = of(0x12080E, 0x3C2430, 0x9A2F4A, 0.20F);
    private static final Palette BLOOD = of(0x14030A, 0x4A0C16, 0xD02030, 0.50F);

    private static Palette current = ANCIENT;
    private static String biome = "sylvaria_forest";

    private SylvariaAtmosphere() {
    }

    public static boolean inSylvaria(Minecraft mc) {
        return mc.level != null && mc.level.dimension().location().getNamespace().equals(SylvariaMod.MODID)
                && mc.level.dimension().location().getPath().equals("sylvaria_forest");
    }

    public static String biome() {
        return biome;
    }

    public static Palette current() {
        return current;
    }

    /** Раз в тик подтягивает палитру к биому игрока. */
    public static void tick(ClientLevel level, Player player, boolean bloodMoon) {
        biome = level.getBiome(player.blockPosition()).unwrapKey()
                .map(key -> key.location().getPath()).orElse(biome);
        Palette target = bloodMoon ? BLOOD : switch (biome) {
            case "sylvaria_moon_grove" -> MOON;
            case "sylvaria_marsh" -> MARSH;
            case "sylvaria_crystal_highlands" -> CRYSTAL;
            case "sylvaria_dead_grove" -> WITHERED;
            default -> ANCIENT;
        };
        current = new Palette(mix(current.zenith(), target.zenith()), mix(current.horizon(), target.horizon()),
                mix(current.aurora(), target.aurora()),
                current.strength() + (target.strength() - current.strength()) * 0.03F);
    }

    private static float[] mix(float[] a, float[] b) {
        return new float[]{a[0] + (b[0] - a[0]) * 0.03F, a[1] + (b[1] - a[1]) * 0.03F, a[2] + (b[2] - a[2]) * 0.03F};
    }
}
