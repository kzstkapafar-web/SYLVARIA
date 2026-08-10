package net.sylvariamod.client.state;

import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Продвигает ClientDeathZoneState.advanceFrame() ровно один раз за кадр, до того как любой
 * из fog/overlay/sky хуков успеет прочитать displayIntensity в этом кадре. Все остальные
 * клиентские рендер-классы (TempleZoneClientHandler, CurseOverlayRenderer,
 * BloodMoonSkyRenderer) только читают ClientDeathZoneState.getDisplayIntensity() - никто,
 * кроме этого класса, не вызывает advanceFrame().
 */
public class ClientFrameTicker {

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        ClientDeathZoneState.advanceFrame();
    }

    // Сбрасываем состояние при выходе из мира/отключении от сервера - иначе, зайдя на другой
    // сервер/в одиночный мир, игрок мог бы на мгновение унести с собой старый туман/проклятие
    // от прошлой сессии, пока не придёт первый свежий пакет.
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientDeathZoneState.reset();
    }
}
