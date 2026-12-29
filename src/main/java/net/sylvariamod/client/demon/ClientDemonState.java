package net.sylvariamod.client.demon;

import net.sylvariamod.network.DemonStatePacket;

import java.util.HashMap;
import java.util.Map;

/** Кто сейчас демон и какая анимация идёт. Без клиентских классов Minecraft. */
public final class ClientDemonState {

    private static final Map<Integer, DemonStatePacket> DEMONS = new HashMap<>();
    private static final Map<Integer, DemonStatePacket> LAST = new HashMap<>();

    private ClientDemonState() {
    }

    public static void apply(DemonStatePacket packet) {
        LAST.put(packet.entityId(), packet);
        if (packet.demon()) {
            DEMONS.put(packet.entityId(), packet);
        } else {
            DEMONS.remove(packet.entityId());
        }
    }

    public static boolean isDemon(int entityId) {
        return DEMONS.containsKey(entityId);
    }

    public static DemonStatePacket last(int entityId) {
        return LAST.get(entityId);
    }

    public static void clear() {
        DEMONS.clear();
        LAST.clear();
    }
}
