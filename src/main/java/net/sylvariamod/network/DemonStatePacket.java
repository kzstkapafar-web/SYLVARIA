package net.sylvariamod.network;

import net.minecraft.network.FriendlyByteBuf;

/** Сервер сообщает клиентам облик игрока и начатую анимацию. */
public record DemonStatePacket(int entityId, boolean demon, int animation, long startTime) {

    public static void encode(DemonStatePacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityId);
        buf.writeBoolean(packet.demon);
        buf.writeVarInt(packet.animation);
        buf.writeLong(packet.startTime);
    }

    public static DemonStatePacket decode(FriendlyByteBuf buf) {
        return new DemonStatePacket(buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), buf.readLong());
    }
}
