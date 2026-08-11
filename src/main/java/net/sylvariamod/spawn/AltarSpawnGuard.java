package net.sylvariamod.spawn;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.temple.TempleUtil;

/**
 * ИСПРАВЛЕНО по логу сборки: класс net.minecraftforge.event.entity.living.LivingSpawnEvent в
 * этой сборке Forge 52.1.14 не существует (компилятор явно сказал: "cannot find symbol", хотя
 * сам пакет net.minecraftforge.event.entity.living присутствует - конкретно этого класса в
 * нём нет; похоже, спавн-события были в этой версии переименованы/перенесены). Вместо
 * гадания с новым именем спавн-события использован заведомо стабильный, много лет
 * существующий EntityJoinLevelEvent (пакет net.minecraftforge.event.entity - ещё выше и
 * стабильнее по иерархии, чем ".living").
 *
 * EntityJoinLevelEvent срабатывает для ЛЮБОЙ причины появления сущности в мире, поэтому
 * критично отличать "мир заново загрузил уже существующего моба из чанка" (это НЕ должно
 * отменяться) от "мир только что заспавнил нового моба" (это и должно блокироваться у
 * алтаря). Для этого используется event.loadedFromDisk() - false означает "сущность создана
 * только что", true - "чанк подгрузил её из сохранения".
 *
 * ИСПРАВЛЕНО (найдено по логу зависания на этапе "Подготовка области возрождения"): этот
 * хендлер вызывает TempleUtil.findNearestAltar на каждое появление моба, включая момент
 * генерации спавн-зоны мира - см. фикс защиты от незагруженных чанков непосредственно в
 * TempleUtil.findNearestAltar (единая точка, покрывает и этот вызов, и вызов из
 * DeathZoneManager).
 */
public class AltarSpawnGuard {

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (event.loadedFromDisk()) return; // не наш случай - это не новый спавн

        Entity entity = event.getEntity();
        if (!(entity instanceof Monster) && !(entity instanceof Animal)) return;

        BlockPos pos = entity.blockPosition();
        BlockPos altar = TempleUtil.findNearestAltar(event.getLevel(), pos);
        if (altar == null) return;

        double dist = TempleUtil.distanceTo(altar, entity.getX(), entity.getY(), entity.getZ());
        if (dist <= TempleUtil.NO_SPAWN_RADIUS) {
            event.setCanceled(true);
        }
    }
}
