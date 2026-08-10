package net.sylvariamod.temple;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.SylvariaMod;

/**
 * Визуальная часть зоны храма - полностью кастомная, никаких ванильных эффектов:
 * - туман и атмосфера красятся в кровавый цвет и сгущаются (ViewportEvent.ComputeFogColor/RenderFog);
 * - в небе (в подходящее время суток) появляется собственная текстура "кровавого полумесяца"
 *   поверх обычного неба - через официальную систему именованных GUI-слоёв Forge
 *   (RegisterGuiLayersEvent - в 1.21.x Forge переименовал старую систему IGuiOverlay/
 *   RegisterGuiOverlaysEvent именно в это, по образцу LayeredDraw.Layer из ванильного
 *   Minecraft), а не через подмену 3D-рендера купола неба миксинами/рефлексией - так надёжнее
 *   и не завязано на внутренние детали рендер-пайплайна, которые легко сломать вслепую без
 *   компилятора рядом.
 *
 * Зона определяется тем же поиском ближайшего алтаря, что и на сервере (TempleUtil), но здесь
 * это отдельный, чисто визуальный расчёт на клиенте - геймплейные эффекты (урон/баффы)
 * считает только сервер, см. TempleZoneServerHandler.
 */
public class TempleZoneClientHandler {

    private static final ResourceLocation BLOOD_MOON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "textures/gui/blood_moon.png");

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
                    target = (float) (1.0D - dist / TempleUtil.EFFECT_RADIUS);
                }
            }
        }

        intensity += (target - intensity) * 0.15F;
        if (Math.abs(intensity - target) < 0.01F) {
            intensity = target;
        }
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (intensity <= 0.001F) return;
        event.setRed(lerp(event.getRed(), 0.36F, intensity));
        event.setGreen(lerp(event.getGreen(), 0.02F, intensity));
        event.setBlue(lerp(event.getBlue(), 0.05F, intensity));
    }

    @SubscribeEvent
    public static void onFogDensity(ViewportEvent.RenderFog event) {
        if (intensity <= 0.001F) return;
        // Сгущаем туман (ближе старт/конец) пропорционально близости к алтарю -
        // тот самый "кровавый туман", который заволакивает окрестности храма.
        float shrink = 1.0F - intensity * 0.7F;
        event.setFarPlaneDistance(event.getFarPlaneDistance() * shrink);
        event.setNearPlaneDistance(event.getNearPlaneDistance() * shrink);
    }

    // Полноэкранный слой регистрируется отдельно, в ClientSetup.registerTempleOverlay -
    // RegisterGuiLayersEvent летит на mod-шину, а этот класс подписан на Forge-шину
    // (тик/туман), так что сама регистрация живёт там, где уже гарантированно работает
    // (ClientSetup - проверенный @Mod.EventBusSubscriber(bus=MOD) класс). Сигнатура метода
    // должна ТОЧНО совпадать с net.minecraft.client.gui.LayeredDraw.Layer#render(GuiGraphics,
    // DeltaTracker) - это ванильный функциональный интерфейс, на который завязана вся система
    // GUI-слоёв (и у Forge, и у самого Minecraft) начиная с 1.20.5+.
    public static void renderOverlay(GuiGraphics graphics, DeltaTracker deltaTracker) {
        if (intensity <= 0.001F) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        int w = graphics.guiWidth();
        int h = graphics.guiHeight();

        // Лёгкая кровавая дымка на весь экран - усиливается ближе к алтарю.
        int alpha = (int) (intensity * 90);
        int color = (alpha << 24) | (130 << 16) | (6 << 8) | 10;
        graphics.fill(0, 0, w, h, color);

        // Кровавый полумесяц вместо луны - показываем только ночью, там же, где обычно видна
        // луна (верхняя часть экрана), полностью своей текстурой поверх обычного неба.
        if (mc.level.isNight()) {
            int size = (int) (48 + intensity * 32);
            int x = w / 2 - size / 2;
            int y = (int) (h * 0.12F);
            graphics.setColor(1.0F, 1.0F, 1.0F, Math.min(1.0F, intensity + 0.35F));
            graphics.blit(BLOOD_MOON_TEXTURE, x, y, 0, 0, size, size, size, size);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
