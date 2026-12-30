package net.sylvariamod.client.demon;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.sylvariamod.demon.DemonForm;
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

    private static boolean jumpWasDown;
    private static int airTicks;

    /** Полёт своего демона: нажатие прыжка в воздухе - взмах, удержание - горизонтальный планирующий полёт. */
    @SubscribeEvent
    public static void onFlightTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (event.phase != TickEvent.Phase.END || player == null || mc.isPaused()) return;
        DemonRenderer.tickAll(mc);

        boolean jump = mc.options.keyJump.isDown();
        airTicks = player.onGround() || player.isInWater() ? 0 : airTicks + 1;
        if (ClientDemonState.isDemon(player.getId()) && !player.getAbilities().flying && airTicks > 2) {
            if (jump && !jumpWasDown) {
                ModNetworking.sendToServer(new DemonActionPacket(DemonForm.FLAP));
            }
            Vec3 motion = player.getDeltaMovement();
            if (jump && motion.y < -0.08D) {
                // крылья держат воздух: падаем медленно и набираем скорость по взгляду
                Vec3 look = player.getLookAngle();
                double x = motion.x + look.x * 0.045D;
                double z = motion.z + look.z * 0.045D;
                double speed = Math.sqrt(x * x + z * z);
                double limit = speed > 0.75D ? 0.75D / speed : 1.0D;
                player.setDeltaMovement(x * limit, -0.08D, z * limit);
            }
        }
        jumpWasDown = jump;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientDemonState.clear();
    }
}
