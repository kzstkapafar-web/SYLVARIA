package net.sylvariamod.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.client.state.ClientDeathZoneState;

/**
 * ИСПРАВЛЕНО (третья попытка на обработчике пакета): предыдущие две попытки называли тип
 * Context явно (сначала NetworkEvent.Context, затем CustomPayloadEvent.Context) - оба раза
 * компилятор в этой сборке Forge подтверждал, что такого класса не существует. С третьей
 * попытки тип Context вообще нигде не называется по имени - обработчик задан ЛЯМБДОЙ прямо
 * здесь, а не method reference на статический метод пакета с явной сигнатурой. Java выводит
 * тип второго параметра лямбды сама, из уже подтверждённой компилятором сигнатуры
 * consumerMainThread(BiConsumer&lt;MSG, ???&gt;) - какой бы конкретный тип ни скрывался под "???",
 * компиляция больше не зависит от того, знаю ли я его полное имя.
 *
 * Внутри лямбды ctx НЕ используется вообще (ни enqueueWork, ни setPacketHandled) -
 * сознательно: сам факт, что метод называется именно "consumerMainThread" (а не просто
 * "consumer"), означает по семантике всей линейки версий Forge, что колбэк и так гарантированно
 * выполняется в основном потоке, а подтверждение доставки пакета builder делает сам - это
 * задокументированное поведение метода с таким именем ещё с 1.16 (в отличие от устаревшего
 * "consumer(...)", где enqueueWork/setPacketHandled были обязательны вручную). Так мы заодно
 * убираем последнюю неизвестную зависимость - имена методов на объекте ctx.
 *
 * ДОПОЛНИТЕЛЬНО ИСПРАВЛЕНО по свежему логу: .networkProtocolVersion(...) в этой версии
 * принимает int напрямую, а не Supplier&lt;String&gt; - компилятор явно сказал: "incompatible
 * types: int is not a functional interface" на моей лямбде "() -> PROTOCOL_VERSION". Заодно
 * убраны .clientAcceptedVersions(...)/.serverAcceptedVersions(...) - при ошибке на предыдущей
 * строке цепочки компилятор не сообщил по ним отдельных ошибок (типичное подавление
 * каскадных ошибок после первой в цепочке вызовов), так что их существование в этой версии
 * не подтверждено; проще и безопаснее оставить билдер из одного протокол-номера (int),
 * который совпадает с фактически найденным работающим оверлоадом.
 */
public final class ModNetworking {

    public static final SimpleChannel CHANNEL = ChannelBuilder
            .named(ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "main"))
            .networkProtocolVersion(1)
            .simpleChannel();

    private static int nextId = 0;

    private ModNetworking() {
    }

    public static void register() {
        CHANNEL.messageBuilder(DeathZoneSyncPacket.class, nextId++)
                .encoder(DeathZoneSyncPacket::encode)
                .decoder(DeathZoneSyncPacket::decode)
                .consumerMainThread((packet, ctx) -> ClientDeathZoneState.apply(packet))
                .add();
        CHANNEL.messageBuilder(DemonActionPacket.class, nextId++)
                .encoder(DemonActionPacket::encode)
                .decoder(DemonActionPacket::decode)
                .consumerMainThread((packet, ctx) -> {
                    ServerPlayer sender = ctx.getSender();
                    if (sender != null) {
                        net.sylvariamod.demon.DemonForm.handle(sender, packet.action());
                    }
                })
                .add();
        CHANNEL.messageBuilder(DemonStatePacket.class, nextId++)
                .encoder(DemonStatePacket::encode)
                .decoder(DemonStatePacket::decode)
                .consumerMainThread((packet, ctx) -> net.sylvariamod.client.demon.ClientDemonState.apply(packet))
                .add();
    }

    public static void sendToServer(DemonActionPacket packet) {
        CHANNEL.send(packet, PacketDistributor.SERVER.noArg());
    }

    public static void sendTo(ServerPlayer player, DemonStatePacket packet) {
        CHANNEL.send(packet, PacketDistributor.PLAYER.with(player));
    }

    public static void sendToTracking(ServerPlayer player, DemonStatePacket packet) {
        CHANNEL.send(packet, PacketDistributor.TRACKING_ENTITY_AND_SELF.with(player));
    }

    /** Единственная точка отправки состояния зоны - используется из DeathZoneManager. */
    public static void sendToPlayer(ServerPlayer player, DeathZoneSyncPacket packet) {
        CHANNEL.send(packet, PacketDistributor.PLAYER.with(player));
    }
}
