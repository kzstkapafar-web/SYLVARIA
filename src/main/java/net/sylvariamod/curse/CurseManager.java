package net.sylvariamod.curse;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.sylvariamod.SylvariaMod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Проклятие храма - собственная механика мода, НЕ ванильные MobEffects (см. аудит: Darkness
 * давал непредсказуемую пульсацию экрана, конфликтующую с кастомным туманом). Сейчас
 * применяет два эффекта, оба полностью в коде мода:
 *
 *  - замедление через AttributeModifier на MOVEMENT_SPEED (мультипликативный модификатор,
 *    снимается/переставляется каждый тик под текущий уровень - не оставляет "залипших"
 *    модификаторов, если игрок разлогинится в зоне);
 *  - периодический прямой урон на максимальном уровне проклятия (не через MobEffect).
 *
 * Точка расширения: добавляй новые ветки в applyLevelEffects() под конкретный CurseLevel -
 * звук, спец-события и т.д. Визуальная часть проклятия (виньетка) полностью на клиенте и
 * читает только уровень, который сюда же синхронизируется через DeathZoneSyncPacket.
 */
public final class CurseManager {

    private static final ResourceLocation SLOW_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "temple_curse_slowness");

    private static final Map<UUID, PlayerCurseState> STATES = new ConcurrentHashMap<>();

    private CurseManager() {
    }

    public static PlayerCurseState getOrCreate(UUID playerId) {
        return STATES.computeIfAbsent(playerId, id -> new PlayerCurseState());
    }

    // Модификатор скорости - transient (не персистится в NBT сущности), поэтому отдельно
    // "отвязывать" его от игрока при выходе не требуется - он живёт только в рантайме и
    // пропадает вместе с LivingEntity. Здесь только чистим карту состояния мода.
    public static void remove(UUID playerId) {
        STATES.remove(playerId);
    }

    /** Считает новый уровень проклятия и применяет эффекты. Вызывается раз в тик из DeathZoneManager. */
    public static CurseLevel tick(ServerPlayer player, boolean inZone, int currentTick) {
        PlayerCurseState state = getOrCreate(player.getUUID());

        // ДОБАВЛЕНО (новый предмет - Осколок Проклятого Алтаря): пассивный эффект просто от
        // ношения предмета в руке - проклятие копится на 25% медленнее. См.
        // SylvariaCursedShardItem - предмет "оттягивает" часть проклятия на себя, но не
        // отменяет его полностью (баланс: не делает алтарь безопасным, только смягчает).
        boolean holdingShard = player.getMainHandItem().is(net.sylvariamod.item.ModItems.SYLVARIA_CURSED_SHARD.get())
                || player.getOffhandItem().is(net.sylvariamod.item.ModItems.SYLVARIA_CURSED_SHARD.get());
        float accumulationRate = holdingShard ? 0.75F : 1.0F;

        state.tick(inZone, accumulationRate);
        CurseLevel level = state.getLevel();
        applyLevelEffects(player, state, level, currentTick);
        return level;
    }

    private static void applyLevelEffects(ServerPlayer player, PlayerCurseState state, CurseLevel level, int currentTick) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(SLOW_MODIFIER_ID);
            if (level.strength > 0.0F) {
                // До -60% скорости на максимуме проклятия - масштабируется от CurseLevel.strength,
                // а не завязано на конкретный ванильный эффект замедления.
                double amount = -0.6D * level.strength;
                speed.addTransientModifier(new AttributeModifier(
                        SLOW_MODIFIER_ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }

        if (level.isMax() && state.consumePulse(currentTick, 40)) {
            // Прямой урон, минуя MobEffect'ы - на максимальном проклятии храм "давит" каждые
            // 2 секунды. Урон скромный (не должен убивать мгновенно, в отличие от животных).
            player.hurt(player.damageSources().magic(), 1.0F);
        }
    }
}
