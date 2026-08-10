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
 * - туман и атмосфера красятся в кровавый цвет и сгущаются (ViewportEvent.ComputeFogColor/
 *   RenderFog) по мере приближения к алтарю;
 * - "кровавое небо" (полупрозрачная красная пелена перед камерой) и "кровавый месяц" (иконка,
 *   только ночью) - через RenderLevelStageEvent.
 *
 * ВАЖНО про способ рисования оверлея (10.08.2026, переделано): раньше это пытались сделать
 * через GUI-оверлеи Forge (ForgeGui/IGuiOverlay/RegisterGuiOverlaysEvent) - весь этот API
 * полностью удалён из Forge начиная с 1.20.5 (подтверждено официально:
 * github.com/MinecraftForge/MinecraftForge issue #10546, "[1.21.1] RenderGuiEvent no longer
 * exists", закрыт как won't-fix без миксина). Рабочая, мixin-free замена на 52.x -
 * RenderLevelStageEvent: рисуем два прямоугольника как обычную 3D-геометрию, но кладём их
 * прямо перед камерой (translate на camera.getLookVector() * DISTANCE) и разворачиваем
 * плоскостью к камере через camera.rotation(), с отключённым depth-test'ом
 * (RenderSystem.disableDepthTest()) - визуально это ведёт себя как настоящий HUD-оверлей
 * (всегда поверх мира, двигается вместе с камерой), хотя технически это часть 3D-сцены,
 * а не GUI. Stage.AFTER_LEVEL - самая поздняя стадия (после всего остального в уровне), так
 * что панель гарантированно рисуется поверх ландшафта/сущностей.
 *
 * Зона определяется тем же поиском ближайшего алтаря, что и на сервере (TempleUtil), но здесь
 * это отдельный, чисто визуальный расчёт на клиенте - геймплейные эффекты (урон/баффы,
 * убийство животных) считает только сервер, см. TempleZoneServerHandler.
 */
public class TempleZoneClientHandler {

    private static final ResourceLocation BLOOD_MOON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "textures/gui/blood_moon.png");

    // Насколько далеко перед камерой размещаем панель - конкретное число роли не играет
    // (depth-test выключен, реального перекрытия объектами мира не будет), важно только чтобы
    // HALF_SIZE на этом расстоянии перекрывал экран при широком FOV/соотношении сторон.
    private static final float PANEL_DISTANCE = 8.0F;
    private static final float PANEL_HALF_SIZE = 18.0F; // с запасом под широкий FOV (вплоть до ~130°)
    private static final float MOON_OFFSET_Y = 5.5F; // смещение вверх - месяц ближе к "небу", а не в упор перед лицом
    private static final float MOON_BASE_HALF_SIZE = 1.4F;

    // 0 = вне зоны, 1 = вплотную к алтарю. Плавно тянется к целевому значению, чтобы не было
    // резкого "щелчка" при пересечении границы зоны.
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
            BlockPos altar = TempleUtil.findNearestAltar(mc.level, mc.player.blockPosition());
            if (altar != null) {
                double dist = TempleUtil.distanceTo(altar, mc.player.getX(), mc.player.getY(), mc.player.getZ());
                if (dist <= TempleUtil.EFFECT_RADIUS) {
                    // Раньше здесь была прямая линейная зависимость (1 - dist/radius), из-за чего
                    // на границе зоны эффект был еле заметен (~0-15% силы) и казалось, что "работает,
                    // только если встать вплотную к алтарю". Квадратный корень поднимает интенсивность
                    // на средних и дальних дистанциях зоны, оставляя 1.0 точно у алтаря и 0.0 на краю.
                    double linear = 1.0D - dist / TempleUtil.EFFECT_RADIUS;
                    target = (float) Math.sqrt(linear);
                }
            }
        }

        // Было 0.15 (умножается на кадр раз в 5 тиков => реально доходит до полной силы за
        // секунду-полторы) - на границе зоны игрок мог пройти дальше, чем обновится intensity,
        // и эффект казался "не работающим". 0.35 доводит до цели куда быстрее.
        intensity += (target - intensity) * 0.35F;
        if (Math.abs(intensity - target) < 0.01F) {
            intensity = target;
        }
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (intensity <= 0.001F) return;
        // Цвет усилен (было 0.36/0.02/0.05 - тёмный, малозаметный на общем фоне) - теперь
        // ближе к насыщенному кровавому красному.
        event.setRed(lerp(event.getRed(), 0.55F, intensity));
        event.setGreen(lerp(event.getGreen(), 0.01F, intensity));
        event.setBlue(lerp(event.getBlue(), 0.04F, intensity));
    }

    @SubscribeEvent
    public static void onFogDensity(ViewportEvent.RenderFog event) {
        if (intensity <= 0.001F) return;
        // Сгущаем туман (ближе старт/конец) пропорционально близости к алтарю - тот самый
        // "кровавый туман", который заволакивает окрестности храма. Было *0.7 максимум (то есть
        // даже вплотную к алтарю дальность тумана сокращалась всего на 70% - многим на глаз это
        // было почти незаметно) - теперь до 90%.
        float shrink = 1.0F - intensity * 0.9F;
        event.setFarPlaneDistance(event.getFarPlaneDistance() * shrink);
        event.setNearPlaneDistance(event.getNearPlaneDistance() * shrink);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        if (intensity <= 0.001F) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        Camera camera = event.getCamera();
        PoseStack poseStack = event.getPoseStack();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();

        poseStack.pushPose();
        Vector3f look = camera.getLookVector();
        poseStack.translate(look.x() * PANEL_DISTANCE, look.y() * PANEL_DISTANCE, look.z() * PANEL_DISTANCE);
        poseStack.mulPose(camera.rotation());
        Matrix4f matrix = poseStack.last().pose();

        // "Кровавое небо" - полупрозрачная красная пелена, всегда развёрнутая к игроку,
        // усиливается ближе к алтарю.
        int panelAlpha = (int) (intensity * 130);
        renderColorQuad(matrix, PANEL_HALF_SIZE, 0, 138, 8, 14, panelAlpha);

        // Кровавый месяц - только ночью, отдельная иконка чуть выше центра обзора.
        if (mc.level.isNight()) {
            float size = MOON_BASE_HALF_SIZE + intensity * 0.9F;
            int moonAlpha = (int) (Math.min(1.0F, intensity + 0.35F) * 255);
            renderMoonQuad(matrix, size, moonAlpha);
        }

        poseStack.popPose();

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void renderColorQuad(Matrix4f matrix, float half, float offsetY,
                                         int r, int g, int b, int a) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        buffer.addVertex(matrix, -half, offsetY - half, 0).setColor(r, g, b, a);
        buffer.addVertex(matrix, half, offsetY - half, 0).setColor(r, g, b, a);
        buffer.addVertex(matrix, half, offsetY + half, 0).setColor(r, g, b, a);
        buffer.addVertex(matrix, -half, offsetY + half, 0).setColor(r, g, b, a);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private static void renderMoonQuad(Matrix4f matrix, float half, int alpha) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, BLOOD_MOON_TEXTURE);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float y = MOON_OFFSET_Y;
        buffer.addVertex(matrix, -half, y - half, -0.05F).setUv(0F, 1F).setColor(255, 255, 255, alpha);
        buffer.addVertex(matrix, half, y - half, -0.05F).setUv(1F, 1F).setColor(255, 255, 255, alpha);
        buffer.addVertex(matrix, half, y + half, -0.05F).setUv(1F, 0F).setColor(255, 255, 255, alpha);
        buffer.addVertex(matrix, -half, y + half, -0.05F).setUv(0F, 0F).setColor(255, 255, 255, alpha);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
