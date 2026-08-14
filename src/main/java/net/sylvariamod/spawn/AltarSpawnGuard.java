package net.sylvariamod.spawn;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.temple.TempleUtil;

/**
 * История прошлых фиксов сокращена - см. git-историю. Бисекцией (build 20/21) подтверждено,
 * что причина "чанки не грузятся в Sylvaria" - этот хендлер. Первая попытка фикса (бюджет
 * сканирований на тик, build 22) ОКАЗАЛАСЬ НЕДОСТАТОЧНОЙ - по факту от пользователя проблема
 * повторилась и на build 22. Значит дело не только в количестве сканирований за тик, а в
 * самой природе того, ЧТО мы сканируем.
 *
 * ВТОРАЯ, более точная попытка: у Mob (родитель и Monster, и Animal) есть метод
 * getSpawnType(), который сообщает ПРИЧИНУ спавна - в том числе MobSpawnType.CHUNK_GENERATION
 * для мобов, которых генератор чанков подсаживает как часть заселения новой территории (это
 * буквально ЧАСТЬ работы генератора чанков, происходящая массово и напрямую конкурирующая с
 * ним за один и тот же поток). Такие спавны теперь пропускаются ПОЛНОСТЬЮ - без сканирования
 * и без траты бюджета - это устраняет саму причину нагрузки, а не просто ограничивает её
 * сверху. Обычные игровые спавны (MobSpawnType.NATURAL и другие, происходящие во время
 * обычной игры, а не во время генерации новой территории) по-прежнему полноценно проверяются
 * и по-прежнему защищены бюджетом на тик, как дополнительная подстраховка.
 */
public class AltarSpawnGuard {

    private static final int MAX_SCANS_PER_TICK = 2;

    private static int scansThisTick = 0;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        scansThisTick = 0;
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel)) return;
        if (!serverLevel.getServer().isSameThread()) return;
        if (event.getLevel().dimension() != net.sylvariamod.dimension.ModDimensions.SYLVARIA_LEVEL) return;
        if (event.loadedFromDisk()) return; // не наш случай - это не новый спавн

        Entity entity = event.getEntity();
        if (!(entity instanceof Monster) && !(entity instanceof Animal)) return;

        // ГЛАВНЫЙ ФИКС ЭТОГО РАУНДА: мобы, заспавненные КАК ЧАСТЬ генерации чанка, вообще не
        // проверяются - ни сканирования, ни траты бюджета. Именно они дают взрывной всплеск
        // при исследовании новой территории.
        if (entity instanceof Mob mob && mob.getSpawnType() == MobSpawnType.CHUNK_GENERATION) {
            return;
        }

        if (scansThisTick >= MAX_SCANS_PER_TICK) {
            return; // бюджет этого тика исчерпан - подстраховка для обычных игровых спавнов
        }
        scansThisTick++;

        BlockPos pos = entity.blockPosition();
        BlockPos altar = TempleUtil.findNearestAltar(serverLevel, pos);
        if (altar == null) return;

        double dist = TempleUtil.distanceTo(altar, entity.getX(), entity.getY(), entity.getZ());
        if (dist <= TempleUtil.NO_SPAWN_RADIUS) {
            event.setCanceled(true);
        }
    }
}
