package net.sylvariamod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Жнец проклятого храма: взмах задевает всех врагов рядом с целью. */
public class CursedScytheItem extends SwordItem {

    private static final double REACH = 3.0D;
    private static final float SWEEP_DAMAGE = 6.0F;

    public CursedScytheItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (target.level() instanceof ServerLevel level) {
            var source = attacker instanceof Player player
                    ? level.damageSources().playerAttack(player) : level.damageSources().mobAttack(attacker);
            for (Mob mob : level.getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(REACH, 1.0D, REACH),
                    m -> m != target && m != attacker && m instanceof Enemy)) {
                mob.hurt(source, SWEEP_DAMAGE);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, mob.getX(), mob.getY(0.5D), mob.getZ(), 1, 0, 0, 0, 0);
            }
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY(0.5D), target.getZ(),
                    16, 0.8D, 0.3D, 0.8D, 0.02D);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.sylvaria.cursed_scythe").withStyle(ChatFormatting.DARK_RED));
    }
}
