package net.sylvariamod.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.client.state.ClientDeathZoneState;
import org.joml.Matrix4f;

/**
 * Рендер кровавой луны + покраснение неба в зоне алтаря.
 *
 * ИСПРАВЛЕНО по прошлым логам сборки (см. историю): event.getPoseStack() в этой сборке
 * возвращает Matrix4f, не PoseStack; у Tesselator нет getBuilder(); у VertexConsumer в этой
 * версии addVertex()/setUv() вместо vertex()/uv()/endVertex().
 *
 * ДОБАВЛЕНО по запросу "сделай небо кровавым когда я на алтаре": красный оттенок неба,
 * привязанный к той же intensity зоны, что и туман/проклятие (не к редкому условию кровавой
 * луны - тут именно "рядом с алтарём", а не "чьё-то проклятие достигло максимума"). Рисуется
 * как полупрозрачный красный "скайбокс" (5 больших граней куба без дна) вокруг камеры -
 * при полной интенсивности заметно краснит небо, при нулевой не рисуется вообще.
 */
public class BloodMoonSkyRenderer {

    private static final ResourceLocation MOON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "textures/gui/blood_moon.png");

    private static final float MOON_SIZE = 24.0F;
    private static final float MOON_DISTANCE = 100.0F;

    // Полупрозрачный "скайбокс" покраснения неба - большой куб без дна вокруг камеры.
    private static final float SKY_TINT_RADIUS = 300.0F;
    private static final float SKY_TINT_R = 0.35F;
    private static final float SKY_TINT_G = 0.02F;
    private static final float SKY_TINT_B = 0.02F;
    private static final float SKY_TINT_MAX_ALPHA = 0.45F;

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (mc.level.dimension() != net.sylvariamod.dimension.ModDimensions.SYLVARIA_LEVEL) return;

        renderSkyTint(event, mc);
        renderBloodMoon(event, mc);
    }

    /** Покраснение неба - зависит от той же intensity, что и туман/проклятие у алтаря. */
    private static void renderSkyTint(RenderLevelStageEvent event, Minecraft mc) {
        float intensity = ClientDeathZoneState.getDisplayIntensity();
        if (intensity <= 0.001F) return;

        float alpha = Math.min(intensity * SKY_TINT_MAX_ALPHA, SKY_TINT_MAX_ALPHA);
        Matrix4f matrix = new Matrix4f(event.getPoseStack());

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float r = SKY_TINT_RADIUS;

        // Верх
        quad(buffer, matrix,
                -r, r, -r, r, r, -r, r, r, r, -r, r, r,
                SKY_TINT_R, SKY_TINT_G, SKY_TINT_B, alpha);
        // Север (-Z)
        quad(buffer, matrix,
                -r, -r, -r, r, -r, -r, r, r, -r, -r, r, -r,
                SKY_TINT_R, SKY_TINT_G, SKY_TINT_B, alpha);
        // Юг (+Z)
        quad(buffer, matrix,
                r, -r, r, -r, -r, r, -r, r, r, r, r, r,
                SKY_TINT_R, SKY_TINT_G, SKY_TINT_B, alpha);
        // Запад (-X)
        quad(buffer, matrix,
                -r, -r, r, -r, -r, -r, -r, r, -r, -r, r, r,
                SKY_TINT_R, SKY_TINT_G, SKY_TINT_B, alpha);
        // Восток (+X)
        quad(buffer, matrix,
                r, -r, -r, r, -r, r, r, r, r, r, r, -r,
                SKY_TINT_R, SKY_TINT_G, SKY_TINT_B, alpha);

        BufferUploader.drawWithShader(buffer.buildOrThrow());

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void quad(BufferBuilder buffer, Matrix4f matrix,
                              float x1, float y1, float z1, float x2, float y2, float z2,
                              float x3, float y3, float z3, float x4, float y4, float z4,
                              float r, float g, float b, float a) {
        buffer.addVertex(matrix, x1, y1, z1).setColor(r, g, b, a);
        buffer.addVertex(matrix, x2, y2, z2).setColor(r, g, b, a);
        buffer.addVertex(matrix, x3, y3, z3).setColor(r, g, b, a);
        buffer.addVertex(matrix, x4, y4, z4).setColor(r, g, b, a);
    }

    /** Кровавая луна - привязана к редкому условию (кто-то в измерении достиг максимума проклятия). */
    private static void renderBloodMoon(RenderLevelStageEvent event, Minecraft mc) {
        if (!ClientDeathZoneState.isBloodMoonActive()) return;

        Matrix4f matrix = new Matrix4f(event.getPoseStack());
        matrix.rotateY((float) Math.toRadians(-90.0F));
        matrix.rotateX((float) Math.toRadians(mc.level.getTimeOfDay(event.getPartialTick()) * 360.0F));

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, MOON_TEXTURE);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(matrix, -MOON_SIZE, MOON_DISTANCE, -MOON_SIZE).setUv(0.0F, 0.0F);
        buffer.addVertex(matrix, MOON_SIZE, MOON_DISTANCE, -MOON_SIZE).setUv(1.0F, 0.0F);
        buffer.addVertex(matrix, MOON_SIZE, MOON_DISTANCE, MOON_SIZE).setUv(1.0F, 1.0F);
        buffer.addVertex(matrix, -MOON_SIZE, MOON_DISTANCE, MOON_SIZE).setUv(0.0F, 1.0F);
        BufferUploader.drawWithShader(buffer.buildOrThrow());

        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }
}
