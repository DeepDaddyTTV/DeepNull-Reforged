package dev.deepdaddyttv.deepnullreforged.controller;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Every Docking Station the server has seen, by dimension. A Null Controller with the Controller Ender upgrade has
 * no range, so its scan reads this list instead of walking chunks. Docks join when they load or are placed and leave
 * when broken; a stale entry is dropped the next time a scan finds no dock there.
 */
public final class DockRegistry extends SavedData {
    private static final String DIMENSIONS_TAG = "Dimensions";

    public static final SavedDataType<DockRegistry> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(DeepNullReforged.MODID, "dock_registry"),
            DockRegistry::new,
            CompoundTag.CODEC.xmap(DockRegistry::load, DockRegistry::save),
            null
    );

    private final Map<ResourceKey<Level>, Set<Long>> docks = new HashMap<>();

    public DockRegistry() {
    }

    public static DockRegistry get(ServerLevel anyLevel) {
        return anyLevel.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static void add(ServerLevel level, BlockPos pos) {
        DockRegistry registry = get(level);
        if (registry.docks.computeIfAbsent(level.dimension(), key -> new LinkedHashSet<>()).add(pos.asLong())) {
            registry.setDirty();
        }
    }

    public static void remove(ServerLevel level, BlockPos pos) {
        get(level).forget(GlobalPos.of(level.dimension(), pos));
    }

    public void forget(GlobalPos dock) {
        Set<Long> set = docks.get(dock.dimension());
        if (set != null && set.remove(dock.pos().asLong())) {
            setDirty();
        }
    }

    public List<GlobalPos> all() {
        List<GlobalPos> list = new ArrayList<>();
        docks.forEach((dimension, set) -> set.forEach(pos -> list.add(GlobalPos.of(dimension, BlockPos.of(pos)))));
        return list;
    }

    private static DockRegistry load(CompoundTag tag) {
        DockRegistry registry = new DockRegistry();
        for (Tag entry : tag.getListOrEmpty(DIMENSIONS_TAG)) {
            if (!(entry instanceof CompoundTag dimension)) {
                continue;
            }
            Identifier id = Identifier.tryParse(dimension.getStringOr("Id", ""));
            if (id == null) {
                continue;
            }
            Set<Long> set = new LinkedHashSet<>();
            dimension.getLongArray("Docks").ifPresent(array -> { for (long pos : array) set.add(pos); });
            registry.docks.put(ResourceKey.create(Registries.DIMENSION, id), set);
        }
        return registry;
    }

    private CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        docks.forEach((dimension, set) -> {
            if (set.isEmpty()) {
                return;
            }
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", dimension.identifier().toString());
            entry.put("Docks", new LongArrayTag(set.stream().mapToLong(Long::longValue).toArray()));
            list.add(entry);
        });
        tag.put(DIMENSIONS_TAG, list);
        return tag;
    }
}
