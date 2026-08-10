package net.sylvariamod.temple;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.SylvariaMod;

/**
 * Клиентская визуальная часть зоны храма.
 *
 * Эффект:
 * - густой тёмный магический туман;
 * - туман начинается близко к игроку;
 * - дальние объекты быстро теряют видимость;
 * - нет красной панели/стекла перед экраном;
 * - плавное включение и выключение эффекта.
 */
public class TempleZoneClientHandler {

    /*
     * Максимальная дальность тумана,
     * когда игрок только входит в зону.
     */
    private static final float OUTER_FOG_DISTANCE = 30.0F;

    /*
     * Дальность тумана в центре зоны.
     *
     * Чем меньше значение, тем сильнее эффект.
     */
    private static final float INNER_FOG_DISTANCE = 12.0F;

    /*
     * Расстояние, с которого начинается
     * плотная дымка.
     */
    private static final float OUTER_FOG_START = 5.0F;

    /*
     * Расстояние начала плотного тумана
     * в центре зоны.
     */
    private static final float INNER_FOG_START = 2.5F;

    /*
     * Цвет магического тумана.
     *
     * Это не ярко-красный цвет.
     * Используется тёмный бордово-фиолетовый оттенок.
     */
    private static final float FOG_RED = 0.20F;
    private static final float FOG_GREEN = 0.018F;
    private static final float FOG_BLUE = 0.055F;

    /*
     * Текущая интенсивность эффекта.
     *
     * 0.0 = вне зоны.
     * 1.0 = центр зоны.
     */
    private static float intensity = 0.0F;

    private static int tickCounter = 0;

    /**
     * Обновляет интенсивность эффекта.
     */
    @SubscribeEvent
    public static void onClientTick(
            TickEvent.ClientTickEvent event
    ) {

        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        tickCounter++;

        /*
         * Не нужно искать алтарь каждый тик.
         */
        if (tickCounter % 5 != 0) {
            return;
        }

        Minecraft mc =
                Minecraft.getInstance();

        float target =
                0.0F;

        if (mc.player != null &&
                mc.level != null) {

            BlockPos altar =
                    TempleUtil.findNearestAltar(
                            mc.level,
                            mc.player.blockPosition()
                    );

            if (altar != null) {

                double distance =
                        TempleUtil.distanceTo(
                                altar,
                                mc.player.getX(),
                                mc.player.getY(),
                                mc.player.getZ()
                        );

                if (distance <=
                        TempleUtil.EFFECT_RADIUS) {

                    double progress =
                            1.0D
                                    - distance
                                    / TempleUtil.EFFECT_RADIUS;

                    /*
                     * Делаем кривую более плавной.
                     */
                    progress =
                            Math.max(
                                    0.0D,
                                    Math.min(
                                            1.0D,
                                            progress
                                    )
                            );

                    target =
                            (float) (
                                    progress
                                            * progress
                            );
                }
            }
        }

        /*
         * Очень плавное изменение.
         *
         * Это предотвращает мигание при переходе
         * через границу зоны.
         */
        intensity +=
                (target - intensity) * 0.18F;

        if (Math.abs(
                intensity - target
        ) < 0.002F) {

            intensity =
                    target;
        }
    }

    /**
     * Изменяет цвет тумана.
     */
    @SubscribeEvent
    public static void onFogColor(
            ViewportEvent.ComputeFogColor event
    ) {

        if (intensity <= 0.001F) {
            return;
        }

        Minecraft mc =
                Minecraft.getInstance();

        /*
         * Не применяем эффект под водой,
         * в лаве и других специальных средах.
         */
        if (mc.gameRenderer
                .getMainCamera()
                .getFluidInCamera()
                != FogType.NONE) {

            return;
        }

        /*
         * Ограничиваем силу окрашивания.
         *
         * Это важно:
         * мир не должен превращаться
         * в полностью красный экран.
         */
        float colorStrength =
                0.30F
                        + intensity * 0.35F;

        colorStrength =
                Math.min(
                        colorStrength,
                        0.65F
                );

        event.setRed(
                lerp(
                        event.getRed(),
                        FOG_RED,
                        colorStrength
                )
        );

        event.setGreen(
                lerp(
                        event.getGreen(),
                        FOG_GREEN,
                        colorStrength
                )
        );

        event.setBlue(
                lerp(
                        event.getBlue(),
                        FOG_BLUE,
                        colorStrength
                )
        );
    }

    /**
     * Управляет дальностью тумана.
     *
     * Именно здесь создаётся эффект:
     *
     * близкие объекты видны нормально,
     * дальние быстро исчезают в дымке.
     */
    @SubscribeEvent
    public static void onFogDensity(
            ViewportEvent.RenderFog event
    ) {

        if (intensity <= 0.001F) {
            return;
        }

        Minecraft mc =
                Minecraft.getInstance();

        /*
         * Не вмешиваемся в воду, лаву и другие жидкости.
         */
        if (mc.gameRenderer
                .getMainCamera()
                .getFluidInCamera()
                != FogType.NONE) {

            return;
        }

        /*
         * Плавно уменьшаем дальность.
         *
         * При слабом эффекте:
         * около 30 блоков.
         *
         * В центре:
         * около 12 блоков.
         */
        float farDistance =
                lerp(
                        OUTER_FOG_DISTANCE,
                        INNER_FOG_DISTANCE,
                        intensity
                );

        /*
         * Туман начинается очень близко.
         */
        float nearDistance =
                lerp(
                        OUTER_FOG_START,
                        INNER_FOG_START,
                        intensity
                );

        /*
         * Дополнительная защита от слишком
         * маленьких значений.
         */
        nearDistance =
                Math.max(
                        nearDistance,
                        1.5F
                );

        farDistance =
                Math.max(
                        farDistance,
                        nearDistance + 4.0F
                );

        event.setNearPlaneDistance(
                nearDistance
        );

        event.setFarPlaneDistance(
                farDistance
        );
    }

    /**
     * Линейная интерполяция.
     */
    private static float lerp(
            float a,
            float b,
            float t
    ) {
        return a + (b - a) * t;
    }
}
