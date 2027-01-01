package net.sylvariamod.prison;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.block.SylvariaSealBlock;
import net.sylvariamod.demon.ModSounds;

/** Постройка темницы по требованию, печати и отметки о прохождении. */
public final class PrisonManager {

    public static final ResourceKey<Level> PRISON = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "prison"));

    /** Увеличивать при изменении планировки: темница перестроится в существующих мирах. */
    private static final int LAYOUT_VERSION = 1;
    private static final String CLEARED = "sylvaria_prison_cleared";
    private static final String ENTRY = "sylvaria_prison_entry";

    private PrisonManager() {
    }

    public static void ensureBuilt(ServerLevel level) {
        Data data = level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(Data::new, Data::load, null), "sylvaria_prison");
        if (data.version == LAYOUT_VERSION) return;
        if (data.version != 0) {   // старую планировку сначала стираем
            for (BlockPos pos : BlockPos.betweenClosed(PrisonBuilder.ORIGIN.offset(-22, -2, -3),
                    PrisonBuilder.ORIGIN.offset(22, 27, 84))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        PrisonBuilder.build(level);
        data.version = LAYOUT_VERSION;
        data.setDirty();
    }

    // ------------------------------------------------------------ память игрока (переживает смерть)

    private static CompoundTag persisted(Player player) {
        CompoundTag root = player.getPersistentData();
        CompoundTag tag = root.getCompound(Player.PERSISTED_NBT_TAG);
        root.put(Player.PERSISTED_NBT_TAG, tag);
        return tag;
    }

    public static boolean isCleared(Player player) {
        return persisted(player).getBoolean(CLEARED);
    }

    public static void setCleared(Player player) {
        persisted(player).putBoolean(CLEARED, true);
    }

    /** Где игрок вошёл в портал: туда его и вернут, и рядом построят портал в Сильварии. */
    public static void rememberEntry(Player player, BlockPos pos) {
        persisted(player).putLong(ENTRY, pos.asLong());
    }

    public static BlockPos entry(Player player, BlockPos fallback) {
        CompoundTag tag = persisted(player);
        return tag.contains(ENTRY) ? BlockPos.of(tag.getLong(ENTRY)) : fallback;
    }

    // ------------------------------------------------------------ печати

    public static void useSeal(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        if (!level.dimension().equals(PRISON)) return;
        if (state.getValue(SylvariaSealBlock.ACTIVE)) {
            player.displayClientMessage(Component.translatable("prison.sylvaria.sealed"), true);
            return;
        }
        level.setBlock(pos, state.setValue(SylvariaSealBlock.ACTIVE, true), 3);
        level.playSound(null, pos, ModSounds.SPIKES.get(), SoundSource.BLOCKS, 1.0F, 0.6F);
        for (BlockPos seal : PrisonBuilder.SEALS) {
            BlockState other = level.getBlockState(seal);
            if (other.hasProperty(SylvariaSealBlock.ACTIVE) && !other.getValue(SylvariaSealBlock.ACTIVE)) {
                player.displayClientMessage(Component.translatable("prison.sylvaria.seal"), true);
                return;
            }
        }
        PrisonBuilder.openGate(level);
        level.playSound(null, PrisonBuilder.ORIGIN.offset(0, 3, 76), ModSounds.TRANSFORM.get(), SoundSource.BLOCKS, 3.0F, 0.7F);
        for (ServerPlayer everyone : level.players()) {
            everyone.displayClientMessage(Component.translatable("prison.sylvaria.open"), false);
        }
    }

    private static final class Data extends SavedData {
        private int version;

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data data = new Data();
            data.version = tag.getInt("version");
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("version", version);
            return tag;
        }
    }
}
