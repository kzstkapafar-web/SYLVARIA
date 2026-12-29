package net.sylvariamod.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Сфера теневого шага: переносит по взгляду туда, где хватает места. Сквозь стены не проходит. */
public class ShadowOrbItem extends TooltipItem {

    private static final double RANGE = 10.0D;

    public ShadowOrbItem(Properties properties) {
        super("shadow_orb", properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            Vec3 start = player.position();
            Vec3 look = player.getLookAngle();
            // луч останавливается на первой преграде, дальше отступаем, пока игрок не поместится
            double distance = player.pick(RANGE, 1.0F, false).getLocation().distanceTo(player.getEyePosition());
            Vec3 target = null;
            for (double d = distance - 0.5D; d > 1.0D; d -= 0.5D) {
                Vec3 candidate = start.add(look.scale(d));
                if (level.noCollision(player, player.getBoundingBox().move(candidate.subtract(start)))) {
                    target = candidate;
                    break;
                }
            }
            if (target == null) {
                return InteractionResultHolder.fail(stack);
            }
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, start.x, start.y + 1.0D, start.z, 40, 0.3D, 0.6D, 0.3D, 0.05D);
            player.teleportTo(target.x, target.y, target.z);
            player.resetFallDistance();
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, target.x, target.y + 1.0D, target.z, 40, 0.3D, 0.6D, 0.3D, 0.05D);
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7F, 0.7F);
            player.getCooldowns().addCooldown(this, 60);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
