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
 * Визуальная часть зоны храма:
 * - туман и атмосфера красятся в кровавый цвет и сгущаются
 *   по мере приближения к алтарю;
 * - "кровавое небо" и "кровавый месяц" рисуются через RenderLevelStageEvent.
 */
public class TempleZoneClientHandler {

    private static final ResourceLocation BLOOD_MOON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    SylvariaMod.MODID,
                    "textures/gui/blood_moon.png"
            );

    private static final float PANEL_DISTANCE = 8.0F;
    private static final float PANEL_HALF_SIZE = 18.0F;
    private static final float MOON_OFFSET_Y = 5.5F;
    private static final float MOON_BASE_HALF_SIZE = 1.4F;

    // 0 = вне зоны, 1 = вплотную к алтарю.
    private static float intensity = 0F;
    private static int tickCounter = 0;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        tickCounter++;

        if (tickCounter % 5 != 0) return;

        Minecraft mc = Minecraft.getInstance();
        float target = 0F;

        if (mc.player != null && mc.level != null) {
            BlockPos altar = TempleUtil.findNearestAltar(
                    mc.level,
                    mc.player.blockPosition()
            );

            if (altar != null) {
                double dist = TempleUtil.distanceTo(
                        altar,
                        mc.player.getX(),
                        mc.player.getY(),
                        mc.player.getZ()
                );

                if (dist <= TempleUtil.EFFECT_RADIUS) {
                    double linear =
                            1.0D - dist / TempleUtil.EFFECT_RADIUS;

                    target = (float) Math.sqrt(linear);
                }
            }
        }

        intensity += (target - intensity) * 0.35F;

        if (Math.abs(intensity - target) < 0.01F) {
            intensity = target;
        }
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (intensity <= 0.001F) return;

        event.setRed(
                lerp(event.getRed(), 0.55F, intensity)
        );

        event.setGreen(
                lerp(event.getGreen(), 0.01F, intensity)
        );

        event.setBlue(
                lerp(event.getBlue(), 0.04F, intensity)
        );
    }

    @SubscribeEvent
    public static void onFogDensity(ViewportEvent.RenderFog event) {
        if (intensity <= 0.001F) return;

        float shrink = 1.0F - intensity * 0.9F;

        event.setFarPlaneDistance(
                event.getFarPlaneDistance() * shrink
        );

        event.setNearPlaneDistance(
                event.getNearPlaneDistance() * shrink
        );
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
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
         * ИСПРАВЛЕНИЕ:
         *
         * Было:
         * PoseStack poseStack = event.getPoseStack();
         *
         * В текущей версии API getPoseStack() возвращает Matrix4f,
         * из-за чего происходила ошибка:
         *
         * Matrix4f cannot be converted to PoseStack
         *
         * Поэтому используем собственный PoseStack.
         */
        PoseStack poseStack = new PoseStack();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();

        poseStack.pushPose();

        Vector3f look = camera.getLookVector();

        poseStack.translate(
                look.x() * PANEL_DISTANCE,
                look.y() * PANEL_DISTANCE,
                look.z() * PANEL_DISTANCE
        );

        poseStack.mulPose(camera.rotation());

        Matrix4f matrix = poseStack.last().pose();

        // Кровавое небо
        int panelAlpha = (int) (intensity * 130);

        renderColorQuad(
                matrix,
                PANEL_HALF_SIZE,
                0,
                138,
                8,
                14,
                panelAlpha
        );

        // Кровавый месяц — только ночью
        if (mc.level.isNight()) {
            float size =
                    MOON_BASE_HALF_SIZE + intensity * 0.9F;

            int moonAlpha =
                    (int) (
                            Math.min(
                                    1.0F,
                                    intensity + 0.35F
                            ) * 255
                    );

            renderMoonQuad(
                    matrix,
                    size,
                    moonAlpha
            );
        }

        poseStack.popPose();

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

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

        buffer.addVertex(
                matrix,
                -half,
                offsetY - half,
                0
        ).setColor(r, g, b, a);

        buffer.addVertex(
                matrix,
                half,
                offsetY - half,
                0
        ).setColor(r, g, b, a);

        buffer.addVertex(
                matrix,
                half,
                offsetY + half,
                0
        ).setColor(r, g, b, a);

        buffer.addVertex(
                matrix,
                -half,
                offsetY + half,
                0
        ).setColor(r, g, b, a);

        BufferUploader.drawWithShader(
                buffer.buildOrThrow()
        );
    }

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

        buffer.addVertex(
                matrix,
                -half,
                y - half,
                -0.05F
        ).setUv(0F, 1F)
         .setColor(255, 255, 255, alpha);

        buffer.addVertex(
                matrix,
                half,
                y - half,
                -0.05F
        ).setUv(1F, 1F)
         .setColor(255, 255, 255, alpha);

        buffer.addVertex(
                matrix,
                half,
                y + half,
                -0.05F
        ).setUv(1F, 0F)
         .setColor(255, 255, 255, alpha);

        buffer.addVertex(
                matrix,
                -half,
                y + half,
                -0.05F
        ).setUv(0F, 0F)
         .setColor(255, 255, 255, alpha);

        BufferUploader.drawWithShader(
                buffer.buildOrThrow()
        );
    }

    private static float lerp(
            float a,
            float b,
            float t
    ) {
        return a + (b - a) * t;
    }
}
```
