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

    private int ticksInZone = 0;
    private CurseLevel level = CurseLevel.NONE;
    private int nextPulseTick = 0;

    public void tick(boolean inZone) {
        if (inZone) {
            ticksInZone++;
        } else {
            // Проклятие спадает вдвое медленнее, чем накапливается - "постепенное ухудшение"
            // работает в обе стороны, а не обнуляется мгновенно на границе зоны.
            ticksInZone = Math.max(0, ticksInZone - 1);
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
