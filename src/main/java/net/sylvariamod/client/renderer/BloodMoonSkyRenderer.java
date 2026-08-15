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
 * Рендер неба Sylvaria: покраснение неба у алтаря (с пульсацией), кровавая луна, попытка
 * скрыть ванильную луну.
 *
 * ДОБАВЛЕНО по запросу "плавная анимированная смена неба на кровавое": альфа покраснения неба
 * теперь пульсирует синусоидой поверх базового значения от intensity - "дышащий" эффект вместо
 * статичной прозрачности.
 *
 * ДОБАВЛЕНО по запросу "удали обычную луну из мира, чтобы было только то, что я добавляю":
 * ЧЕСТНО - в этой сборке Forge нет миксинов и нет способа отменить конкретно отрисовку
 * ванильной луны на уровне движка (RenderLevelStageEvent не даёт такой гранулярности). Вместо
 * этого рисуется непрозрачный тёмный диск ПОВЕРХ того места, где должна быть ванильная луна -
 * той же трансформацией (тот же угол поворота от time, то же расстояние), только чуть ближе к
 * камере и крупнее, чтобы гарантированно перекрыть её. Поскольку time в Sylvaria зафиксирован
 * (fixed_time всегда полночь), эта позиция статична и не "плывёт" относительно реальной луны.
 * Если перекрытие всё же не идеально точное - причина именно в отсутствии миксинов, не баг в
 * логике позиционирования.
 */
public class BloodMoonSkyRenderer {

    private static final ResourceLocation MOON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "textures/gui/blood_moon.png");

    private static final float MOON_SIZE = 24.0F;
    private static final float MOON_DISTANCE = 100.0F;

    // Диск, перекрывающий ванильную луну - чуть ближе к камере и крупнее самой луны.
    private static final float OCCLUDER_SIZE = 34.0F;
    private static final float OCCLUDER_DISTANCE = 95.0F;
    private static final float OCCLUDER_R = 0.02F;
    private static final float OCCLUDER_G = 0.01F;
    private static final float OCCLUDER_B = 0.04F;

    // Полупрозрачный "скайбокс" покраснения неба - большой куб без дна вокруг камеры.
    private static final float SKY_TINT_RADIUS = 300.0F;
    private static final float SKY_TINT_R = 0.35F;
    private static final float SKY_TINT_G = 0.02F;
    private static final float SKY_TINT_B = 0.02F;
    private static final float SKY_TINT_MAX_ALPHA = 0.45F;
    // Пульсация "дыхания" неба - амплитуда и скорость.
    private static final float SKY_PULSE_AMPLITUDE = 0.25F;
    private static final float SKY_PULSE_SPEED = 0.0015F;

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (mc.level.dimension() != net.sylvariamod.dimension.ModDimensions.SYLVARIA_LEVEL) return;

        renderMoonOccluder(event, mc);
        renderSkyTint(event, mc);
        renderBloodMoon(event, mc);
    }

    /** Перекрывает ванильную луну тёмным диском - см. пояснение в комментарии класса. */
    private static void renderMoonOccluder(RenderLevelStageEvent event, Minecraft mc) {
        Matrix4f matrix = new Matrix4f(event.getPoseStack());
        matrix.rotateY((float) Math.toRadians(-90.0F));
        matrix.rotateX((float) Math.toRadians(mc.level.getTimeOfDay(event.getPartialTick()) * 360.0F));

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();

        float s = OCCLUDER_SIZE;
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        buffer.addVertex(matrix, -s, OCCLUDER_DISTANCE, -s).setColor(OCCLUDER_R, OCCLUDER_G, OCCLUDER_B, 1.0F);
        buffer.addVertex(matrix, s, OCCLUDER_DISTANCE, -s).setColor(OCCLUDER_R, OCCLUDER_G, OCCLUDER_B, 1.0F);
        buffer.addVertex(matrix, s, OCCLUDER_DISTANCE, s).setColor(OCCLUDER_R, OCCLUDER_G, OCCLUDER_B, 1.0F);
        buffer.addVertex(matrix, -s, OCCLUDER_DISTANCE, s).setColor(OCCLUDER_R, OCCLUDER_G, OCCLUDER_B, 1.0F);
        BufferUploader.drawWithShader(buffer.buildOrThrow());

        RenderSystem.enableDepthTest();
    }

    /** Покраснение неба - зависит от той же intensity, что и туман/проклятие у алтаря, с пульсацией. */
    private static void renderSkyTint(RenderLevelStageEvent event, Minecraft mc) {
        float intensity = ClientDeathZoneState.getDisplayIntensity();
        if (intensity <= 0.001F) return;

        float pulse = 1.0F + SKY_PULSE_AMPLITUDE * (float) Math.sin(System.currentTimeMillis() * SKY_PULSE_SPEED);
        float alpha = Math.min(intensity * SKY_TINT_MAX_ALPHA * pulse, SKY_TINT_MAX_ALPHA * (1.0F + SKY_PULSE_AMPLITUDE));

        Matrix4f matrix = new Matrix4f(event.getPoseStack());

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float r = SKY_TINT_RADIUS;

        quad(buffer, matrix, -r, r, -r, r, r, -r, r, r, r, -r, r, r, SKY_TINT_R, SKY_TINT_G, SKY_TINT_B, alpha);
        quad(buffer, matrix, -r, -r, -r, r, -r, -r, r, r, -r, -r, r, -r, SKY_TINT_R, SKY_TINT_G, SKY_TINT_B, alpha);
        quad(buffer, matrix, r, -r, r, -r, -r, r, -r, r, r, r, r, r, SKY_TINT_R, SKY_TINT_G, SKY_TINT_B, alpha);
        quad(buffer, matrix, -r, -r, r, -r, -r, -r, -r, r, -r, -r, r, r, SKY_TINT_R, SKY_TINT_G, SKY_TINT_B, alpha);
        quad(buffer, matrix, r, -r, -r, r, -r, r, r, r, r, r, r, -r, SKY_TINT_R, SKY_TINT_G, SKY_TINT_B, alpha);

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
