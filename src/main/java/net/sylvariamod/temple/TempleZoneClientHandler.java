package net.sylvariamod.temple;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.SylvariaMod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Клиентская визуальная часть зоны храма.
 *
 * Эффекты:
 * - естественный тёмно-красный туман;
 * - постепенное усиление тумана возле алтаря;
 * - отсутствие красной плоскости перед камерой;
 * - кровавая луна ночью.
 */
public class TempleZoneClientHandler {

    private static final ResourceLocation BLOOD_MOON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    SylvariaMod.MODID,
                    "textures/gui/blood_moon.png"
            );

    /*
     * Минимальная дистанция тумана.
     *
     * Чем меньше значение, тем ближе начинается туман.
     */
    private static final float MIN_FOG_NEAR = 4.0F;

    /*
     * Максимальная дальность тумана вне центра зоны.
     */
    private static final float NORMAL_FOG_FAR = 96.0F;

    /*
     * Минимальная дальность тумана возле алтаря.
     *
     * Не ставим слишком маленькое значение,
     * чтобы игрок не оказался внутри сплошного цвета.
     */
    private static final float MIN_FOG_FAR = 22.0F;

    /*
     * Вертикальное положение кровавой луны.
     */
    private static final float MOON_OFFSET_Y = 5.5F;

    /*
     * Базовый размер кровавой луны.
     */
    private static final float MOON_BASE_HALF_SIZE = 1.4F;

    /*
     * Расстояние от камеры до кровавой луны.
     */
    private static final float MOON_DISTANCE = 70.0F;

    /*
     * Текущая сила эффекта.
     *
     * 0.0 = игрок вне зоны.
     * 1.0 = игрок возле алтаря.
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
         * Проверяем расстояние до алтаря
         * несколько раз в секунду.
         */
        if (tickCounter % 5 != 0) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();

        float target = 0.0F;

        if (mc.player != null && mc.level != null) {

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

                if (distance <= TempleUtil.EFFECT_RADIUS) {

                    double linear =
                            1.0D
                                    - distance
                                    / TempleUtil.EFFECT_RADIUS;

                    /*
                     * Плавное усиление эффекта.
                     */
                    target =
                            (float) Math.sqrt(
                                    Math.max(
                                            0.0D,
                                            linear
                                    )
                            );
                }
            }
        }

        /*
         * Плавно изменяем интенсивность.
         */
        intensity +=
                (target - intensity) * 0.25F;

        if (Math.abs(intensity - target) < 0.005F) {
            intensity = target;
        }
    }

    /**
     * Изменение цвета стандартного тумана Minecraft.
     *
     * Здесь НЕТ огромной красной панели.
     */
    @SubscribeEvent
    public static void onFogColor(
            ViewportEvent.ComputeFogColor event
    ) {

        if (intensity <= 0.001F) {
            return;
        }

        /*
         * Цвет тумана.
         *
         * Используется тёмный бордово-фиолетовый оттенок,
         * а не ярко-красный.
         */
        float targetRed = 0.24F;
        float targetGreen = 0.025F;
        float targetBlue = 0.07F;

        /*
         * Небольшое влияние интенсивности.
         *
         * Мы НЕ заменяем полностью цвет мира.
         */
        float colorStrength =
                intensity * 0.55F;

        event.setRed(
                lerp(
                        event.getRed(),
                        targetRed,
                        colorStrength
                )
        );

        event.setGreen(
                lerp(
                        event.getGreen(),
                        targetGreen,
                        colorStrength
                )
        );

        event.setBlue(
                lerp(
                        event.getBlue(),
                        targetBlue,
                        colorStrength
                )
        );
    }

    /**
     * Настраивает плотность тумана.
     *
     * Главное отличие от старого варианта:
     * туман становится плотнее постепенно,
     * но экран не превращается в красную стену.
     */
    @SubscribeEvent
    public static void onFogDensity(
            ViewportEvent.RenderFog event
    ) {

        if (intensity <= 0.001F) {
            return;
        }

        /*
         * Плавно уменьшаем дальность видимости.
         *
         * intensity = 0
         * -> примерно 96 блоков
         *
         * intensity = 1
         * -> примерно 22 блока
         */
        float farDistance =
                lerp(
                        NORMAL_FOG_FAR,
                        MIN_FOG_FAR,
                        intensity
                );

        /*
         * Возле игрока оставляем нормальную видимость.
         */
        float nearDistance =
                lerp(
                        8.0F,
                        MIN_FOG_NEAR,
                        intensity
                );

        event.setNearPlaneDistance(
                nearDistance
        );

        event.setFarPlaneDistance(
                farDistance
        );
    }

    /**
     * Рисует только кровавую луну.
     *
     * Красная панель полностью удалена.
     */
    @SubscribeEvent
    public static void onRenderLevelStage(
            RenderLevelStageEvent event
    ) {

        if (event.getStage()
                != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }

        if (intensity <= 0.001F) {
            return;
        }

        Minecraft mc =
                Minecraft.getInstance();

        if (mc.level == null ||
                mc.player == null) {
            return;
        }

        /*
         * Луна появляется только ночью.
         */
        if (!mc.level.isNight()) {
            return;
        }

        Camera camera =
                event.getCamera();

        PoseStack poseStack =
                new PoseStack();

        /*
         * Настройки прозрачного рендера
         * только для луны.
         */
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        RenderSystem.disableCull();

        RenderSystem.depthMask(false);

        /*
         * Луна не должна перекрываться
         * блоками перед камерой.
         */
        RenderSystem.disableDepthTest();

        poseStack.pushPose();

        Vector3f look =
                camera.getLookVector();

        /*
         * Размещаем луну далеко перед игроком.
         */
        poseStack.translate(
                look.x() * MOON_DISTANCE,
                look.y() * MOON_DISTANCE,
                look.z() * MOON_DISTANCE
        );

        /*
         * Поворачиваем плоскость к камере.
         */
        poseStack.mulPose(
                camera.rotation()
        );

        Matrix4f matrix =
                poseStack.last().pose();

        /*
         * Чем сильнее зона,
         * тем немного крупнее луна.
         */
        float size =
                MOON_BASE_HALF_SIZE
                        + intensity * 0.9F;

        /*
         * Луна появляется постепенно.
         */
        int alpha =
                (int) (
                        Math.min(
                                1.0F,
                                intensity + 0.20F
                        ) * 255.0F
                );

        renderMoonQuad(
                matrix,
                size,
                alpha
        );

        poseStack.popPose();

        /*
         * Возвращаем состояние рендера.
         */
        RenderSystem.enableDepthTest();

        RenderSystem.depthMask(true);

        RenderSystem.enableCull();

        RenderSystem.disableBlend();
    }

    /**
     * Рисует кровавую луну.
     */
    private static void renderMoonQuad(
            Matrix4f matrix,
            float half,
            int alpha
    ) {

        RenderSystem.setShader(
                GameRenderer::getPositionTexColorShader
        );

        RenderSystem.setShaderTexture(
                0,
                BLOOD_MOON_TEXTURE
        );

        Tesselator tesselator =
                Tesselator.getInstance();

        BufferBuilder buffer =
                tesselator.begin(
                        VertexFormat.Mode.QUADS,
                        DefaultVertexFormat.POSITION_TEX_COLOR
                );

        float y =
                MOON_OFFSET_Y;

        /*
         * Нижний левый угол.
         */
        buffer.addVertex(
                matrix,
                -half,
                y - half,
                -0.05F
        )
        .setUv(
                0.0F,
                1.0F
        )
        .setColor(
                255,
                255,
                255,
                alpha
        );

        /*
         * Нижний правый угол.
         */
        buffer.addVertex(
                matrix,
                half,
                y - half,
                -0.05F
        )
        .setUv(
                1.0F,
                1.0F
        )
        .setColor(
                255,
                255,
                255,
                alpha
        );

        /*
         * Верхний правый угол.
         */
        buffer.addVertex(
                matrix,
                half,
                y + half,
                -0.05F
        )
        .setUv(
                1.0F,
                0.0F
        )
        .setColor(
                255,
                255,
                255,
                alpha
        );

        /*
         * Верхний левый угол.
         */
        buffer.addVertex(
                matrix,
                -half,
                y + half,
                -0.05F
        )
        .setUv(
                0.0F,
                0.0F
        )
        .setColor(
                255,
                255,
                255,
                alpha
        );

        BufferUploader.drawWithShader(
                buffer.buildOrThrow()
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
