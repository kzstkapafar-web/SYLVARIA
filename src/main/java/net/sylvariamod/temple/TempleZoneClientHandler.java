```java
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
 * Возможности:
 * - постепенное изменение цвета тумана возле алтаря;
 * - сгущение тумана возле алтаря;
 * - кровавое небо;
 * - кровавый месяц ночью.
 */
public class TempleZoneClientHandler {

    private static final ResourceLocation BLOOD_MOON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    SylvariaMod.MODID,
                    "textures/gui/blood_moon.png"
            );

    /**
     * Расстояние, на котором перед игроком создаётся
     * визуальная панель.
     */
    private static final float PANEL_DISTANCE = 8.0F;

    /**
     * Размер панели кровавого неба.
     */
    private static final float PANEL_HALF_SIZE = 18.0F;

    /**
     * Вертикальное положение кровавого месяца.
     */
    private static final float MOON_OFFSET_Y = 5.5F;

    /**
     * Начальный размер кровавого месяца.
     */
    private static final float MOON_BASE_HALF_SIZE = 1.4F;

    /**
     * Текущая сила эффекта.
     *
     * 0.0 = игрок вне зоны.
     * 1.0 = игрок непосредственно возле алтаря.
     */
    private static float intensity = 0.0F;

    private static int tickCounter = 0;

    /**
     * Обновление силы визуального эффекта.
     */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {

        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        tickCounter++;

        /*
         * Нет необходимости пересчитывать расстояние
         * каждый игровой тик.
         */
        if (tickCounter % 5 != 0) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();

        float target = 0.0F;

        if (mc.player != null && mc.level != null) {

            BlockPos altar = TempleUtil.findNearestAltar(
                    mc.level,
                    mc.player.blockPosition()
            );

            if (altar != null) {

                double distance = TempleUtil.distanceTo(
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
                     * Корень делает переход эффекта
                     * более плавным возле границы зоны.
                     */
                    target = (float) Math.sqrt(
                            Math.max(0.0D, linear)
                    );
                }
            }
        }

        /*
         * Плавное приближение текущего значения
         * к целевому.
         */
        intensity +=
                (target - intensity) * 0.35F;

        if (Math.abs(intensity - target) < 0.01F) {
            intensity = target;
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

        event.setRed(
                lerp(
                        event.getRed(),
                        0.55F,
                        intensity
                )
        );

        event.setGreen(
                lerp(
                        event.getGreen(),
                        0.01F,
                        intensity
                )
        );

        event.setBlue(
                lerp(
                        event.getBlue(),
                        0.04F,
                        intensity
                )
        );
    }

    /**
     * Сгущает туман возле алтаря.
     */
    @SubscribeEvent
    public static void onFogDensity(
            ViewportEvent.RenderFog event
    ) {

        if (intensity <= 0.001F) {
            return;
        }

        /*
         * При intensity = 0:
         * коэффициент = 1.0
         *
         * При intensity = 1:
         * коэффициент = 0.1
         */
        float shrink =
                1.0F - intensity * 0.9F;

        event.setFarPlaneDistance(
                event.getFarPlaneDistance() * shrink
        );

        event.setNearPlaneDistance(
                event.getNearPlaneDistance() * shrink
        );
    }

    /**
     * Рисует визуальную часть зоны храма.
     */
    @SubscribeEvent
    public static void onRenderLevelStage(
            RenderLevelStageEvent event
    ) {

        /*
         * Рендерим после основного уровня.
         */
        if (event.getStage()
                != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }

        if (intensity <= 0.001F) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null || mc.player == null) {
            return;
        }

        Camera camera = event.getCamera();

        /*
         * В используемой версии Forge
         * event.getPoseStack() может возвращать Matrix4f,
         * поэтому напрямую использовать его как PoseStack нельзя.
         *
         * Создаём собственный PoseStack.
         */
        PoseStack poseStack = new PoseStack();

        /*
         * Сохраняем текущее состояние OpenGL.
         */
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        RenderSystem.disableCull();

        /*
         * Объекты должны быть прозрачными.
         */
        RenderSystem.depthMask(false);

        /*
         * Панель должна отображаться поверх мира.
         */
        RenderSystem.disableDepthTest();

        poseStack.pushPose();

        /*
         * Направление взгляда камеры.
         */
        Vector3f look =
                camera.getLookVector();

        /*
         * Размещаем панель перед игроком.
         */
        poseStack.translate(
                look.x() * PANEL_DISTANCE,
                look.y() * PANEL_DISTANCE,
                look.z() * PANEL_DISTANCE
        );

        /*
         * Поворачиваем панель вместе с камерой.
         */
        poseStack.mulPose(
                camera.rotation()
        );

        Matrix4f matrix =
                poseStack.last().pose();

        /*
         * Прозрачность кровавого неба.
         */
        int panelAlpha =
                (int) (
                        Math.min(
                                1.0F,
                                intensity
                        ) * 130.0F
                );

        /*
         * Кровавое небо.
         */
        renderColorQuad(
                matrix,
                PANEL_HALF_SIZE,
                0.0F,
                138,
                8,
                14,
                panelAlpha
        );

        /*
         * Кровавый месяц появляется только ночью.
         */
        if (mc.level.isNight()) {

            float size =
                    MOON_BASE_HALF_SIZE
                            + intensity * 0.9F;

            int moonAlpha =
                    (int) (
                            Math.min(
                                    1.0F,
                                    intensity + 0.35F
                            ) * 255.0F
                    );

            renderMoonQuad(
                    matrix,
                    size,
                    moonAlpha
            );
        }

        poseStack.popPose();

        /*
         * Обязательно возвращаем состояние рендера.
         */
        RenderSystem.enableDepthTest();

        RenderSystem.depthMask(true);

        RenderSystem.enableCull();

        RenderSystem.disableBlend();
    }

    /**
     * Рисует одноцветную прозрачную панель.
     */
    private static void renderColorQuad(
            Matrix4f matrix,
            float half,
            float offsetY,
            int r,
            int g,
            int b,
            int a
    ) {

        RenderSystem.setShader(
                GameRenderer::getPositionColorShader
        );

        Tesselator tesselator =
                Tesselator.getInstance();

        BufferBuilder buffer =
                tesselator.begin(
                        VertexFormat.Mode.QUADS,
                        DefaultVertexFormat.POSITION_COLOR
                );

        /*
         * Нижний левый угол.
         */
        buffer.addVertex(
                matrix,
                -half,
                offsetY - half,
                0.0F
        ).setColor(
                r,
                g,
                b,
                a
        );

        /*
         * Нижний правый угол.
         */
        buffer.addVertex(
                matrix,
                half,
                offsetY - half,
                0.0F
        ).setColor(
                r,
                g,
                b,
                a
        );

        /*
         * Верхний правый угол.
         */
        buffer.addVertex(
                matrix,
                half,
                offsetY + half,
                0.0F
        ).setColor(
                r,
                g,
                b,
                a
        );

        /*
         * Верхний левый угол.
         */
        buffer.addVertex(
                matrix,
                -half,
                offsetY + half,
                0.0F
        ).setColor(
                r,
                g,
                b,
                a
        );

        BufferUploader.drawWithShader(
                buffer.buildOrThrow()
        );
    }

    /**
     * Рисует текстуру кровавого месяца.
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

        float y = MOON_OFFSET_Y;

        /*
         * Нижний левый угол.
         */
        buffer.addVertex(
                matrix,
                -half,
                y - half,
                -0.05F
        )
        .setUv(0.0F, 1.0F)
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
        .setUv(1.0F, 1.0F)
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
        .setUv(1.0F, 0.0F)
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
        .setUv(0.0F, 0.0F)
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
```

