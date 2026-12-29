package net.sylvariamod.curse;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.item.ModItems;

/** Проклятие храма. Накопленное время хранится в данных игрока и переживает перезаход. */
public final class CurseManager {

    private static final ResourceLocation SLOW_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "temple_curse_slowness");
    private static final String KEY = "sylvaria_curse_ticks";
    private static final float MAX_TICKS = 600.0F;

    private CurseManager() {
    }

    public static CurseLevel tick(ServerPlayer player, boolean inZone, int currentTick, int elapsed) {
        float ticks = player.getPersistentData().getFloat(KEY);
        CurseLevel before = CurseLevel.getLevelFor((int) ticks, ticks > 0);
        boolean shard = player.getMainHandItem().is(ModItems.SYLVARIA_CURSED_SHARD.get())
                || player.getOffhandItem().is(ModItems.SYLVARIA_CURSED_SHARD.get());

        float rate = net.sylvariamod.item.GearBonus.curseRate(player) * (shard ? 0.75F : 1.0F);
        ticks = inZone && rate > 0.0F
                ? Math.min(MAX_TICKS, ticks + elapsed * rate)
                : Math.max(0.0F, ticks - elapsed * 0.5F);
        player.getPersistentData().putFloat(KEY, ticks);

        CurseLevel level = CurseLevel.getLevelFor((int) ticks, ticks > 0);
        if (level.ordinal() > before.ordinal()) {
            player.displayClientMessage(Component.translatable("curse.sylvaria.level" + level.ordinal()), true);
        }
        applySlowness(player, level);
        if (level.isMax() && currentTick % 40 == 0) {
            player.hurt(player.damageSources().magic(), 1.0F);
        }
        return level;
    }

    /** Снимает и накопление, и замедление (без этого замедление уезжало вместе с игроком). */
    public static void reset(ServerPlayer player) {
        player.getPersistentData().remove(KEY);
        applySlowness(player, CurseLevel.NONE);
    }

    private static void applySlowness(ServerPlayer player, CurseLevel level) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(SLOW_MODIFIER_ID);
        if (level.strength > 0.0F) {
            speed.addTransientModifier(new AttributeModifier(SLOW_MODIFIER_ID,
                    -0.6D * level.strength, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }
}
