package net.sylvariamod.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Осколок Проклятого Алтаря - новый предмет, придуманный и реализованный по запросу
 * "новые механики для алтаря, новый проклятый предмет с новыми способностями".
 *
 * ДИЗАЙН (риск/награда, тематически завязан на существующую систему проклятия алтаря):
 *
 *  - ЗАРЯДЫ: до MAX_CHARGES штук, визуализируются как обычная шкала прочности предмета
 *    (0 использовано = полная зелёная полоса, максимум использовано = пустая/красная).
 *    Перезаряжается САМ, если стоять в радиусе действия алтаря - каждые RECHARGE_INTERVAL
 *    тиков, пока игрок в зоне, добавляется 1 заряд. Это единственный способ его
 *    перезарядить - предмет буквально "питается" от алтаря, поощряя возвращаться к нему.
 *
 *  - АКТИВНАЯ СПОСОБНОСТЬ (ПКМ, тратит 1 заряд): "Кровавое зрение" - даёт игроку Ночное
 *    зрение на 10 секунд и подсвечивает (Glowing) всех враждебных мобов в радиусе 20 блоков
 *    на то же время - полезно для разведки/охоты в тёмном лесу Sylvaria. Плата: игрок сразу
 *    получает Слабость на тот же срок - способность не бесплатна, это компромисс, а не
 *    чистый баф.
 *
 *  - ПАССИВНЫЙ ЭФФЕКТ (просто держать в руке, без активации): проклятие от алтаря копится
 *    на 25% медленнее - реализовано в CurseManager, читает наличие предмета в руках игрока.
 *    Логика: предмет "оттягивает" часть проклятия на себя, но не отменяет его полностью.
 *
 * Получение: рецепт крафта (см. data/sylvaria/recipe/sylvaria_cursed_shard.json) -
 * светящийся кристалл + тёмные кирпичи с рунами, тематически "собранный из частей алтаря".
 */
public class SylvariaCursedShardItem extends Item {

    public static final int MAX_CHARGES = 5;
    public static final int ABILITY_DURATION_TICKS = 200; // 10 секунд
    public static final double ABILITY_RADIUS = 20.0D;

    public SylvariaCursedShardItem(Properties properties) {
        super(properties.durability(MAX_CHARGES));
    }

    public static int getCharges(net.minecraft.world.item.ItemStack stack) {
        return MAX_CHARGES - stack.getDamageValue();
    }

    public static void setCharges(net.minecraft.world.item.ItemStack stack, int charges) {
        stack.setDamageValue(MAX_CHARGES - Math.max(0, Math.min(MAX_CHARGES, charges)));
    }

    @Override
    public InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level level, Player player, InteractionHand hand) {
        net.minecraft.world.item.ItemStack stack = player.getItemInHand(hand);

        if (getCharges(stack) <= 0) {
            if (!level.isClientSide()) {
                player.displayClientMessage(
                        net.minecraft.network.chat.Component.translatable("item.sylvaria.sylvaria_cursed_shard.no_charges"),
                        true);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide()) {
            setCharges(stack, getCharges(stack) - 1);

            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, ABILITY_DURATION_TICKS, 0, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ABILITY_DURATION_TICKS, 1, false, true, true));

            List<Monster> nearby = level.getEntitiesOfClass(Monster.class,
                    player.getBoundingBox().inflate(ABILITY_RADIUS));
            for (Monster monster : nearby) {
                monster.addEffect(new MobEffectInstance(MobEffects.GLOWING, ABILITY_DURATION_TICKS, 0, false, false, false));
            }

            level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT,
                    SoundSource.PLAYERS, 0.4F, 1.6F);

            if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.WITCH,
                        player.getX(), player.getEyeY(), player.getZ(),
                        20, 0.4, 0.4, 0.4, 0.02);
            }
        }

        return InteractionResultHolder.success(stack);
    }

    @Override
    public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
        // Лёгкое зачарованное свечение поверх анимированной текстуры - подчёркивает, что
        // предмет магический/проклятый, а не обычный крафтовый материал.
        return true;
    }
}
