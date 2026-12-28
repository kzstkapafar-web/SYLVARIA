package net.sylvariamod.client.demon;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.network.DemonActionPacket;
import net.sylvariamod.network.ModNetworking;

/** Клавиши демона (переназначаются в настройках): G - облик, R - рёв, V - рывок, B - шипы. */
public final class DemonKeys {

    private static final String CATEGORY = "key.categories.sylvaria";

    public static final KeyMapping[] KEYS = {
            new KeyMapping("key.sylvaria.demon", InputConstants.KEY_G, CATEGORY),
            new KeyMapping("key.sylvaria.demon_roar", InputConstants.KEY_R, CATEGORY),
            new KeyMapping("key.sylvaria.demon_dash", InputConstants.KEY_V, CATEGORY),
            new KeyMapping("key.sylvaria.demon_fangs", InputConstants.KEY_B, CATEGORY)};

    private DemonKeys() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().player == null) return;
        for (int action = 0; action < KEYS.length; action++) {
            while (KEYS[action].consumeClick()) {
                ModNetworking.sendToServer(new DemonActionPacket(action));
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientDemonState.clear();
    }
}
