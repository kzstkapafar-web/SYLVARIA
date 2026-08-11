package net.sylvariamod.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.sylvariamod.SylvariaMod;

/**
 * ИСПРАВЛЕНО по фактическим ошибкам компилятора (два лога подряд) + сверке с реальным
 * исходником Forge на GitHub (MinecraftForge/MinecraftForge, ветки 1.20.x и 1.21.x содержат
 * файл src/main/java/net/minecraftforge/network/ChannelBuilder.java - именно он, а не
 * устаревший NetworkRegistry.newSimpleChannel(...), который в вашей сборке отсутствует):
 *
 *  1) Канал строится через ChannelBuilder.named(...).networkProtocolVersion(...)
 *     .clientAcceptedVersions(...).serverAcceptedVersions(...).simpleChannel() -
 *     NetworkRegistry.newSimpleChannel(...) в этой версии не существует вообще (компилятор:
 *     "cannot find symbol: method newSimpleChannel").
 *
 *  2) CHANNEL.send() в этой версии принимает (СООБЩЕНИЕ, ЦЕЛЬ), а не (ЦЕЛЬ, СООБЩЕНИЕ) -
 *     компилятор явно показал сигнатуру "Channel.send(Object,PacketTarget)" при попытке
 *     вызвать в обратном порядке.
 *
 * Вызывать register() нужно явно из конструктора мода (см. SylvariaMod).
 */
public final class ModNetworking {

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = ChannelBuilder
            .named(ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "main"))
            .networkProtocolVersion(() -> PROTOCOL_VERSION)
            .clientAcceptedVersions(PROTOCOL_VERSION::equals)
            .serverAcceptedVersions(PROTOCOL_VERSION::equals)
            .simpleChannel();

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
        CHANNEL.send(packet, PacketDistributor.PLAYER.with(player));
    }
}
