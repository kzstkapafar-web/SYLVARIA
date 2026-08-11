package net.sylvariamod.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.sylvariamod.client.state.ClientDeathZoneState;

import java.util.function.Supplier;

/**
 * ИСПРАВЛЕНО по логу сборки: изначально пакет был написан под новый Forge payload API
 * (CustomPacketPayload/StreamCodec/RegisterPayloadHandlersEvent) - компилятор явно сказал, что
 * пакетов net.minecraftforge.network.event/handling/registration в этой сборке Forge 52.1.14
 * НЕ СУЩЕСТВУЕТ. Значит эта сборка использует классический SimpleChannel API
 * (net.minecraftforge.network.simple.SimpleChannel + NetworkRegistry), который и применён
 * здесь: обычный класс с encode()/decode()/handle() вместо record+CustomPacketPayload.
 */
public class DeathZoneSyncPacket {

    private final boolean inZone;
    private final float intensity;
    private final int curseLevel;
    private final boolean bloodMoonActive;

    public DeathZoneSyncPacket(boolean inZone, float intensity, int curseLevel, boolean bloodMoonActive) {
        this.inZone = inZone;
        this.intensity = intensity;
        this.curseLevel = curseLevel;
        this.bloodMoonActive = bloodMoonActive;
    }

    public boolean inZone() {
        return inZone;
    }

    public float intensity() {
        return intensity;
    }

    public int curseLevel() {
        return curseLevel;
    }

    public boolean bloodMoonActive() {
        return bloodMoonActive;
    }

    public static void encode(DeathZoneSyncPacket packet, FriendlyByteBuf buf) {
        buf.writeBoolean(packet.inZone);
        buf.writeFloat(packet.intensity);
        buf.writeVarInt(packet.curseLevel);
        buf.writeBoolean(packet.bloodMoonActive);
    }

    public static DeathZoneSyncPacket decode(FriendlyByteBuf buf) {
        boolean inZone = buf.readBoolean();
        float intensity = buf.readFloat();
        int curseLevel = buf.readVarInt();
        boolean bloodMoonActive = buf.readBoolean();
        return new DeathZoneSyncPacket(inZone, intensity, curseLevel, bloodMoonActive);
    }

    /**
     * Выполняется на клиенте в основном потоке (enqueueWork). Отправитель на сервере -
     * ServerPlayer, но этот метод сам по себе универсален и ничего не знает про отправителя -
     * NetworkEvent.Context здесь только за тем, чтобы вызвать setPacketHandled(true).
     */
    public static void handle(DeathZoneSyncPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> ClientDeathZoneState.apply(packet));
        ctx.setPacketHandled(true);
    }
}
