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
    private static final float OUTER_FOG_DISTANCE = 16.0F;
    // Дальность тумана в упор к алтарю (intensity -> 1) - плотный туман вокруг игрока.
    private static final float INNER_FOG_DISTANCE = 3.5F;

    private static final float OUTER_FOG_START = 4.0F;
    private static final float INNER_FOG_START = 0.6F;

    private static final float FOG_RED = 0.20F;
    private static final float FOG_GREEN = 0.018F;
    private static final float FOG_BLUE = 0.055F;

    // Проклятие максимального уровня делает туман заметно темнее и краснее.
    private static final float CURSE_FOG_RED = 0.05F;
    private static final float CURSE_FOG_GREEN = 0.0F;
    private static final float CURSE_FOG_BLUE = 0.0F;

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float intensity = ClientDeathZoneState.getDisplayIntensity();
        int curseLevel = ClientDeathZoneState.getCurseLevel();
        if (intensity <= 0.001F && curseLevel <= 0) return;

        float colorStrength = Math.min(0.30F + intensity * 0.35F, 0.65F);
        float targetR = lerp(FOG_RED, CURSE_FOG_RED, curseLevel / 3.0F);
        float targetG = lerp(FOG_GREEN, CURSE_FOG_GREEN, curseLevel / 3.0F);
        float targetB = lerp(FOG_BLUE, CURSE_FOG_BLUE, curseLevel / 3.0F);

        event.setRed(lerp(event.getRed(), targetR, colorStrength));
        event.setGreen(lerp(event.getGreen(), targetG, colorStrength));
        event.setBlue(lerp(event.getBlue(), targetB, colorStrength));
    }

    @SubscribeEvent
    public static void onFogDensity(ViewportEvent.RenderFog event) {
        float intensity = ClientDeathZoneState.getDisplayIntensity();
        if (intensity <= 0.001F) return;

        // Проклятие дополнительно чуть сужает дальность видимости сверх зональной интенсивности.
        int curseLevel = ClientDeathZoneState.getCurseLevel();
        float curseSqueeze = 1.0F - curseLevel * 0.08F;

        float farDistance = lerp(OUTER_FOG_DISTANCE, INNER_FOG_DISTANCE, intensity) * curseSqueeze;
        float nearDistance = lerp(OUTER_FOG_START, INNER_FOG_START, intensity);

        nearDistance = Math.max(nearDistance, 0.4F);
        farDistance = Math.max(farDistance, nearDistance + 2.0F);

        event.setNearPlaneDistance(nearDistance);
        event.setFarPlaneDistance(farDistance);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
