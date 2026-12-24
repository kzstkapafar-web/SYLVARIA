package net.sylvariamod.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * "Проклятая метка" - собственная, придуманная механика Осколка Проклятого Алтаря, НЕ
 * основанная на ванильных MobEffect'ах (в отличие от первой версии предмета, которая просто
 * навешивала Ночное зрение/Свечение/Слабость - справедливо раскритикованную как "ванильная
 * ерунда"). Вместо MobEffectInstance здесь простой собственный реестр: UUID сущности ->
 * игровое время, до которого действует метка. Отдельный слушатель LivingHurtEvent проверяет
 * этот реестр и, если жертва помечена, увеличивает урон от ЛЮБОГО источника на MARK_BONUS -
 * то есть это не баф/дебаф в привычном смысле слова, а модификатор урона, работающий на
 * уровне боевой системы, а не потенциальной системы.
 */
public class CurseMarkManager {

    private static final float MARK_DAMAGE_BONUS = 0.5F; // +50% урона по помеченной цели
    private static final int MARK_DURATION_TICKS = 100; // 5 секунд

    private static final Map<UUID, Long> markedUntil = new ConcurrentHashMap<>();

    private CurseMarkManager() {
    }

    public static void mark(LivingEntity entity) {
        long expiresAt = entity.level().getGameTime() + MARK_DURATION_TICKS;
        markedUntil.put(entity.getUUID(), expiresAt);
    }

    public static boolean isMarked(LivingEntity entity) {
        Long expiresAt = markedUntil.get(entity.getUUID());
        if (expiresAt == null) return false;
        if (entity.level().getGameTime() > expiresAt) {
            markedUntil.remove(entity.getUUID());
            return false;
        }
        return true;
    }

    public static void clear() {
        markedUntil.clear();
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (isMarked(event.getEntity())) {
            event.setAmount(event.getAmount() * (1.0F + MARK_DAMAGE_BONUS));
        }
    }
}
