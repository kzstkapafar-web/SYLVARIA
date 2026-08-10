package net.sylvariamod.curse;

/**
 * Уровни проклятия храма. Каждый уровень - это порог по времени, проведённому в зоне
 * (в тиках), плюс коэффициент "силы" 0..1, который CurseManager использует для скейлинга
 * своих собственных эффектов (не ванильных MobEffects).
 *
 * Расширение на будущее: добавить сюда новый элемент enum'а с новым порогом - вся
 * инфраструктура синхронизации/применения уже это подхватит через getLevelFor()/ordinal().
 */
public enum CurseLevel {
    NONE(0, 0.0F),
    MILD(0, 0.25F),          // сразу при входе в зону
    MODERATE(200, 0.6F),     // 10 секунд непрерывно в зоне
    SEVERE(600, 1.0F);       // 30 секунд непрерывно в зоне - максимум, триггерит Кровавую луну

    public final int ticksInZoneThreshold;
    public final float strength;

    CurseLevel(int ticksInZoneThreshold, float strength) {
        this.ticksInZoneThreshold = ticksInZoneThreshold;
        this.strength = strength;
    }

    public static CurseLevel getLevelFor(int ticksInZone) {
        CurseLevel result = NONE;
        for (CurseLevel level : values()) {
            if (level == NONE) continue;
            if (ticksInZone >= level.ticksInZoneThreshold) {
                result = level;
            }
        }
        return result;
    }

    public boolean isMax() {
        return this == SEVERE;
    }
}
