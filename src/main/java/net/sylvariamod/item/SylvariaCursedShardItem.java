package net.sylvariamod.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Осколок Проклятого Алтаря.
 *
 * ПЕРЕДЕЛАНО ПОЛНОСТЬЮ по прямому отзыву пользователя ("не ванильная ерунда, а придуманная
 * механика"): первая версия просто навешивала три готовых ванильных эффекта (Ночное зрение,
 * Свечение, Слабость) - справедливо раскритиковано. Новая способность - "Крик Алтаря":
 * НИ ОДНОГО MobEffectInstance в этом классе нет вообще. Вместо этого:
 *
 *  1. Урон каждому враждебному мобу в ближнем радиусе считается вручную (не через
 *     зачарование/эффект) и зависит от того, сколько зарядов ОСТАЛОСЬ в осколке после
 *     использования - чем осколок "голоднее" (меньше зарядов), тем разрушительнее последний
 *     всплеск. Наносится напрямую через entity.hurt() с собственным DamageSource.
 *
 *  2. Отбрасывание считается вручную как радиальный вектор от игрока к каждой цели
 *     (entity.push(...)) - это НЕ зачарование "Отбрасывание", а расчёт в коде.
 *
 *  3. Каждый поражённый моб получает "Проклятую метку" (см. CurseMarkManager) - собственный
 *     реестр меток предмета, а не MobEffect: помеченные существа получают +50% урона от
 *     ЛЮБОГО источника ближайшие 5 секунд - если добить их обычным оружием, это ощутимо
 *     эффективнее, чем без метки.
 *
 *  4. Похищение здоровья: игрок получает мгновенное исцеление (player.heal(), НЕ эффект
 *     регенерации) - по одному сердцу за каждую поражённую цель, до 3 сердец за использование.
 *     "Крик" буквально забирает жизненную силу жертв и передаёт игроку.
 *
 *  5. Цена способности - НЕ ванильный дебафф Слабость, а прямой расход сытости
 *     (causeFoodExhaustion) - осколок буквально "съедает" силы игрока, а не временно
 *     ослабляет его готовым эффектом.
 *
 * Пассивный эффект (замедление накопления проклятия при ношении, см. CurseManager) и
 * подзарядка у алтаря (см. DeathZoneManager) не изменились - это уже была собственная логика,
 * не ванильные эффекты, критика к ним не относилась.
 */
public class SylvariaCursedShardItem extends Item {

    public static final int MAX_CHARGES = 5;
    public static final double SCREAM_RADIUS = 6.0D;
    private static final float BASE_DAMAGE = 3.0F;
    // Чем меньше зарядов останется ПОСЛЕ использования, тем сильнее финальный всплеск -
    // собственная формула, а не готовый ванильный скейлинг.
    private static final float LOW_CHARGE_DAMAGE_BONUS = 2.0F;
    private static final float KNOCKBACK_STRENGTH = 0.9F;
    private static final int MAX_HEAL_HEARTS = 3;

    public SylvariaCursedShardItem(Properties properties) {
        super(properties.durability(MAX_CHARGES));
    }

    public static int getCharges(ItemStack stack) {
        return MAX_CHARGES - stack.getDamageValue();
    }

    public static void setCharges(ItemStack stack, int charges) {
        stack.setDamageValue(MAX_CHARGES - Math.max(0, Math.min(MAX_CHARGES, charges)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (getCharges(stack) <= 0) {
            if (!level.isClientSide()) {
                player.displayClientMessage(
                        net.minecraft.network.chat.Component.translatable("item.sylvaria.sylvaria_cursed_shard.no_charges"),
                        true);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (level.isClientSide()) {
            return InteractionResultHolder.success(stack);
        }

        int chargesLeft = getCharges(stack) - 1;
        setCharges(stack, chargesLeft);

        // Собственная формула силы - тем мощнее, чем меньше зарядов остаётся после использования.
        float emptiness = 1.0F - (chargesLeft / (float) MAX_CHARGES);
        float damage = BASE_DAMAGE + emptiness * LOW_CHARGE_DAMAGE_BONUS;

        List<Mob> nearby = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(SCREAM_RADIUS),
                mob -> mob instanceof Enemy && mob.distanceToSqr(player) <= SCREAM_RADIUS * SCREAM_RADIUS);

        DamageSource screamDamage = level.damageSources().indirectMagic(player, player);
        int hits = 0;

        for (Mob monster : nearby) {
            // Радиальное отбрасывание - вектор от игрока к цели, собственный расчёт.
            double dx = monster.getX() - player.getX();
            double dz = monster.getZ() - player.getZ();
            double dist = Math.max(0.1D, Math.sqrt(dx * dx + dz * dz));
            monster.push((dx / dist) * KNOCKBACK_STRENGTH, 0.35D, (dz / dist) * KNOCKBACK_STRENGTH);

            monster.hurt(screamDamage, damage);
            CurseMarkManager.mark(monster);
            hits++;
        }

        if (hits > 0) {
            player.heal(Math.min(hits, MAX_HEAL_HEARTS) * 1.0F);
        }

        // Цена - расход сытости, а не готовый дебафф.
        player.causeFoodExhaustion(4.0F);
        player.getCooldowns().addCooldown(this, 60);

        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT,
                SoundSource.PLAYERS, 0.5F, 1.4F + emptiness * 0.4F);

        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SOUL,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    30, SCREAM_RADIUS * 0.4, 0.5, SCREAM_RADIUS * 0.4, 0.03);
        }

        return InteractionResultHolder.success(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
