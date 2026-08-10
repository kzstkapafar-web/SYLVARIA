package net.sylvariamod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.sylvariamod.SylvariaMod;

/**
 * Единственный источник правды о смертельной зоне - считается на сервере
 * ({@code DeathZoneManager}) и рассылается только тому игроку, которого касается, только
 * когда состояние реально изменилось (см. DeathZoneManager.tick). Клиент НИЧЕГО не
 * пересчитывает сам (раньше TempleZoneClientHandler заново сканировал блоки вокруг игрока -
 * это и дублировало серверную логику, и было источником рывков при рендере).
 *
 * intensity - "сырое" сближение с алтарём 0..1 (сервер считает его РАЗ в интервал, а не
 * каждый кадр); плавное сглаживание для рендера делает уже клиент в ClientDeathZoneState,
 * используя дельту кадра, а не дельту тика - отсюда стабильность на любом FPS.
 */
public record DeathZoneSyncPacket(boolean inZone, float intensity, int curseLevel, boolean bloodMoonActive)
        implements CustomPacketPayload {

    public static final Type<DeathZoneSyncPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "death_zone_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DeathZoneSyncPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, DeathZoneSyncPacket::inZone,
            ByteBufCodecs.FLOAT, DeathZoneSyncPacket::intensity,
            ByteBufCodecs.VAR_INT, DeathZoneSyncPacket::curseLevel,
            ByteBufCodecs.BOOL, DeathZoneSyncPacket::bloodMoonActive,
            DeathZoneSyncPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
