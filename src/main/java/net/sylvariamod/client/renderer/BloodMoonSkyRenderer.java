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
 * Собственный рендер кровавой луны - раньше не существовал вообще (см. аудит: была только
 * неиспользуемая текстура assets/gui/blood_moon.png). Не трогает ванильную луну/фазы (нет
 * миксинов в проекте) - вместо этого рисует свой объект ПОВЕРХ обычного неба, крупный и
 * заметно красный, визуально доминирующий над бледной ванильной луной, не ломая остальной
 * рендер неба (звёзды, закат/рассвет остаются как есть).
 *
 * Условие показа приходит с сервера через ClientDeathZoneState.isBloodMoonActive().
 *
 * ИСПРАВЛЕНО по логу сборки (это была самая нестабильная часть, как и предупреждалось):
 *
 *  1) event.getPoseStack() в этой сборке возвращает НЕ PoseStack, а org.joml.Matrix4f -
 *     компилятор явно указал на это ("incompatible types: Matrix4f cannot be converted to
 *     PoseStack"). Значит вращение теперь строится прямыми операциями над Matrix4f (методы
 *     JOML: rotateY/rotateX), а не через PoseStack.pushPose()/mulPose(Axis...).
 *
 *  2) У Tesselator нет getBuilder() (метод удалён) - буфер получается напрямую через
 *     Tesselator.getInstance().begin(mode, format), который сразу возвращает BufferBuilder.
 *
 *  3) У VertexConsumer в этой версии нет vertex(matrix,x,y,z)/.uv(u,v)/.endVertex() - актуальные
 *     имена в 1.21.x - addVertex(matrix,x,y,z) и setUv(u,v); отдельного endVertex() не
 *     требуется, буфер сам завершает вершину при следующем addVertex()/end().
 */
public class BloodMoonSkyRenderer {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "textures/gui/blood_moon.png");

    private static final float SIZE = 24.0F;
    private static final float DISTANCE = 100.0F;

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        if (!ClientDeathZoneState.isBloodMoonActive()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        // ИСПРАВЛЕНО (баг: луна рисовалась в оверворлде): не хватало проверки текущего
        // измерения игрока - луна Sylvaria должна показываться ТОЛЬКО пока игрок физически
        // находится в измерении Sylvaria, а не всегда, когда флаг активности где-то true.
        if (mc.level.dimension() != net.sylvariamod.dimension.ModDimensions.SYLVARIA_LEVEL) return;

        // Копия матрицы - не трогаем общий стек рендера уровня, только своя локальная матрица
        // для этого одного объекта.
        Matrix4f matrix = new Matrix4f(event.getPoseStack());
        matrix.rotateY((float) Math.toRadians(-90.0F));
        matrix.rotateX((float) Math.toRadians(mc.level.getTimeOfDay(event.getPartialTick()) * 360.0F));

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, TEXTURE);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(matrix, -SIZE, DISTANCE, -SIZE).setUv(0.0F, 0.0F);
        buffer.addVertex(matrix, SIZE, DISTANCE, -SIZE).setUv(1.0F, 0.0F);
        buffer.addVertex(matrix, SIZE, DISTANCE, SIZE).setUv(1.0F, 1.0F);
        buffer.addVertex(matrix, -SIZE, DISTANCE, SIZE).setUv(0.0F, 1.0F);
        BufferUploader.drawWithShader(buffer.buildOrThrow());

        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }
}
