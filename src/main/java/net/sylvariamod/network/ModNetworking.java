package net.sylvariamod.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.sylvariamod.SylvariaMod;

/**
 * ИСПРАВЛЕНО по официальной документации Forge (docs.minecraftforge.net, ветка 1.21.x,
 * раздел Networking -> SimpleImpl - сверено дословно с текущим кодом на странице):
 *
 *  1) SimpleChannel в актуальной версии Forge лежит ПРЯМО в пакете net.minecraftforge.network,
 *     без подпакета ".simple" - именно этот лишний ".simple" и был причиной ошибки
 *     "cannot find symbol: class SimpleChannel" в предыдущей сборке.
 *
 *  2) PacketDistributor.PLAYER.with(...) в актуальной версии принимает ServerPlayer НАПРЯМУЮ,
 *     а не Supplier<ServerPlayer> - официальный пример из документации: 
 *     `INSTANCE.send(PacketDistributor.PLAYER.with(serverPlayer), new MyMessage());`
 *     Раньше (в старых версиях Forge, судя по всему тогда, когда писался большой массив
 *     туториалов в интернете) это был `.with(() -> player)` - отсюда и ошибка компилятора
 *     "incompatible types: ServerPlayer is not a functional interface".
 *
 * Вызывать register() нужно явно из конструктора мода (см. SylvariaMod).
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
        CHANNEL.send(PacketDistributor.PLAYER.with(player), packet);
    }
}
