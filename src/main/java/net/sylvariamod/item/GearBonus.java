package net.sylvariamod.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Set;

/** Комплектный бонус храмовой брони и проверки для проклятия. */
public final class GearBonus {

    private static final float RAGE_HEALTH = 8.0F;

    private GearBonus() {
    }

    public static boolean hasFullCursedSet(Player player) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!(player.getItemBySlot(slot).getItem() instanceof SylvariaArmorItem armor) || !armor.set().equals("cursed")) {
                return false;
            }
        }
        return true;
    }

    /** Множитель накопления проклятия: комплект - полный иммунитет, оберег - вдвое медленнее. */
    public static float curseRate(Player player) {
        if (hasFullCursedSet(player)) {
            return 0.0F;
        }
        return player.getInventory().hasAnyOf(Set.of(ModItems.MOON_CHARM.get())) ? 0.5F : 1.0F;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide || player.tickCount % 10 != 0) {
            return;
        }
        if (player.getHealth() <= RAGE_HEALTH && hasFullCursedSet(player)) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, true, false));
        }
    }
}
