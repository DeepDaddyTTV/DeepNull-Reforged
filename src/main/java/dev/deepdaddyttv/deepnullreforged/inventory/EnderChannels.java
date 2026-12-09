package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import dev.deepdaddyttv.deepnullreforged.platform.Constants;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side storage for Ender Upgrade channels (main line). A channel holds the shared items or fluids for every
 * Null whose Ender card points at it, so the contents travel with the card instead of living inside any one Null.
 */
public final class EnderChannels extends SavedData {
    public static final String DATA_NAME = DeepNullReforged.MODID + "_ender_channels";
    private static final String CHANNELS_TAG = "Channels";
    private static final String ID_TAG = "Id";
    private static final String FLUID_ONLY_TAG = "FluidOnly";
    private static final String TIER_TAG = "Tier";
    private static final String STORAGE_TAG = "Storage";
    private static final String ORIGIN_DIMENSION_TAG = "OriginDimension";
    private static final String ORIGIN_POS_TAG = "OriginPos";

    @Nullable
    private static MinecraftServer server;
    @Nullable
    private static EnderChannels testStore;
    private static boolean hooked;

    private final Map<UUID, Channel> channels = new HashMap<UUID, Channel>();

    public EnderChannels() {
        super(DATA_NAME);
    }

    /** Tracks the running server so channels can be found from item code. */
    public static synchronized void register() {
        if (hooked) return;
        hooked = true;
        ServerLifecycleEvents.SERVER_STARTING.register(started -> server = started);
        ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> server = null);
    }

    /** The channel store, or null off the server thread or with no server running. */
    @Nullable
    public static EnderChannels get() {
        if (testStore != null) return testStore;
        MinecraftServer current = server;
        if (current == null || !current.isSameThread()) return null;
        return current.overworld().getDataStorage().computeIfAbsent(EnderChannels::new, DATA_NAME);
    }

    @Nullable
    public static MinecraftServer server() {
        return server;
    }

    /** For regression checks without a server: a store that lives in memory. Pass null to go back. */
    public static void useForTests(@Nullable EnderChannels store) {
        testStore = store;
    }

    @Nullable
    public Channel channel(@Nullable UUID id) {
        return id == null ? null : channels.get(id);
    }

    public Channel create(boolean fluidOnly, DeepNullTier tier, @Nullable ResourceKey<Level> originDimension, @Nullable BlockPos originPos) {
        UUID id = UUID.randomUUID();
        while (channels.containsKey(id)) id = UUID.randomUUID();
        Channel channel = new Channel(id, fluidOnly, tier, new CompoundTag(), originDimension, originPos);
        channels.put(id, channel);
        setDirty();
        return channel;
    }

    /** Deletes a channel. Unlink does this, and so does relinking a card whose old channel holds nothing. */
    public void remove(UUID id) {
        if (channels.remove(id) != null) setDirty();
    }

    public int size() {
        return channels.size();
    }

    @Override
    public void load(CompoundTag tag) {
        channels.clear();
        ListTag list = tag.getList(CHANNELS_TAG, Constants.NBT.TAG_COMPOUND);
        for (int index = 0; index < list.size(); index++) {
            CompoundTag entry = list.getCompound(index);
            UUID id = parseUuid(entry.getString(ID_TAG));
            if (id == null) continue;
            ResourceKey<Level> originDimension = null;
            BlockPos originPos = null;
            ResourceLocation dimensionId = ResourceLocation.tryParse(entry.getString(ORIGIN_DIMENSION_TAG));
            if (dimensionId != null && entry.contains(ORIGIN_POS_TAG)) {
                originDimension = ResourceKey.create(Registry.DIMENSION_REGISTRY, dimensionId);
                originPos = BlockPos.of(entry.getLong(ORIGIN_POS_TAG));
            }
            channels.put(id, new Channel(id, entry.getBoolean(FLUID_ONLY_TAG), DeepNullTier.byId(entry.getInt(TIER_TAG)),
                    entry.getCompound(STORAGE_TAG).copy(), originDimension, originPos));
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Channel channel : channels.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putString(ID_TAG, channel.id.toString());
            entry.putBoolean(FLUID_ONLY_TAG, channel.fluidOnly);
            entry.putInt(TIER_TAG, channel.tier.id());
            entry.put(STORAGE_TAG, channel.storage.copy());
            if (channel.originDimension != null && channel.originPos != null) {
                entry.putString(ORIGIN_DIMENSION_TAG, channel.originDimension.location().toString());
                entry.putLong(ORIGIN_POS_TAG, channel.originPos.asLong());
            }
            list.add(entry);
        }
        tag.put(CHANNELS_TAG, list);
        return tag;
    }

    @Nullable
    public static UUID parseUuid(@Nullable String value) {
        if (value == null || value.isEmpty()) return null;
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
        @Nullable
        private final ResourceKey<Level> originDimension;
        @Nullable
        private final BlockPos originPos;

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

        /**
         * The stored contents: {@code Items} for a DeepNull channel, {@code Fluids} for a DampNull one, in the same
         * layout as the Null's own storage. Callers must not change it; a new tag replaces it, so handlers can tell.
         */
        public CompoundTag storage() {
            return storage;
        }

        public void setStorage(CompoundTag storage) {
            this.storage = storage;
            setDirty();
        }

        @Nullable
        public ResourceKey<Level> originDimension() {
            return originDimension;
        }

        @Nullable
        public BlockPos originPos() {
            return originPos;
        }
    }
}
