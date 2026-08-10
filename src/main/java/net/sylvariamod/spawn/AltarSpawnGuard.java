package net.sylvariamod.spawn;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.temple.TempleUtil;

/**
 * Запрещает ванильный ЕСТЕСТВЕННЫЙ спавн мобов рядом с алтарём (см. аудит: причина была не
 * в баге, а в отсутствии этой проверки вообще - список spawners в sylvaria_forest.json не
 * знает о позиции алтаря). Только MobSpawnType.NATURAL - спавнеры, яйца спавна, команды и
 * другой мод-контент рядом с алтарём по-прежнему работают, если это когда-нибудь понадобится
 * (например, собственные "специальные события" алтаря из будущих задач).
 *
 * ПРИМЕЧАНИЕ ПО СОВМЕСТИМОСТИ: LivingSpawnEvent.CheckSpawn - давно существующий, стабильный
 * API Forge. Если в вашей конкретной сборке Forge 52.1.14 класс окажется недоступен/другим
 * (Forge время от времени переносит спавн-события между LivingSpawnEvent/MobSpawnEvent),
 * замените обработчик на MobSpawnEvent.FinalizeSpawn с той же проверкой radius/altar -
 * остальная логика (TempleUtil.findNearestAltar + NO_SPAWN_RADIUS) не меняется.
 */
public class AltarSpawnGuard {

    @SubscribeEvent
    public static void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL) return;
        if (event.getLevel().isClientSide()) return;

        BlockPos pos = event.getEntity().blockPosition();
        BlockPos altar = TempleUtil.findNearestAltar(event.getLevel(), pos);
        if (altar == null) return;

        double dist = TempleUtil.distanceTo(altar, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        if (dist <= TempleUtil.NO_SPAWN_RADIUS) {
            event.setResult(Event.Result.DENY);
        }
    }
}
