package net.sylvariamod;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.sylvariamod.poi.ModPoiTypes;
import net.sylvariamod.block.ModBlocks;
import net.sylvariamod.item.ModItems;
import net.sylvariamod.item.ModCreativeTab;
import net.sylvariamod.network.ModNetworking;
import net.sylvariamod.particle.ModParticles;
import net.sylvariamod.spawn.AltarSpawnGuard;
import net.sylvariamod.temple.DeathZoneManager;
import net.sylvariamod.worldgen.ModFeatures;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Sylvaria — a magical forest dimension mod.
 * Reach it through an ancient stone portal grown over with glowing moss.
 */
@Mod(SylvariaMod.MODID)
public class SylvariaMod {
    public static final String MODID = "sylvaria";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public SylvariaMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModBlocks.BLOCKS.register(modEventBus);
        ModBlocks.ITEMS.register(modEventBus);
        net.sylvariamod.demon.ModSounds.SOUNDS.register(modEventBus);
        net.sylvariamod.block.entity.OrangeBlockEntities.TYPES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTab.register(modEventBus);
        ModPoiTypes.POI_TYPES.register(modEventBus);
        ModParticles.PARTICLE_TYPES.register(modEventBus);
        ModFeatures.FEATURES.register(modEventBus);

        // ИСПРАВЛЕНО по логу сборки: новый Forge payload API (RegisterPayloadHandlersEvent и
        // т.д.) в этой сборке Forge 52.1.14 не существует - используется классический
        // SimpleChannel, регистрируемый явно здесь же, а не через отдельное событие шины.
        ModNetworking.register();

        // ПЕРЕРАБОТАНО (аудит алтаря/смертельной зоны): TempleZoneServerHandler заменён на
        // DeathZoneManager - единственный источник истины по зоне храма, проклятию и условию
        // кровавой луны, рассылающий состояние клиенту через сеть (см. network/ModNetworking).
        // Регистрация по-прежнему явная (см. историю правок про ненадёжность
        // @Mod.EventBusSubscriber в этой сборке для похожего кейса с частицами).
        MinecraftForge.EVENT_BUS.register(DeathZoneManager.class);

        // Запрет ванильного естественного спавна мобов в радиусе алтаря (см. AltarSpawnGuard) -
        // раньше такой проверки не существовало вовсе, поэтому мобы спавнились прямо у алтаря.
        MinecraftForge.EVENT_BUS.register(AltarSpawnGuard.class);
        MinecraftForge.EVENT_BUS.register(net.sylvariamod.item.GearBonus.class);
        MinecraftForge.EVENT_BUS.register(net.sylvariamod.demon.DemonForm.class);
        MinecraftForge.EVENT_BUS.register(net.sylvariamod.item.RoyalOrangeBonus.class);

        // Собственная механика "Проклятой метки" Осколка Алтаря (см. CurseMarkManager) -
        // НЕ ванильные MobEffect'ы, отдельный модификатор урона через LivingHurtEvent.
        MinecraftForge.EVENT_BUS.register(net.sylvariamod.item.CurseMarkManager.class);

        // Маркер версии для диагностики по логам - если в latest.log НЕТ этой строки с этим
        // номером, значит собранный jar не содержит актуальные правки (например, фикс
        // зависания на "Подготовка области возрождения" в TempleUtil.findNearestAltar) - и
        // проблему нужно искать не в новом баге, а в том, что старый код всё ещё в сборке.
        LOGGER.info("Sylvaria mod initializing - the forest awakens [1.1.0]");
    }
}
