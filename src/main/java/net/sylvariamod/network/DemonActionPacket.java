package net.sylvariamod.network;

import net.minecraft.network.FriendlyByteBuf;

/** Клиент просит: 0 - превратиться или вернуться, 1 - рёв, 2 - рывок, 3 - шипы. */
public record DemonActionPacket(int action) {

    public static void encode(DemonActionPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.action);
    }

    public static DemonActionPacket decode(FriendlyByteBuf buf) {
        return new DemonActionPacket(buf.readVarInt());
    }
}
