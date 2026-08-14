package net.sylvariamod.client.state;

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
 *
 * ИСПРАВЛЕНО по логу сборки: изначально сглаживание масштабировалось на реальное время кадра
 * через Minecraft.getInstance().getDeltaFrameTime() - компилятор подтвердил, что такого
 * метода в этой сборке нет ("cannot find symbol"). Заменено на фиксированный шаг за кадр:
 * ClientFrameTicker вызывает advanceFrame() ровно раз на TickEvent.RenderTickEvent, а это
 * событие само по себе уже "раз в отрисованный кадр" - для сглаживания этого достаточно, без
 * привязки к секундам. Единственная разница со старым планом - скорость перехода чуть
 * зависит от FPS (быстрее на высоком FPS), что для визуального эффекта тумана некритично.
 */
public final class ClientDeathZoneState {

    private static volatile boolean inZone = false;
    private static volatile float targetIntensity = 0.0F;
    private static volatile int curseLevel = 0;
    private static volatile boolean bloodMoonActive = false;

    // Значение, которое реально используется при рендере - плавно едет к targetIntensity.
    private static float displayIntensity = 0.0F;

    // Доля пути к цели, проходимая за один кадр. 0.12 даёт плавный переход примерно за
    // 15-25 кадров - достаточно быстро, чтобы не выглядеть "заторможенным", и достаточно
    // медленно, чтобы не было видно скачков.
    private static final float STEP_PER_FRAME = 0.12F;

    private ClientDeathZoneState() {
    }

    public static void apply(DeathZoneSyncPacket packet) {
        inZone = packet.inZone();
        targetIntensity = packet.intensity();
        curseLevel = packet.curseLevel();
        bloodMoonActive = packet.bloodMoonActive();

        // ВРЕМЕННАЯ ДИАГНОСТИКА (для поиска "тумана/проклятия нет, хотя убийство животных и
        // запрет спавна работают" - это доказывает, что сервер детектит зону верно, вопрос
        // именно в доставке/применении на клиенте). Пишем в чат при каждом полученном пакете -
        // если сообщения появляются при подходе к алтарю, значит сеть работает и дело в самом
        // рендере тумана; если сообщений нет вообще - пакет не доходит или не отправляется.
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "[Sylvaria-debug] пакет получен: inZone=" + inZone + " intensity=" + targetIntensity
                            + " curseLevel=" + curseLevel + " bloodMoon=" + bloodMoonActive), false);
        }
    }

    /**
     * Продвигает сглаживание РОВНО один раз за кадр - вызывается только из
     * ClientFrameTicker (TickEvent.RenderTickEvent), а не из каждого fog-хука по отдельности.
     * Если бы каждый читающий хук сам продвигал сглаживание, за один кадр оно шагало бы
     * несколько раз (fog color + fog density = 2 разных места) и скорость перехода зависела
     * бы от того, сколько хуков в этом кадре сработало - ровно тот же класс проблем, что и
     * мигание в старой реализации, просто на новом месте.
     */
    public static void advanceFrame() {
        displayIntensity += (targetIntensity - displayIntensity) * STEP_PER_FRAME;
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
