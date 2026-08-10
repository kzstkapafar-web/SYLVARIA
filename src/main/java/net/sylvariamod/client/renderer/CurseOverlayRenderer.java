package net.sylvariamod.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.client.state.ClientDeathZoneState;

/**
 * Собственная визуализация проклятия - тёмно-красная виньетка по краям экрана,
 * усиливающаяся с уровнем проклятия. Полностью заменяет ванильный MobEffects.DARKNESS
 * (который сервер больше не накладывает, см. CurseManager) - именно ванильная Darkness была
 * источником "мигания" из аудита, так как пульсировала независимо от нашего тумана.
 *
 * Рисуется через RenderGuiEvent.Post - именно этот API (не RegisterGuiOverlaysEvent, который
 * удалён из Forge начиная с 1.20.5, см. комментарий в ClientSetup) остаётся доступным в
 * Forge 52.1.14 для рисования поверх HUD без миксинов.
 */
public class CurseOverlayRenderer {

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        int curseLevel = ClientDeathZoneState.getCurseLevel();
        if (curseLevel <= 0) return;

        // 0..1 от уровня проклятия (0=NONE..3=SEVERE, см. CurseLevel) плюс лёгкая добавка от
        // текущей близости к алтарю - так виньетка не выглядит "залипшей" на одном значении,
        // пока игрок топчется на границе зоны.
        float levelFactor = curseLevel / 3.0F;
        float zoneFactor = ClientDeathZoneState.getDisplayIntensity();
        float strength = Math.min(1.0F, levelFactor * 0.7F + zoneFactor * 0.3F);
        if (strength <= 0.01F) return;

        GuiGraphics graphics = event.getGuiGraphics();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        int alpha = (int) (strength * 160) & 0xFF;
        int color = (alpha << 24) | 0x330006; // тёмно-бордовый, не чисто-красный (не "стекло")

        RenderSystem.enableBlend();
        int band = Math.max(24, (int) (Math.min(width, height) * 0.12F * (0.4F + strength)));

        // Четыре полосы по краям экрана - дешёвая, но эффективная виньетка без шейдеров.
        graphics.fill(0, 0, width, band, color);
        graphics.fill(0, height - band, width, height, color);
        graphics.fill(0, 0, band, height, color);
        graphics.fill(width - band, 0, width, height, color);
        RenderSystem.disableBlend();
    }
}
