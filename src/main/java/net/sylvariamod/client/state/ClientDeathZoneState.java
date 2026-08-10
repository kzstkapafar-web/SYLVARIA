package net.sylvariamod.client.state;

import net.minecraft.client.Minecraft;
import net.sylvariamod.network.DeathZoneSyncPacket;

/**
 * Пассивное клиентское зеркало серверного состояния зоны. Никогда не сканирует блоки и не
 * принимает решений сама - только хранит последний пакет от DeathZoneManager и сглаживает
 * его для рендера.
 *
 * ВАЖНО про причину мигания в старой реализации: там "интенсивность" обновлялась в
 * ClientTickEvent (раз в 5 тиков = 4 раза/сек) и сразу использовалась в fog-событиях,
 * которые вызываются на кадр (может быть 60-240 раз/сек). Между двумя обновлениями значение
 * не менялось вообще, а потом резко скакало - на высоком FPS это заметно как дрожание.
 * Здесь сглаживание идёт в САМОМ рендер-хуке (см. TempleZoneClientHandler) с шагом,
 * зависящим от Minecraft.getInstance().getDeltaFrameTime() - то есть от реального времени
 * кадра, а не от тика, поэтому результат одинаково плавный на любом FPS.
 */
public final class ClientDeathZoneState {

    private static volatile boolean inZone = false;
    private static volatile float targetIntensity = 0.0F;
    private static volatile int curseLevel = 0;
    private static volatile boolean bloodMoonActive = false;

    // Значение, которое реально используется при рендере - плавно едет к targetIntensity.
    private static float displayIntensity = 0.0F;

    private ClientDeathZoneState() {
    }

    public static void apply(DeathZoneSyncPacket packet) {
        inZone = packet.inZone();
        targetIntensity = packet.intensity();
        curseLevel = packet.curseLevel();
        bloodMoonActive = packet.bloodMoonActive();
    }

    /**
     * Продвигает сглаживание РОВНО один раз за кадр - вызывается только из
     * ClientFrameTicker (TickEvent.RenderTickEvent), а не из каждого fog/overlay хука по
     * отдельности. Если бы каждый читающий хук сам продвигал сглаживание, за один кадр оно
     * шагало бы несколько раз (fog color + fog density + виньетка = 3 разных места) и
     * скорость перехода зависела бы от того, сколько хуков в этом кадре сработало -
     * ровно тот же класс проблем, что и мигание в старой реализации, просто на новом месте.
     */
    public static void advanceFrame() {
        float delta = Minecraft.getInstance().getDeltaFrameTime();
        // Коэффициент подобран так, чтобы переход занимал ~0.5-0.7 сек вне зависимости от FPS.
        float speed = 1.0F - (float) Math.pow(0.02D, delta);
        displayIntensity += (targetIntensity - displayIntensity) * speed;
        if (Math.abs(displayIntensity - targetIntensity) < 0.001F) {
            displayIntensity = targetIntensity;
        }
    }

    /** Читает уже посчитанное на этот кадр значение. Не продвигает сглаживание. */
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

    /** Сброс при выходе из мира/переподключении, чтобы не унести старое состояние с сервера. */
    public static void reset() {
        inZone = false;
        targetIntensity = 0.0F;
        curseLevel = 0;
        bloodMoonActive = false;
        displayIntensity = 0.0F;
    }
}
