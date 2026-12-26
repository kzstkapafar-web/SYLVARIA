package net.sylvariamod.client.state;

import net.sylvariamod.network.DeathZoneSyncPacket;

/** Последнее состояние зоны, присланное сервером. Без клиентских классов Minecraft. */
public final class ClientDeathZoneState {

    private static volatile boolean inZone = false;
    private static volatile float targetIntensity = 0.0F;
    private static volatile int curseLevel = 0;
    private static volatile boolean bloodMoonActive = false;

    private static float displayIntensity = 0.0F;
    private static long lastFrame = 0L;

    private ClientDeathZoneState() {
    }

    public static void apply(DeathZoneSyncPacket packet) {
        inZone = packet.inZone();
        targetIntensity = packet.intensity();
        curseLevel = packet.curseLevel();
        bloodMoonActive = packet.bloodMoonActive();
    }

    /** Плавное приближение к цели, не зависящее от FPS. */
    public static void advanceFrame() {
        long now = System.nanoTime();
        float seconds = lastFrame == 0L ? 0.0F : Math.min((now - lastFrame) / 1.0e9F, 0.25F);
        lastFrame = now;
        displayIntensity += (targetIntensity - displayIntensity) * (1.0F - (float) Math.exp(-4.0F * seconds));
        if (Math.abs(displayIntensity - targetIntensity) < 0.001F) {
            displayIntensity = targetIntensity;
        }
    }

    public static float getDisplayIntensity() {
        return displayIntensity;
    }

    public static boolean isInZone() {
        return inZone;
    }

    public static int getCurseLevel() {
        return curseLevel;
    }

    public static boolean isBloodMoonActive() {
        return bloodMoonActive;
    }

    public static void reset() {
        inZone = false;
        targetIntensity = 0.0F;
        curseLevel = 0;
        bloodMoonActive = false;
        displayIntensity = 0.0F;
        lastFrame = 0L;
    }
}
