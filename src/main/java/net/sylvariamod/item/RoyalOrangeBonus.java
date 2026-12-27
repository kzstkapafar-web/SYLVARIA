package net.sylvariamod.item;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.SylvariaMod;

import java.util.Set;

/** Пока царский апельсин лежит в инвентаре, игрок бьёт на 1,5 сильнее. Несколько штук не складываются. */
public final class RoyalOrangeBonus {

    private static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "royal_orange_damage");

    private RoyalOrangeBonus() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide
                || event.player.tickCount % 10 != 0) {
            return;
        }
        AttributeInstance damage = event.player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage == null) return;
        boolean carried = event.player.getInventory().hasAnyOf(Set.of(ModItems.ROYAL_ORANGE.get()));
        boolean active = damage.getModifier(ID) != null;
        if (carried && !active) {
            damage.addTransientModifier(new AttributeModifier(ID, 1.5D, AttributeModifier.Operation.ADD_VALUE));
        } else if (!carried && active) {
            damage.removeModifier(ID);
        }
    }
}
