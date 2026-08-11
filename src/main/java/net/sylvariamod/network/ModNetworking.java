package net.sylvariamod.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.sylvariamod.SylvariaMod;

/**
 * ИСПРАВЛЕНО по логу сборки: заменено на классический SimpleChannel (см. комментарий в
 * DeathZoneSyncPacket - в этой сборке Forge нет пакетов нового payload API вообще). Вызывать
 * register() нужно явно из конструктора мода (см. SylvariaMod) - как и с остальными шинами в
 * этом проекте, полагаться на автосканирование не стоит.
 */
public final class ModNetworking {

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int nextId = 0;

    private ModNetworking() {
    }

    public static void register() {
        CHANNEL.messageBuilder(DeathZoneSyncPacket.class, nextId++)
                .encoder(DeathZoneSyncPacket::encode)
                .decoder(DeathZoneSyncPacket::decode)
                .consumerMainThread(DeathZoneSyncPacket::handle)
                .add();
    }

    /** Единственная точка отправки состояния зоны - используется из DeathZoneManager. */
    public static void sendToPlayer(ServerPlayer player, DeathZoneSyncPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
