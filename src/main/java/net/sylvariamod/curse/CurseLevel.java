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
    // УСИЛЕНО по отзыву "очень слабые проклятия" - было 0.25/0.6/1.0 с порогами 0/200/600
    // тиков (0/10/30 сек). Теперь сильнее сразу с порога и раскачивается быстрее.
    MILD(0, 0.40F),           // сразу при входе в зону
    MODERATE(100, 0.65F),     // 5 секунд непрерывно в зоне
    SEVERE(300, 1.0F);        // 15 секунд непрерывно в зоне - максимум, триггерит Кровавую луну

    public final int ticksInZoneThreshold;
    public final float strength;

    CurseLevel(int ticksInZoneThreshold, float strength) {
        this.ticksInZoneThreshold = ticksInZoneThreshold;
        this.strength = strength;
    }

    /** exposed = false: игрок вообще не под проклятием (MILD тоже имеет порог 0). */
    public static CurseLevel getLevelFor(int ticksInZone, boolean exposed) {
        CurseLevel result = NONE;
        if (!exposed) return result;
        for (CurseLevel level : values()) {
            if (level != NONE && ticksInZone >= level.ticksInZoneThreshold) {
                result = level;
            }
        }
        return result;
    }

    public boolean isMax() {
        return this == SEVERE;
    }
}
