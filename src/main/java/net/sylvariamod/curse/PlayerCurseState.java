package net.sylvariamod.curse;

/**
 * Состояние проклятия одного игрока. Хранится в CurseManager в обычной Map&lt;UUID, ...&gt;,
 * а не через Forge Capability/persistent NBT - осознанное архитектурное упрощение для первой
 * версии: проклятие - "зональный" эффект, который и так обнуляется, стоит игроку выйти из
 * зоны, поэтому переживать перезагрузку сервера ему не нужно.
 *
 * Если в будущем понадобится персистентное проклятие (тянущееся между сессиями/смертями) -
 * это единственный класс, который нужно будет обернуть в ICapabilitySerializable и
 * прицепить через AttachCapabilitiesEvent<Entity>; вся остальная система (CurseManager,
 * DeathZoneManager, синхронизация) не изменится, потому что уже работает через геттеры этого
 * класса, а не напрямую с полями.
 */
public class PlayerCurseState {

    /**
     * ИСПРАВЛЕНО (найдено по отзыву "простоял 15+ сек, максимальный уровень так и не
     * наступил"): CurseLevel.MODERATE/SEVERE калибровались из расчёта "N игровых тиков =
     * N/20 реальных секунд" (20 тиков/сек - обычная частота сервера). Но DeathZoneManager
     * ещё в раунде оптимизации производительности стал вызывать tick() не каждый игровой
     * тик, а раз в 10 тиков (2 раза/сек) - а здесь counter всё ещё увеличивался на 1 за
     * КАЖДЫЙ ВЫЗОВ, а не за каждый реальный игровой тик. Итог: накопление шло в 10 раз
     * медленнее, чем предполагали пороги в CurseLevel - то, что должно было занимать 15
     * секунд, реально требовало 150. Теперь шаг явно равен той же частоте вызова
     * (TICKS_PER_CALL), так что пороги в CurseLevel снова означают именно то, что в них
     * написано, независимо от того, как часто вызывается tick().
     */
    private static final int TICKS_PER_CALL = 10;

    private int ticksInZone = 0;
    private CurseLevel level = CurseLevel.NONE;
    private int nextPulseTick = 0;

    public void tick(boolean inZone) {
        tick(inZone, 1.0F);
    }

    /**
     * ДОБАВЛЕНО (новый предмет - Осколок Проклятого Алтаря): accumulationRate < 1.0 замедляет
     * накопление проклятия при удержании предмета в руке (см. CurseManager.tick).
     */
    public void tick(boolean inZone, float accumulationRate) {
        if (inZone) {
            ticksInZone += (int) (TICKS_PER_CALL * accumulationRate);
        } else {
            // Проклятие спадает вдвое медленнее, чем накапливается - "постепенное ухудшение"
            // работает в обе стороны, а не обнуляется мгновенно на границе зоны.
            ticksInZone = Math.max(0, ticksInZone - TICKS_PER_CALL / 2);
        }
        level = CurseLevel.getLevelFor(ticksInZone);
    }

    public CurseLevel getLevel() {
        return level;
    }

    public int getTicksInZone() {
        return ticksInZone;
    }

    /** Раз в N тиков возвращает true - точка для будущих периодических эффектов/урона/звуков. */
    public boolean consumePulse(int currentTick, int intervalTicks) {
        if (currentTick >= nextPulseTick) {
            nextPulseTick = currentTick + intervalTicks;
            return true;
        }
        return false;
    }
}
