package net.sylvariamod.temple;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Визуальная часть зоны храма - туман и атмосфера красятся в кровавый цвет и сгущаются
 * (ViewportEvent.ComputeFogColor/RenderFog) по мере приближения к алтарю.
 *
 * УБРАНО (10.08.2026): полноэкранный 2D-оверлей (кровавая дымка на весь экран + иконка
 * "кровавого полумесяца") через GUI-оверлеи Forge. Проверено 4 попытки подряд (в т.ч.
 * RegisterGuiLayersEvent от NeoForge, AddGuiOverlayLayersEvent/ForgeLayeredDraw,
 * RegisterGuiOverlaysEvent/IGuiOverlay/ForgeGui) - ни один из этих классов не существует
 * в Forge 52.1.14 (ветка для Minecraft 1.21.1, см. gradle.properties). Это не опечатка и не
 * ошибка версии API: вся система GUI-оверлеев Forge (ForgeGui, IGuiOverlay,
 * RegisterGuiOverlaysEvent, RenderGuiOverlayEvent, RenderGuiEvent) была ПОЛНОСТЬЮ УДАЛЕНА
 * из Forge начиная с 1.20.5 - Mojang ввела собственную layered-rendering систему
 * (net.minecraft.client.gui.LayeredDraw), а Forge не добавила замену без миксинов
 * (подтверждено официально: github.com/MinecraftForge/MinecraftForge issue #10546,
 * "[1.21.1] RenderGuiEvent no longer exists", закрыт как won't-fix - "cancelling a Gui from
 * being rendered is completely impossible now without some sort of Mixin"). У этого проекта
 * нет миксин-инфраструктуры (SylvariaMod.mixins.json, mixin{} в build.gradle), добавлять её
 * ради декоративной иконки - несоразмерный риск. Если в будущем понадобится полноэкранный
 * 2D-оверлей на Forge 52.x - единственный рабочий путь: (1) подключить mixin (SpongePowered
 * Mixin, обычно уже транзитивно есть у ModLauncher, но нужен mixins.json + refmap +
 * подключение в build.gradle) и миксинить Gui/GuiGraphics, либо (2) отрисовать контент как
 * часть 3D-сцены через RenderLevelStageEvent (см. net.minecraftforge.client.event), разместив
 * геометрию перед камерой - оба варианта требуют отдельной, аккуратной реализации, а не
 * угадывания названия события. Кровавый туман (см. ниже) отрабатывает без всего этого и
 * компилируется на 52.x без проблем - именно он и остался.
 *
 * Зона определяется тем же поиском ближайшего алтаря, что и на сервере (TempleUtil), но здесь
 * это отдельный, чисто визуальный расчёт на клиенте - геймплейные эффекты (урон/баффы)
 * считает только сервер, см. TempleZoneServerHandler.
 */
public class TempleZoneClientHandler {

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

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
