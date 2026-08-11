package net.sylvariamod.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.CustomPayloadEvent;
import net.sylvariamod.client.state.ClientDeathZoneState;

/**
 * ИСПРАВЛЕНО по фактическим ошибкам компилятора (два лога подряд) + сверке с реальным
 * исходником Forge на GitHub (MinecraftForge/MinecraftForge, ветка 1.21.x, файл
 * src/main/java/net/minecraftforge/network/simple/handler/SimpleHandlerFlow.java) - в этой
 * версии Forge класс контекста пакета называется CustomPayloadEvent.Context, а не
 * NetworkEvent.Context (последнего в этой сборке не существует вообще - компилятор дважды
 * подряд подтвердил: "cannot find symbol: class NetworkEvent"). И вместо
 * Supplier&lt;Context&gt; обработчик теперь получает Context НАПРЯМУЮ, без обёртки в Supplier -
 * это тоже подтверждено компилятором явно ("Context cannot be converted to Supplier<Context>"
 * при попытке передать старую сигнатуру).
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

    /** Выполняется на клиенте. Context здесь уже "живой" объект, не Supplier - вызывается сразу. */
    public static void handle(DeathZoneSyncPacket packet, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> ClientDeathZoneState.apply(packet));
        ctx.setPacketHandled(true);
    }
}
