package net.sylvariamod.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Кровавая чаша: жертва трёх сердец в обмен на силу и скорость. */
public class BloodChaliceItem extends TooltipItem {

    private static final float PRICE = 6.0F;

    public BloodChaliceItem(Properties properties) {
        super("blood_chalice", properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getHealth() <= PRICE) {
            return InteractionResultHolder.fail(stack);   // чаша не забирает последнюю кровь
        }
        if (level instanceof ServerLevel server) {
            player.hurt(level.damageSources().magic(), PRICE);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 0));
            server.sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY(1.0D), player.getZ(),
                    12, 0.3D, 0.2D, 0.3D, 0.1D);
            level.playSound(null, player.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 0.5F, 1.6F);
            player.getCooldowns().addCooldown(this, 600);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
