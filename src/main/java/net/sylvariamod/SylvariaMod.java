package net.sylvariamod;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.sylvariamod.block.ModBlockEntities;
import net.sylvariamod.block.ModBlocks;
import net.sylvariamod.particle.ModParticles;
import net.sylvariamod.temple.TempleZoneServerHandler;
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
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModParticles.PARTICLE_TYPES.register(modEventBus);
        ModFeatures.FEATURES.register(modEventBus);

        // ИСПРАВЛЕНО (10.08.2026): TempleZoneServerHandler (убийство животных у алтаря,
        // эффекты Darkness/Weakness на игрока) содержал явный комментарий "регистрируется из
        // SylvariaMod", но по факту нигде не регистрировался - ни здесь, ни через
        // @Mod.EventBusSubscriber на классе (там его тоже нет). Из-за этого onServerTick
        // никогда не подписывался на шину и вся серверная логика зоны храма молча не работала:
        // животные не умирали, эффекты не накладывались - при этом клиентский туман работал
        // независимо (TempleZoneClientHandler регистрируется отдельно, в ClientSetup), из-за
        // чего баг был незаметен по логам (нет ни ошибки, ни исключения - просто событие не
        // долетало ни до одного метода).
        MinecraftForge.EVENT_BUS.register(TempleZoneServerHandler.class);

        LOGGER.info("Sylvaria mod initializing - the forest awakens");
    }
}
