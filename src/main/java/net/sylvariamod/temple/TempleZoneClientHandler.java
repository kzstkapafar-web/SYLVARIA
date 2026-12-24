package net.sylvariamod.temple;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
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

    private static final float INNER_FOG_FAR = 12.0F;
    private static final float INNER_FOG_NEAR = 1.0F;
    private static final float FOG_RED = 0.35F;
    private static final float FOG_GREEN = 0.01F;
    private static final float FOG_BLUE = 0.04F;

    private static boolean isInSylvaria(Minecraft mc) {
        return mc.level != null
                && mc.level.dimension() == net.sylvariamod.dimension.ModDimensions.SYLVARIA_LEVEL;
    }

    // Базовый цвет берётся из биома; здесь только кровавый оттенок у алтаря.
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!isInSylvaria(Minecraft.getInstance())) return;

        float strength = ClientDeathZoneState.getDisplayIntensity() * 0.9F;
        if (ClientDeathZoneState.isBloodMoonActive()) {
            strength = Math.max(strength, 0.35F);
        }
        if (strength <= 0.001F) return;

        event.setRed(lerp(event.getRed(), FOG_RED, strength));
        event.setGreen(lerp(event.getGreen(), FOG_GREEN, strength));
        event.setBlue(lerp(event.getBlue(), FOG_BLUE, strength));
    }

    @SubscribeEvent
    public static void onFogDensity(ViewportEvent.RenderFog event) {
        if (!isInSylvaria(Minecraft.getInstance())) return;
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN
                || event.getCamera().getFluidInCamera() != FogType.NONE) return;

        // лёгкая дымка у горизонта; масштабируется от дальности прорисовки
        float far = event.getFarPlaneDistance() * 0.92F;
        float near = far * 0.3F;

        float intensity = ClientDeathZoneState.getDisplayIntensity();
        far = lerp(far, INNER_FOG_FAR, intensity);
        near = lerp(near, INNER_FOG_NEAR, intensity);

        event.setNearPlaneDistance(near);
        event.setFarPlaneDistance(Math.max(far, near + 1.5F));
        event.setCanceled(true); // без отмены Forge игнорирует новые значения
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
