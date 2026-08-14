package net.sylvariamod.temple;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.client.state.ClientDeathZoneState;

/**
 * Клиентская визуальная часть кровавого тумана - ПЕРЕРАБОТАНО.
 *
 * Что изменилось и почему (см. полный аудит в задаче):
 *
 *  1) Больше не ищет алтарь сам - источник истины теперь ClientDeathZoneState, обновляемый
 *     пакетами от DeathZoneManager. Клиент только рисует, ничего не решает сам.
 *
 *  2) Сглаживание вынесено в отдельный ClientFrameTicker (ровно раз за кадр, через
 *     TickEvent.RenderTickEvent, а не через getDeltaFrameTime() - этого метода в данной
 *     сборке Minecraft/Forge нет, компилятор подтвердил: "cannot find symbol"). Оба fog-хука
 *     здесь только читают уже готовое число.
 *
 *  3) Дистанции тумана уменьшены на порядок: было 30/12, стало 16/3.5 - плотная дымка вокруг
 *     игрока, а не дальний дым на горизонте.
 *
 *  4) Сервер больше НЕ накладывает MobEffects.DARKNESS (см. CurseManager) - у Darkness своя
 *     независимая пульсация экрана, конфликтовавшая с этим туманом (настоящая причина
 *     мигания из аудита).
 *
 *  5) ИСПРАВЛЕНО по логу сборки: изначально визуал проклятия рисовался отдельным классом
 *     CurseOverlayRenderer через RenderGuiEvent.Post - компилятор подтвердил, что в этой
 *     сборке Forge 52.1.14 класса RenderGuiEvent не существует вообще (согласуется с уже
 *     имевшимся в проекте комментарием про удаление RegisterGuiOverlaysEvent и всего
 *     GUI-overlay API без замены без миксинов). Поэтому визуал проклятия теперь НЕ отдельный
 *     полноэкранный оверлей, а усиление того же тумана: onFogColor подмешивает более тёмный и
 *     более насыщенный красный тон, когда curseLevel растёт, поверх обычного зонального
 *     затемнения от intensity. Этот путь (ViewportEvent) уже подтверждённо работает в данной
 *     сборке - используется без изменений с самого начала проекта.
 */
public class TempleZoneClientHandler {

    // Максимальная дальность тумана - вне алтаря (intensity -> 0), но всё ещё в зоне.
    private static final float OUTER_FOG_DISTANCE = 16.0F;
    // Дальность тумана в упор к алтарю (intensity -> 1) - плотный туман вокруг игрока.
    private static final float INNER_FOG_DISTANCE = 3.5F;

    private static final float OUTER_FOG_START = 4.0F;
    private static final float INNER_FOG_START = 0.6F;

    private static final float FOG_RED = 0.20F;
    private static final float FOG_GREEN = 0.018F;
    private static final float FOG_BLUE = 0.055F;

    // Проклятие максимального уровня делает туман заметно темнее и краснее - замена
    // убранной отдельной виньетки (см. пункт 5 выше).
    private static final float CURSE_FOG_RED = 0.05F;
    private static final float CURSE_FOG_GREEN = 0.0F;
    private static final float CURSE_FOG_BLUE = 0.0F;

    private static boolean loggedFluidBlock = false;

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float intensity = ClientDeathZoneState.getDisplayIntensity();
        int curseLevel = ClientDeathZoneState.getCurseLevel();
        if (intensity <= 0.001F && curseLevel <= 0) return;

        Minecraft mc = Minecraft.getInstance();
        FogType fluid = mc.gameRenderer.getMainCamera().getFluidInCamera();
        if (fluid != FogType.NONE) {
            // ВРЕМЕННАЯ ДИАГНОСТИКА: проверяем гипотезу, что рядом с водой (как на скриншоте
            // с алтарём у воды) камера ложно детектится как "в жидкости", из-за чего весь
            // туман/проклятие целиком пропускается этой ранней проверкой. Печатаем ОДИН раз
            // за сессию, не спамим.
            if (!loggedFluidBlock && mc.player != null) {
                loggedFluidBlock = true;
                mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        "[Sylvaria-debug] туман заблокирован: камера в жидкости (" + fluid + ")"), false);
            }
            return;
        }

        float colorStrength = Math.min(0.30F + intensity * 0.35F, 0.65F);
        float targetR = lerp(FOG_RED, CURSE_FOG_RED, curseLevel / 3.0F);
        float targetG = lerp(FOG_GREEN, CURSE_FOG_GREEN, curseLevel / 3.0F);
        float targetB = lerp(FOG_BLUE, CURSE_FOG_BLUE, curseLevel / 3.0F);

        event.setRed(lerp(event.getRed(), targetR, colorStrength));
        event.setGreen(lerp(event.getGreen(), targetG, colorStrength));
        event.setBlue(lerp(event.getBlue(), targetB, colorStrength));
    }

    @SubscribeEvent
    public static void onFogDensity(ViewportEvent.RenderFog event) {
        float intensity = ClientDeathZoneState.getDisplayIntensity();
        if (intensity <= 0.001F) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer.getMainCamera().getFluidInCamera() != FogType.NONE) return;

        // Проклятие дополнительно чуть сужает дальность видимости сверх зональной интенсивности -
        // усталость/дурнота от долгого пребывания в зоне, не только близость к алтарю.
        int curseLevel = ClientDeathZoneState.getCurseLevel();
        float curseSqueeze = 1.0F - curseLevel * 0.08F;

        float farDistance = lerp(OUTER_FOG_DISTANCE, INNER_FOG_DISTANCE, intensity) * curseSqueeze;
        float nearDistance = lerp(OUTER_FOG_START, INNER_FOG_START, intensity);

        nearDistance = Math.max(nearDistance, 0.4F);
        farDistance = Math.max(farDistance, nearDistance + 2.0F);

        event.setNearPlaneDistance(nearDistance);
        event.setFarPlaneDistance(farDistance);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
