package net.sylvariamod.temple;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.SylvariaMod;

/**
 * Визуальная часть зоны храма - полностью кастомная, никаких ванильных эффектов:
 * - туман и атмосфера красятся в кровавый цвет и сгущаются (ViewportEvent.ComputeFogColor/RenderFog);
 * - в небе (в подходящее время суток) появляется собственная текстура "кровавого полумесяца"
 *   поверх обычного неба - через официальную систему GUI-оверлеев Forge
 *   (RegisterGuiOverlaysEvent/IGuiOverlay).
 *
 * ИСПРАВЛЕНО (10.08.2026, повторно): предыдущие 3 попытки регистрации (RegisterGuiLayersEvent
 * от NeoForge; угаданная вслепую константа HOTBAR_AND_DECOS; AddGuiOverlayLayersEvent/
 * ForgeLayeredDraw) не подходят - все три класса появились только в Forge 58.0.9 (ветка для
 * Minecraft 1.21.8), а этот проект собирается под Forge 52.1.14 для Minecraft 1.21.1
 * (см. gradle.properties), где их попросту нет. Реальный, существующий в 52.x API -
 * RegisterGuiOverlaysEvent + IGuiOverlay, с сигнатурой render(ForgeGui, GuiGraphics, float,
 * int, int) - НЕ LayeredDraw.Layer(GuiGraphics, DeltaTracker), это разные интерфейсы.
 * Сама регистрация по-прежнему в ClientSetup.registerTempleOverlay (mod-шина), этот класс
 * только предоставляет статический метод нужной сигнатуры.
 *
 * Зона определяется тем же поиском ближайшего алтаря, что и на сервере (TempleUtil), но здесь
 * это отдельный, чисто визуальный расчёт на клиенте - геймплейные эффекты (урон/баффы)
 * считает только сервер, см. TempleZoneServerHandler.
 *
 * ВАЖНОЕ ОГРАНИЧЕНИЕ: это НЕ подменяет настоящую 3D-луну ванильного рендера неба (та рисуется
 * в LevelRenderer.renderSky и мод её не трогает - подмена потребовала бы миксина). Красный
 * полумесяц - это отдельная 2D-иконка, нарисованная поверх экрана в фиксированной точке (по
 * центру, ~12% от верха), а не замена текстуры настоящей луны в небе. Обе луны будут видны
 * одновременно, и если игрок смотрит не туда, где иконка оверлея, настоящая ванильная луна
 * (которая может быть где угодно на экране в зависимости от угла камеры) останется как есть.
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

    // Полноэкранный оверлей регистрируется отдельно, в ClientSetup.registerTempleOverlay -
    // RegisterGuiOverlaysEvent летит на mod-шину, а этот класс подписан на Forge-шину
    // (тик/туман), так что сама регистрация живёт там, где уже гарантированно работает
    // (ClientSetup - проверенный @Mod.EventBusSubscriber(bus=MOD) класс). Сигнатура метода
    // должна ТОЧНО совпадать с функциональным интерфейсом
    // net.minecraftforge.client.gui.overlay.IGuiOverlay#render(ForgeGui, GuiGraphics, float,
    // int, int) - это настоящий Forge-интерфейс для GUI-оверлеев в ветке 52.x (1.21.1),
    // не путать с ванильным LayeredDraw.Layer(GuiGraphics, DeltaTracker), под который эта
    // сигнатура была написана раньше по ошибке (см. комментарий класса выше).
    public static void renderOverlay(ForgeGui gui, GuiGraphics graphics, float partialTick,
                                      int screenWidth, int screenHeight) {
        if (intensity <= 0.001F) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        // Лёгкая кровавая дымка на весь экран - усиливается ближе к алтарю.
        int alpha = (int) (intensity * 90);
        int color = (alpha << 24) | (130 << 16) | (6 << 8) | 10;
        graphics.fill(0, 0, screenWidth, screenHeight, color);

        // Кровавый полумесяц - показываем только ночью, отдельной 2D-иконкой поверх экрана
        // (см. предупреждение об ограничении в комментарии класса - настоящую 3D-луну в небе
        // это не подменяет).
        if (mc.level.isNight()) {
            int size = (int) (48 + intensity * 32);
            int x = screenWidth / 2 - size / 2;
            int y = (int) (screenHeight * 0.12F);
            graphics.setColor(1.0F, 1.0F, 1.0F, Math.min(1.0F, intensity + 0.35F));
            graphics.blit(BLOOD_MOON_TEXTURE, x, y, 0, 0, size, size, size, size);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}

