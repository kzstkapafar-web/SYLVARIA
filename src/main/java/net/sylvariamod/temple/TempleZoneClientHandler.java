package net.sylvariamod.temple;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.client.state.ClientDeathZoneState;

/**
 * Клиентская визуальная часть тумана Sylvaria.
 *
 * ДОБАВЛЕНО по запросу "хочу густой анимированный туман в Sylvaria, но у алтаря он красился
 * анимированно в кровавый": раньше туман был ПОЛНОСТЬЮ привязан к зоне алтаря (0 вне её). Теперь
 * есть базовый ФОНОВЫЙ туман, который постоянно присутствует по всему измерению (лёгкая
 * пульсирующая дымка фиолетового оттенка), а зона алтаря плавно подмешивает поверх нее красный
 * цвет и сгущает дальность - переход анимированный за счёт уже существующего сглаживания
 * (ClientDeathZoneState.getDisplayIntensity()) плюс собственная синусоидальная пульсация
 * фонового тумана, не зависящая от зоны вообще.
 */
public class TempleZoneClientHandler {

    // --- Фоновый туман (постоянно во всей Sylvaria, не зависит от близости к алтарю) ---
    private static final float AMBIENT_FOG_FAR = 40.0F;
    private static final float AMBIENT_FOG_NEAR = 8.0F;
    private static final float AMBIENT_PULSE_AMPLITUDE = 0.15F; // +-15% от дальности, дыхание тумана
    private static final float AMBIENT_PULSE_SPEED = 0.0006F; // рад/мс - медленная, спокойная пульсация

    private static final float AMBIENT_FOG_RED = 0.10F;
    private static final float AMBIENT_FOG_GREEN = 0.04F;
    private static final float AMBIENT_FOG_BLUE = 0.14F;
    private static final float AMBIENT_COLOR_STRENGTH = 0.35F;

    // --- Зона алтаря (усиливает/красит фоновый туман, не заменяет его) ---
    private static final float OUTER_FOG_DISTANCE = 12.0F;
    private static final float INNER_FOG_DISTANCE = 2.5F;
    private static final float OUTER_FOG_START = 3.0F;
    private static final float INNER_FOG_START = 0.5F;

    private static final float FOG_RED = 0.35F;
    private static final float FOG_GREEN = 0.01F;
    private static final float FOG_BLUE = 0.04F;

    private static final float CURSE_FOG_RED = 0.08F;
    private static final float CURSE_FOG_GREEN = 0.0F;
    private static final float CURSE_FOG_BLUE = 0.0F;

    private static boolean isInSylvaria(Minecraft mc) {
        return mc.level != null
                && mc.level.dimension() == net.sylvariamod.dimension.ModDimensions.SYLVARIA_LEVEL;
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        if (!isInSylvaria(mc)) return;

        float intensity = ClientDeathZoneState.getDisplayIntensity();
        int curseLevel = ClientDeathZoneState.getCurseLevel();

        // Сначала фоновый туман - всегда, по всему измерению.
        event.setRed(lerp(event.getRed(), AMBIENT_FOG_RED, AMBIENT_COLOR_STRENGTH));
        event.setGreen(lerp(event.getGreen(), AMBIENT_FOG_GREEN, AMBIENT_COLOR_STRENGTH));
        event.setBlue(lerp(event.getBlue(), AMBIENT_FOG_BLUE, AMBIENT_COLOR_STRENGTH));

        if (intensity <= 0.001F && curseLevel <= 0) return;

        // Поверх фонового - подмешиваем кровавый оттенок зоны алтаря.
        float colorStrength = Math.min(0.45F + intensity * 0.45F, 0.90F);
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
        Minecraft mc = Minecraft.getInstance();
        if (!isInSylvaria(mc)) return;

        // Синусоидальная пульсация фонового тумана - "дышащий" эффект, не зависящий от зоны.
        float pulse = (float) Math.sin(System.currentTimeMillis() * AMBIENT_PULSE_SPEED);
        float ambientFar = AMBIENT_FOG_FAR * (1.0F + pulse * AMBIENT_PULSE_AMPLITUDE);
        float ambientNear = AMBIENT_FOG_NEAR * (1.0F + pulse * AMBIENT_PULSE_AMPLITUDE);

        float intensity = ClientDeathZoneState.getDisplayIntensity();
        if (intensity <= 0.001F) {
            event.setNearPlaneDistance(ambientNear);
            event.setFarPlaneDistance(ambientFar);
            return;
        }

        int curseLevel = ClientDeathZoneState.getCurseLevel();
        float curseSqueeze = 1.0F - curseLevel * 0.12F;

        // У алтаря дальность сгущается от фонового значения к плотному кровавому, а не от
        // ванильного "нет тумана" - поэтому фон и зона выглядят единым целым, а не двумя
        // отдельными эффектами.
        float farDistance = lerp(ambientFar, INNER_FOG_DISTANCE, intensity) * curseSqueeze;
        float nearDistance = lerp(ambientNear, INNER_FOG_START, intensity);

        nearDistance = Math.max(nearDistance, 0.3F);
        farDistance = Math.max(farDistance, nearDistance + 1.5F);

        event.setNearPlaneDistance(nearDistance);
        event.setFarPlaneDistance(farDistance);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
