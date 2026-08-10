package net.sylvariamod.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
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
 * миксинов в проекте, а RenderLevelStageEvent не даёт отменить конкретно отрисовку
 * ванильных небесных тел) - вместо этого рисует свой объект ПОВЕРХ обычного неба, крупный и
 * заметно красный, что при активной кровавой луне визуально доминирует над бледной ванильной
 * луной, не ломая остальной рендер неба (звёзды, закат/рассвет и т.д. остаются как есть).
 *
 * Условие показа приходит с сервера через ClientDeathZoneState.isBloodMoonActive() - это тот
 * самый факт синхронизации сервер->клиент, которого раньше не было в цепочке вообще.
 *
 * ПРИМЕЧАНИЕ ПО СОВМЕСТИМОСТИ: низкоуровневый API вершинных буферов (BufferBuilder/
 * Tesselator/BufferUploader) - самая нестабильная часть рендер-пайплайна между патч-версиями
 * 1.21.x, она несколько раз менялась у Mojang. Код ниже написан под классический
 * `Tesselator.getInstance().getBuilder()` + `BufferUploader.drawWithShader(buffer.end())`.
 * Если ваша точная сборка 1.21.1/Forge 52.1.14 при компиляции покажет, что у BufferBuilder
 * нет метода begin(Mode, VertexFormat) или у Tesselator нет getBuilder() - замените этот блок
 * на актуальный для вашей версии способ получить BufferBuilder (например,
 * `Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX)`
 * без отдельного getBuilder()) - остальная логика (матрица, UV, текстура) не изменится.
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

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();

        // Ставим луну так же, как ванильная - подвешена по оси неба и вращается через
        // getTimeOfDay, только со своим цветом/размером/текстурой.
        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(mc.level.getTimeOfDay(event.getPartialTick()) * 360.0F));

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, TEXTURE);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);

        Matrix4f matrix = poseStack.last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(matrix, -SIZE, DISTANCE, -SIZE).uv(0.0F, 0.0F).endVertex();
        buffer.vertex(matrix, SIZE, DISTANCE, -SIZE).uv(1.0F, 0.0F).endVertex();
        buffer.vertex(matrix, SIZE, DISTANCE, SIZE).uv(1.0F, 1.0F).endVertex();
        buffer.vertex(matrix, -SIZE, DISTANCE, SIZE).uv(0.0F, 1.0F).endVertex();
        BufferUploader.drawWithShader(buffer.end());

        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();

        poseStack.popPose();
    }
}
