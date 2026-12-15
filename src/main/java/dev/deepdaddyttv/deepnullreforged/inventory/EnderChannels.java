package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import dev.deepdaddyttv.deepnullreforged.compat.server.ServerLifecycleHooks;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side storage for Ender Upgrade channels. A channel holds the shared items, fluids and
 * chemicals for every Null whose Ender card points at it, so the contents travel with the card
 * instead of living inside any one Null.
 */
public final class EnderChannels extends SavedData {
    private static final String CHANNELS_TAG = "Channels";
    private static final String LEGACY_DOCKS_TAG = "LegacyDocks";
    private static final String ID_TAG = "Id";
    private static final String FLUID_ONLY_TAG = "FluidOnly";
    private static final String TIER_TAG = "Tier";
    private static final String STORAGE_TAG = "Storage";
    private static final String ORIGIN_DIMENSION_TAG = "OriginDimension";
    private static final String ORIGIN_POS_TAG = "OriginPos";
    private static final String DOCK_TAG = "Dock";

    public static final SavedDataType<EnderChannels> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(DeepNullReforged.MODID, "ender_channels"),
            EnderChannels::new,
            CompoundTag.CODEC.xmap(EnderChannels::load, EnderChannels::save),
            // Channel data is mod-owned and has no vanilla data-fixer type.
            null
    );

    private final Map<UUID, Channel> channels = new HashMap<>();
    private final Map<String, UUID> legacyDocks = new HashMap<>();

    public EnderChannels() {
    }

    /** The channel store, or null off the server thread or with no server running. */
    public static @Nullable EnderChannels get() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !server.isSameThread()) {
            return null;
        }
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public @Nullable Channel channel(@Nullable UUID id) {
        return id == null ? null : channels.get(id);
    }

    public Channel create(boolean fluidOnly, DeepNullTier tier, @Nullable ResourceKey<Level> originDimension, @Nullable BlockPos originPos) {
        UUID id = UUID.randomUUID();
        while (channels.containsKey(id)) {
            id = UUID.randomUUID();
        }
        Channel channel = new Channel(id, fluidOnly, tier, new CompoundTag(), originDimension, originPos);
        channels.put(id, channel);
        setDirty();
        return channel;
    }

    /** Deletes a channel. Only Unlink does this; a channel voided by reusing a card is kept. */
    public void remove(UUID id) {
        if (channels.remove(id) != null) {
            legacyDocks.values().removeIf(id::equals);
            setDirty();
        }
    }

    /** The channel an old dock-position link was converted to, so every old card on that dock shares it. */
    public @Nullable UUID legacyChannel(ResourceKey<Level> dimension, BlockPos pos) {
        UUID id = legacyDocks.get(dockKey(dimension, pos));
        return id != null && channels.containsKey(id) ? id : null;
    }

    public void rememberLegacyChannel(ResourceKey<Level> dimension, BlockPos pos, UUID id) {
        legacyDocks.put(dockKey(dimension, pos), id);
        setDirty();
    }

    public int size() {
        return channels.size();
    }

    private static String dockKey(ResourceKey<Level> dimension, BlockPos pos) {
        return dimension.identifier() + "|" + pos.asLong();
    }

    private static EnderChannels load(CompoundTag tag) {
        EnderChannels data = new EnderChannels();
        ListTag list = tag.getListOrEmpty(CHANNELS_TAG);
        for (int index = 0; index < list.size(); index++) {
            CompoundTag entry = list.getCompoundOrEmpty(index);
            UUID id = parseUuid(entry.getStringOr(ID_TAG, ""));
            if (id == null) {
                continue;
            }
            ResourceKey<Level> originDimension = null;
            BlockPos originPos = null;
            Identifier dimensionId = Identifier.tryParse(entry.getStringOr(ORIGIN_DIMENSION_TAG, ""));
            if (dimensionId != null && entry.contains(ORIGIN_POS_TAG)) {
                originDimension = ResourceKey.create(Registries.DIMENSION, dimensionId);
                originPos = BlockPos.of(entry.getLongOr(ORIGIN_POS_TAG, 0L));
            }
            data.channels.put(id, data.new Channel(
                    id,
                    entry.getBooleanOr(FLUID_ONLY_TAG, false),
                    DeepNullTier.byId(entry.getIntOr(TIER_TAG, 0)),
                    entry.getCompoundOrEmpty(STORAGE_TAG).copy(),
                    originDimension,
                    originPos
            ));
        }
        ListTag docks = tag.getListOrEmpty(LEGACY_DOCKS_TAG);
        for (int index = 0; index < docks.size(); index++) {
            CompoundTag entry = docks.getCompoundOrEmpty(index);
            UUID id = parseUuid(entry.getStringOr(ID_TAG, ""));
            String dock = entry.getStringOr(DOCK_TAG, "");
            if (id != null && !dock.isEmpty()) {
                data.legacyDocks.put(dock, id);
            }
        }
        return data;
    }

    private CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Channel channel : channels.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putString(ID_TAG, channel.id().toString());
            entry.putBoolean(FLUID_ONLY_TAG, channel.fluidOnly());
            entry.putInt(TIER_TAG, channel.tier().ordinalId());
            entry.put(STORAGE_TAG, channel.storage.copy());
            if (channel.originDimension != null && channel.originPos != null) {
                entry.putString(ORIGIN_DIMENSION_TAG, channel.originDimension.identifier().toString());
                entry.putLong(ORIGIN_POS_TAG, channel.originPos.asLong());
            }
            list.add(entry);
        }
        tag.put(CHANNELS_TAG, list);
        ListTag docks = new ListTag();
        legacyDocks.forEach((dock, id) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString(DOCK_TAG, dock);
            entry.putString(ID_TAG, id.toString());
            docks.add(entry);
        });
        tag.put(LEGACY_DOCKS_TAG, docks);
        return tag;
    }

    public static @Nullable UUID parseUuidPublic(String value) {
        return parseUuid(value);
    }

    static @Nullable UUID parseUuid(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public final class Channel {
        private final UUID id;
        private final boolean fluidOnly;
        private final DeepNullTier tier;
        private CompoundTag storage;
        private @Nullable ResourceKey<Level> originDimension;
        private @Nullable BlockPos originPos;
        private final SnapshotParticipant<CompoundTag> journal = new SnapshotParticipant<>() {
            @Override
            protected CompoundTag createSnapshot() {
                return storage.copy();
            }

            @Override
            protected void readSnapshot(CompoundTag snapshot) {
                storage = snapshot;
            }

            @Override
            protected void onFinalCommit() {
                setDirty();
            }
        };

        private Channel(UUID id, boolean fluidOnly, DeepNullTier tier, CompoundTag storage,
                        @Nullable ResourceKey<Level> originDimension, @Nullable BlockPos originPos) {
            this.id = id;
            this.fluidOnly = fluidOnly;
            this.tier = tier;
            this.storage = storage;
            this.originDimension = originDimension;
            this.originPos = originPos;
        }

        public UUID id() {
            return id;
        }

        public boolean fluidOnly() {
            return fluidOnly;
        }

        public DeepNullTier tier() {
            return tier;
        }

        public boolean matches(DeepNullTier tier, boolean fluidOnly) {
            return this.tier == tier && this.fluidOnly == fluidOnly;
        }

        /** The stored contents in the same layout as a Null's own storage root. Callers must not mutate it. */
        public CompoundTag storage() {
            return storage;
        }

        public void setStorage(CompoundTag storage) {
            this.storage = storage;
            setDirty();
        }

        public @Nullable ResourceKey<Level> originDimension() {
            return originDimension;
        }

        public @Nullable BlockPos originPos() {
            return originPos;
        }

        public void snapshot(TransactionContext tx) {
            journal.updateSnapshots(tx);
        }
    }
}
