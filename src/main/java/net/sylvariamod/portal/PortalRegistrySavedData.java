package net.sylvariamod.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

/** Все известные порталы измерения (и построенные игроком, и автоматические). */
public class PortalRegistrySavedData extends SavedData {

    private static final String DATA_NAME = "sylvaria_portal_registry";

    /** pos - нижний левый блок ПРОЁМА (не рамки). */
    public record Entry(BlockPos pos, Direction.Axis axis, int width, int height) {
    }

    private final List<Entry> portals = new ArrayList<>();

    public static PortalRegistrySavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(PortalRegistrySavedData::new, PortalRegistrySavedData::load, null),
                DATA_NAME);
    }

    public List<Entry> portals() {
        return List.copyOf(portals);
    }

    public void add(BlockPos pos, Direction.Axis axis, int width, int height) {
        Entry entry = new Entry(pos.immutable(), axis, width, height);
        if (!portals.contains(entry)) {
            portals.removeIf(e -> e.pos().equals(entry.pos()));
            portals.add(entry);
            setDirty();
        }
    }

    public void remove(Entry entry) {
        if (portals.remove(entry)) {
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Entry e : portals) {
            CompoundTag t = new CompoundTag();
            t.putLong("pos", e.pos().asLong());
            t.putBoolean("x", e.axis() == Direction.Axis.X);
            t.putInt("width", e.width());
            t.putInt("height", e.height());
            list.add(t);
        }
        tag.put("portals", list);
        return tag;
    }

    public static PortalRegistrySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        PortalRegistrySavedData data = new PortalRegistrySavedData();
        // записи формата версии 1.0 (только позиция)
        for (long packed : tag.getLongArray("anchors")) {
            data.portals.add(new Entry(BlockPos.of(packed), Direction.Axis.X, 2, 3));
        }
        ListTag list = tag.getList("portals", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            data.portals.add(new Entry(BlockPos.of(t.getLong("pos")),
                    t.getBoolean("x") ? Direction.Axis.X : Direction.Axis.Z, t.getInt("width"), t.getInt("height")));
        }
        return data;
    }
}
