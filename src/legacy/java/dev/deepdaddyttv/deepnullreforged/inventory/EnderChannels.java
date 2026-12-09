package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side storage for Ender Upgrade channels (main line). A channel holds the shared items or fluids for every
 * Null whose Ender card points at it, so the contents travel with the card instead of living inside any one Null.
 */
public final class EnderChannels extends WorldSavedData {
    public static final String DATA_NAME = DeepNullReforged.MODID + "_ender_channels";
    private static final String CHANNELS_TAG = "Channels";
    private static final String ID_TAG = "Id";
    private static final String FLUID_ONLY_TAG = "FluidOnly";
    private static final String TIER_TAG = "Tier";
    private static final String STORAGE_TAG = "Storage";
    private static final String ORIGIN_DIMENSION_TAG = "OriginDimension";
    private static final String ORIGIN_POS_TAG = "OriginPos";

    @Nullable
    private static EnderChannels testStore;

    private final Map<UUID, Channel> channels = new HashMap<UUID, Channel>();

    public EnderChannels() {
        super(DATA_NAME);
    }

    /** The channel store, or null off the server thread or with no server running. */
    @Nullable
    public static EnderChannels get() {
        if (testStore != null) return testStore;
        MinecraftServer current = net.minecraftforge.fml.server.ServerLifecycleHooks.getCurrentServer();
        if (current == null || !current.isSameThread()) return null;
        return current.overworld().getDataStorage().computeIfAbsent(EnderChannels::new, DATA_NAME);
    }

    @Nullable
    public static MinecraftServer server() {
        return net.minecraftforge.fml.server.ServerLifecycleHooks.getCurrentServer();
    }

    /** For regression checks without a server: a store that lives in memory. Pass null to go back. */
    public static void useForTests(@Nullable EnderChannels store) {
        testStore = store;
    }

    @Nullable
    public Channel channel(@Nullable UUID id) {
        return id == null ? null : channels.get(id);
    }

    public Channel create(boolean fluidOnly, DeepNullTier tier, @Nullable RegistryKey<World> originDimension, @Nullable BlockPos originPos) {
        UUID id = UUID.randomUUID();
        while (channels.containsKey(id)) id = UUID.randomUUID();
        Channel channel = new Channel(id, fluidOnly, tier, new CompoundNBT(), originDimension, originPos);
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
    public void load(CompoundNBT tag) {
        channels.clear();
        ListNBT list = tag.getList(CHANNELS_TAG, Constants.NBT.TAG_COMPOUND);
        for (int index = 0; index < list.size(); index++) {
            CompoundNBT entry = list.getCompound(index);
            UUID id = parseUuid(entry.getString(ID_TAG));
            if (id == null) continue;
            RegistryKey<World> originDimension = null;
            BlockPos originPos = null;
            ResourceLocation dimensionId = ResourceLocation.tryParse(entry.getString(ORIGIN_DIMENSION_TAG));
            if (dimensionId != null && entry.contains(ORIGIN_POS_TAG)) {
                originDimension = RegistryKey.create(Registry.DIMENSION_REGISTRY, dimensionId);
                originPos = BlockPos.of(entry.getLong(ORIGIN_POS_TAG));
            }
            channels.put(id, new Channel(id, entry.getBoolean(FLUID_ONLY_TAG), DeepNullTier.byId(entry.getInt(TIER_TAG)),
                    entry.getCompound(STORAGE_TAG).copy(), originDimension, originPos));
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        ListNBT list = new ListNBT();
        for (Channel channel : channels.values()) {
            CompoundNBT entry = new CompoundNBT();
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
        private CompoundNBT storage;
        @Nullable
        private final RegistryKey<World> originDimension;
        @Nullable
        private final BlockPos originPos;

        private Channel(UUID id, boolean fluidOnly, DeepNullTier tier, CompoundNBT storage,
                        @Nullable RegistryKey<World> originDimension, @Nullable BlockPos originPos) {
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
        public CompoundNBT storage() {
            return storage;
        }

        public void setStorage(CompoundNBT storage) {
            this.storage = storage;
            setDirty();
        }

        @Nullable
        public RegistryKey<World> originDimension() {
            return originDimension;
        }

        @Nullable
        public BlockPos originPos() {
            return originPos;
        }
    }
}
