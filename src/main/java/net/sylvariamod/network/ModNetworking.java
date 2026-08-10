package net.sylvariamod.network;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.event.RegisterPayloadHandlersEvent;
import net.minecraftforge.network.handling.IPayloadHandler;
import net.minecraftforge.network.registration.PayloadRegistrar;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.client.state.ClientDeathZoneState;

/**
 * Регистрация кастомных пакетов (Forge 1.21.1 payload API, пришедший на смену старому
 * SimpleChannel). Один пакет play-to-client - состояние смертельной зоны/проклятия/кровавой
 * луны для конкретного игрока. На сервер от клиента ничего не шлётся - клиенту нечего
 * сообщать серверу, вся логика авторитетна на сервере.
 */
@Mod.EventBusSubscriber(modid = SylvariaMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModNetworking {

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(SylvariaMod.MODID).versioned("1");

        registrar.playToClient(
                DeathZoneSyncPacket.TYPE,
                DeathZoneSyncPacket.STREAM_CODEC,
                (IPayloadHandler<DeathZoneSyncPacket>) (payload, context) ->
                        context.enqueueWork(() -> ClientDeathZoneState.apply(payload))
        );
    }
}
