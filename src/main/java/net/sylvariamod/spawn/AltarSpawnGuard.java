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
 * ИСПРАВЛЕНО (найдено по логу зависания на этапе "Подготовка области возрождения") - ПЕРВАЯ
 * попытка: защита от незагруженных чанков в TempleUtil.findNearestAltar. Она устранила риск
 * дедлока, но не устранила сам хендлер зависания - следующий лог показал зависание РОВНО в
 * той же точке. Причина оказалась глубже: этот хендлер висит на EntityJoinLevelEvent БЕЗ
 * фильтра по измерению, а значит запускает брутфорс-скан куба 25x25x25 блоков
 * (TempleUtil.findNearestAltar) на КАЖДЫЙ спавн моба ВО ВСЕХ измерениях, включая обычный
 * оверворлд, где алтарей Sylvaria физически быть не может. Во время "Подготовки области
 * возрождения" оверворлда естественным образом спавнятся десятки/сотни мобов - и на каждый
 * запускался этот дорогой скан впустую. Это не дедлок, а катастрофически медленная работа,
 * которая выглядит как зависание (может тянуться минутами, если вообще завершится).
 *
 * ИСПРАВЛЕНО (третья попытка - найдено после подтверждения: CPU почти простаивает во время
 * зависания на сохранении, и проблема воспроизводится ТОЛЬКО после посещения измерения
 * Sylvaria, никогда в чистом оверворлде): естественный спавн мобов, который происходит КАК
 * ЧАСТЬ генерации чанка (заселение фауной новой территории), выполняется НЕ на главном
 * потоке сервера, а на одном из потоков пула генерации мира. EntityJoinLevelEvent при этом
 * всё равно срабатывает - и этот хендлер лез проверять состояние соседних чанков
 * (TempleUtil.findNearestAltar -> level.hasChunk/getBlockState) ПРЯМО С ЭТОГО потока
 * генерации. Явных synchronized/wait в моём коде нет - но такие обращения к чанкам с чужого
 * потока генерации могут упереться во внутренние (движковые, не мои) блокировки чанк-системы,
 * пока та же самая генерация ещё не завершена - в худшем случае это выглядит как тихое
 * зависание без нагрузки на CPU, ровно то, что видно в логах. Это же объясняет, почему чанки
 * дальше от портала переставали догружаться - воркер генерации мог застревать на этом.
 *
 * Фикс: работаем ТОЛЬКО если событие пришло с главного потока сервера
 * (MinecraftServer#isSameThread()). Если нет - просто ничего не делаем и выходим. Это значит,
 * что мобы, заспавненные КАК ЧАСТЬ самой генерации чанка прямо у алтаря, теоретически не
 * будут отменены (редкий краевой случай), но зато полностью убирает риск обращения к чанкам
 * с постороннего потока. Обычные "живые" спавны во время игры (не во время генерации)
 * происходят на главном потоке и по-прежнему полноценно проверяются.
 */
public class AltarSpawnGuard {

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        // ДИАГНОСТИЧЕСКИЙ РУБИЛЬНИК (см. TempleUtil.DISABLED_FOR_DEBUGGING) - выходим
        // максимально рано, ДО instanceof/isSameThread проверок, чтобы у этого хендлера
        // не осталось вообще никакой работы на время эксперимента.
        if (TempleUtil.DISABLED_FOR_DEBUGGING) return;

        if (event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel)) return;
        if (!serverLevel.getServer().isSameThread()) return; // см. комментарий класса выше
        if (event.getLevel().dimension() != net.sylvariamod.dimension.ModDimensions.SYLVARIA_LEVEL) return;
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
