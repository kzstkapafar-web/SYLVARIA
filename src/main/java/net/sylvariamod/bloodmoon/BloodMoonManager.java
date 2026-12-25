package net.sylvariamod.bloodmoon;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Кровавая луна раньше не существовала вообще (см. аудит - была только неиспользуемая
 * текстура). Условие активации по ТЗ: "появляться только при выполнении условий смертельной
 * зоны" - здесь это означает достижение максимального уровня проклятия (CurseLevel.SEVERE)
 * хотя бы одним игроком в измерении. Состояние хранится по измерению (ResourceKey<Level>),
 * в памяти сервера - как и проклятие, это временное событие, персистить между рестартами
 * сервера смысла нет (аналогичное упрощение действует для проклятия).
 *
 * DeathZoneManager вызывает reportSevereCurse()/tick() каждый серверный тик; здесь только
 * чистая логика состояния, без сети - рассылкой пакетов занимается сам DeathZoneManager,
 * который уже итерирует игроков и знает, кому что слать.
 */
public final class BloodMoonManager {

    // Сколько тиков луна держится активной после того, как условие перестало выполняться.
    private static final int LINGER_TICKS = 20 * 60; // 1 минута

    private static final Map<ResourceKey<Level>, State> STATES = new ConcurrentHashMap<>();

    private BloodMoonManager() {
    }

    public static boolean tick(ResourceKey<Level> dimension, boolean severeCursePresent, int elapsedTicks) {
        State state = STATES.computeIfAbsent(dimension, k -> new State());

        if (severeCursePresent) {
            state.active = true;
            state.remainingLinger = LINGER_TICKS;
        } else if (state.active) {
            state.remainingLinger -= elapsedTicks;
            if (state.remainingLinger <= 0) {
                state.active = false;
            }
        }
        return state.active;
    }

    public static boolean isActive(ResourceKey<Level> dimension) {
        State state = STATES.get(dimension);
        return state != null && state.active;
    }

    public static void clear() {
        STATES.clear();
    }

    private static class State {
        boolean active = false;
        int remainingLinger = 0;
    }
}
