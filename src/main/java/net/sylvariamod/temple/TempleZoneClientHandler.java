package net.sylvariamod.temple;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.client.state.ClientDeathZoneState;

/**
 * Клиентская визуальная часть кровавого тумана - ПЕРЕРАБОТАНО.
 *
 * Что изменилось и почему (см. полный аудит в задаче):
 *
 *  1) Больше не ищет алтарь сам (не знает про TempleUtil/ClientLevel#getBlockState вообще) -
 *     источник истины теперь ClientDeathZoneState, обновляемый пакетами от DeathZoneManager.
 *     Раньше дублирование логики поиска на клиенте и сервере было архитектурной проблемой
 *     ("клиент не должен решать сам") - теперь клиент только рисует.
 *
 *  2) Сглаживание убрано из ClientTickEvent (обновлялось 4 раза/сек, что при рендере
 *     60+ кадров/сек давало видимые "ступеньки" = мигание) и перенесено в сам fog-хук через
 *     ClientDeathZoneState.tickDisplayIntensity(), которое использует реальное время кадра
 *     (Minecraft#getDeltaFrameTime) - плавно на любом FPS, без скачков при повороте камеры.
 *
 *  3) Дистанции тумана уменьшены на порядок: было 30/12 (дальний план), стало 16/3.5 -
 *     теперь это буквально плотная дымка вокруг игрока, а не дальний дым на горизонте.
 *
 *  4) Сервер больше НЕ накладывает MobEffects.DARKNESS (см. CurseManager) - у Darkness своя
 *     независимая пульсация экрана, которая конфликтовала с этим туманом и была настоящей
 *     причиной "мигания", а не сам туман. Теперь единственный источник затемнения экрана -
 *     этот класс плюс CurseOverlayRenderer, оба читают одно и то же плавное число.
 */
public class TempleZoneClientHandler {

    // Максимальная дальность тумана - вне алтаря (intensity -> 0), но всё ещё в зоне.
    private static final float OUTER_FOG_DISTANCE = 16.0F;
    // Дальность тумана в упор к алтарю (intensity -> 1) - это и есть "плотный туман вокруг
    // игрока", запрошенный в задаче, а не декоративная дымка на горизонте.
    private static final float INNER_FOG_DISTANCE = 3.5F;

    private static final float OUTER_FOG_START = 4.0F;
    private static final float INNER_FOG_START = 0.6F;

    private static final float FOG_RED = 0.20F;
    private static final float FOG_GREEN = 0.018F;
    private static final float FOG_BLUE = 0.055F;

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float intensity = ClientDeathZoneState.getDisplayIntensity();
        if (intensity <= 0.001F) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer.getMainCamera().getFluidInCamera() != FogType.NONE) return;

        float colorStrength = Math.min(0.30F + intensity * 0.35F, 0.65F);

        event.setRed(lerp(event.getRed(), FOG_RED, colorStrength));
        event.setGreen(lerp(event.getGreen(), FOG_GREEN, colorStrength));
        event.setBlue(lerp(event.getBlue(), FOG_BLUE, colorStrength));
    }

    @SubscribeEvent
    public static void onFogDensity(ViewportEvent.RenderFog event) {
        // Оба хука (цвет и плотность) читают одно и то же уже посчитанное на этот кадр
        // значение - см. ClientFrameTicker про то, почему продвижение сглаживания вынесено
        // в отдельное место, а не дублируется в каждом хуке.
        float intensity = ClientDeathZoneState.getDisplayIntensity();
        if (intensity <= 0.001F) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer.getMainCamera().getFluidInCamera() != FogType.NONE) return;

        float farDistance = lerp(OUTER_FOG_DISTANCE, INNER_FOG_DISTANCE, intensity);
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
