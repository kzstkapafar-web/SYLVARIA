package net.sylvariamod.temple;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.client.state.ClientDeathZoneState;

/**
 * Клиентская визуальная часть кровавого тумана.
 *
 * ИСПРАВЛЕНО (финальная причина "тумана/проклятия не видно", подтверждено диагностикой в
 * чате): раньше здесь была проверка "камера в жидкости -> пропустить весь эффект целиком"
 * (mc.gameRenderer.getMainCamera().getFluidInCamera() != FogType.NONE). Алтарь в мире
 * пользователя стоит прямо у воды - диагностика показала, что сеть работает идеально (пакеты
 * с корректной intensity/curseLevel доходят непрерывно), но именно эта проверка каждый раз
 * блокировала И туман, И оттенок проклятия целиком, стоило игроку оказаться у кромки воды.
 * Проверка убрана полностью - зональный эффект алтаря теперь виден независимо от того, стоит
 * ли игрок в воде рядом с алтарём (это осознанный выбор: алтарь у воды - валидный сценарий
 * размещения структуры, эффект не должен пропадать именно там).
 *
 * Остальное поведение не менялось - см. предыдущие комментарии в истории правок: клиент не
 * ищет алтарь сам (источник истины - ClientDeathZoneState, наполняемый пакетами от
 * DeathZoneManager), сглаживание - через ClientFrameTicker раз за кадр, проклятие
 * визуализируется усилением того же тумана (в этой сборке Forge нет API для отдельного
 * GUI-оверлея без миксинов).
 */
public class TempleZoneClientHandler {

    // Максимальная дальность тумана - вне алтаря (intensity -> 0), но всё ещё в зоне.
    private static final float OUTER_FOG_DISTANCE = 12.0F;
    // Дальность тумана в упор к алтарю (intensity -> 1) - плотный туман вокруг игрока.
    private static final float INNER_FOG_DISTANCE = 2.5F;

    private static final float OUTER_FOG_START = 3.0F;
    private static final float INNER_FOG_START = 0.5F;

    // УСИЛЕНО по отзыву "слабый красный дымок и очень слабые проклятия" - было
    // 0.20/0.018/0.055 (мягкий пыльно-розовый), стало заметно темнее и насыщеннее.
    private static final float FOG_RED = 0.35F;
    private static final float FOG_GREEN = 0.01F;
    private static final float FOG_BLUE = 0.04F;

    // Проклятие максимального уровня - теперь почти чёрно-красный, а не тёмно-бордовый.
    private static final float CURSE_FOG_RED = 0.08F;
    private static final float CURSE_FOG_GREEN = 0.0F;
    private static final float CURSE_FOG_BLUE = 0.0F;

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float intensity = ClientDeathZoneState.getDisplayIntensity();
        int curseLevel = ClientDeathZoneState.getCurseLevel();
        if (intensity <= 0.001F && curseLevel <= 0) return;

        // УСИЛЕНО: было 0.30-0.65 (даже в упор к алтарю обычный цвет неба "просвечивал" почти
        // наполовину) - теперь 0.45-0.90, эффект гораздо более выраженный и заметный издалека,
        // а не только при точном совпадении интенсивности.
        float colorStrength = Math.min(0.45F + intensity * 0.45F, 0.90F);
        // Проклятие само по себе (даже при небольшой intensity) теперь ощутимо утяжеляет
        // цвет - раньше вклад curseLevel был линейным от 0 до 1/3 при первом уровне, теперь
        // сразу даёт заметную примесь.
        float curseBlend = Math.min(curseLevel / 2.0F, 1.0F);
        float targetR = lerp(FOG_RED, CURSE_FOG_RED, curseBlend);
        float targetG = lerp(FOG_GREEN, CURSE_FOG_GREEN, curseBlend);
        float targetB = lerp(FOG_BLUE, CURSE_FOG_BLUE, curseBlend);

        event.setRed(lerp(event.getRed(), targetR, colorStrength));
        event.setGreen(lerp(event.getGreen(), targetG, colorStrength));
        event.setBlue(lerp(event.getBlue(), targetB, colorStrength));
    }

    @SubscribeEvent
    public static void onFogDensity(ViewportEvent.RenderFog event) {
        float intensity = ClientDeathZoneState.getDisplayIntensity();
        if (intensity <= 0.001F) return;

        // Проклятие дополнительно сужает дальность видимости сверх зональной интенсивности -
        // усилено с 8%/уровень до 12%/уровень.
        int curseLevel = ClientDeathZoneState.getCurseLevel();
        float curseSqueeze = 1.0F - curseLevel * 0.12F;

        float farDistance = lerp(OUTER_FOG_DISTANCE, INNER_FOG_DISTANCE, intensity) * curseSqueeze;
        float nearDistance = lerp(OUTER_FOG_START, INNER_FOG_START, intensity);

        nearDistance = Math.max(nearDistance, 0.3F);
        farDistance = Math.max(farDistance, nearDistance + 1.5F);

        event.setNearPlaneDistance(nearDistance);
        event.setFarPlaneDistance(farDistance);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
