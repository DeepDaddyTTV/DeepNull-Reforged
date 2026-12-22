package dev.deepdaddyttv.deepnullreforged.recovery;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class NullSnapshotSavedData extends SavedData {
    private static final String DATA_NAME = DeepNullReforged.MODID + "_null_snapshots";
    private static final String ENTRIES_TAG = "Entries";
    private static final String INSTANCE_ID_TAG = "InstanceId";
    private static final String SNAPSHOTS_TAG = "Snapshots";
    private static final String TYPE_TAG = "Type";
    private static final String GAME_TIME_TAG = "GameTime";
    private static final String PAYLOAD_TAG = "Payload";
    private static final int MAX_HISTORY = 5;

    private final Map<UUID, List<Entry>> snapshots = new LinkedHashMap<>();

    public static NullSnapshotSavedData get(ServerLevel level) {
        ServerLevel storageLevel = level.getServer().overworld();
        return storageLevel.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(
                        NullSnapshotSavedData::new,
                        NullSnapshotSavedData::load,
                        DataFixTypes.LEVEL
                ),
                DATA_NAME
        );
    }

    private static NullSnapshotSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        NullSnapshotSavedData data = new NullSnapshotSavedData();
        if (!tag.contains(ENTRIES_TAG, Tag.TAG_LIST)) {
            return data;
        }
        ListTag entries = tag.getList(ENTRIES_TAG, Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entryTag = entries.getCompound(i);
            if (!entryTag.hasUUID(INSTANCE_ID_TAG) || !entryTag.contains(SNAPSHOTS_TAG, Tag.TAG_LIST)) {
                continue;
            }
            UUID instanceId = entryTag.getUUID(INSTANCE_ID_TAG);
            ListTag snapshotList = entryTag.getList(SNAPSHOTS_TAG, Tag.TAG_COMPOUND);
            List<Entry> loadedEntries = new ArrayList<>(snapshotList.size());
            for (int snapshotIndex = 0; snapshotIndex < snapshotList.size(); snapshotIndex++) {
                CompoundTag snapshotTag = snapshotList.getCompound(snapshotIndex);
                NullSnapshotType type = parseType(snapshotTag.getString(TYPE_TAG));
                if (type == null || !snapshotTag.contains(PAYLOAD_TAG, Tag.TAG_COMPOUND)) {
                    continue;
                }
                loadedEntries.add(new Entry(type, snapshotTag.getLong(GAME_TIME_TAG), snapshotTag.getCompound(PAYLOAD_TAG).copy()));
            }
            if (!loadedEntries.isEmpty()) {
                data.snapshots.put(instanceId, List.copyOf(loadedEntries.subList(0, Math.min(MAX_HISTORY, loadedEntries.size()))));
            }
        }
        return data;
    }

    public SnapshotResult store(UUID instanceId, NullSnapshotType type, CompoundTag payload, long gameTime) {
        if (instanceId == null || type == null || payload == null) {
            return SnapshotResult.skipped(0);
        }
        List<Entry> current = new ArrayList<>(snapshots.getOrDefault(instanceId, List.of()));
        if (!current.isEmpty()) {
            Entry latest = current.get(0);
            if (latest.type() == type && latest.payload().equals(payload)) {
                return SnapshotResult.skipped(current.size());
            }
        }
        current.removeIf(entry -> entry.type() != type);
        current.add(0, new Entry(type, gameTime, payload.copy()));
        while (current.size() > MAX_HISTORY) {
            current.remove(current.size() - 1);
        }
        snapshots.put(instanceId, List.copyOf(current));
        setDirty();
        return SnapshotResult.stored(current.size());
    }

    public List<Entry> snapshots(UUID instanceId) {
        return snapshots.getOrDefault(instanceId, List.of());
    }

    public Optional<Entry> latest(UUID instanceId) {
        List<Entry> entries = snapshots(instanceId);
        return entries.isEmpty() ? Optional.empty() : Optional.of(entries.get(0));
    }

    public Optional<Entry> previous(UUID instanceId) {
        List<Entry> entries = snapshots(instanceId);
        return entries.size() < 2 ? Optional.empty() : Optional.of(entries.get(1));
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        for (Map.Entry<UUID, List<Entry>> snapshotEntry : snapshots.entrySet()) {
            if (snapshotEntry.getValue().isEmpty()) {
                continue;
            }
            CompoundTag entryTag = new CompoundTag();
            entryTag.putUUID(INSTANCE_ID_TAG, snapshotEntry.getKey());
            ListTag snapshotList = new ListTag();
            for (Entry entry : snapshotEntry.getValue()) {
                CompoundTag snapshotTag = new CompoundTag();
                snapshotTag.putString(TYPE_TAG, entry.type().name());
                snapshotTag.putLong(GAME_TIME_TAG, entry.gameTime());
                snapshotTag.put(PAYLOAD_TAG, entry.payload().copy());
                snapshotList.add(snapshotTag);
            }
            entryTag.put(SNAPSHOTS_TAG, snapshotList);
            entries.add(entryTag);
        }
        tag.put(ENTRIES_TAG, entries);
        return tag;
    }

    private static NullSnapshotType parseType(String name) {
        try {
            return NullSnapshotType.valueOf(name);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public record Entry(NullSnapshotType type, long gameTime, CompoundTag payload) {
        public Entry {
            payload = payload == null ? new CompoundTag() : payload.copy();
        }
    }

    public record SnapshotResult(boolean stored, int historySize) {
        private static SnapshotResult stored(int historySize) {
            return new SnapshotResult(true, historySize);
        }

        private static SnapshotResult skipped(int historySize) {
            return new SnapshotResult(false, historySize);
        }
    }
}
