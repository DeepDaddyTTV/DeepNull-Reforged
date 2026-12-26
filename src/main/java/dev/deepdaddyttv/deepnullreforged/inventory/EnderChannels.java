package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.DockAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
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
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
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
    private static final String FOUNDER_TAG = "Founder";
    private static final String SHARES_TAG = "Shares";
    private static final String DIMENSION_TAG = "Dimension";
    private static final String POS_TAG = "Pos";
    private static final String OWNER_TAG = "Owner";
    private static final String ACCESS_TAG = "Access";
    private static final String LINKED_BY_TAG = "LinkedBy";
    private static final String ORIGINAL_TAG = "Original";
    private static final String DOCKED_TAG = "Docked";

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

    /**
     * Records who a dock is shared with, for the channel of the Null docked there. Docks call this when their owner,
     * Dock Access or docked Null changes, and when a card is linked at them.
     */
    public void dockChanged(GlobalPos dock, @Nullable UUID owner, DockAccess access, @Nullable NullLink docked) {
        for (Channel channel : channels.values()) {
            if (docked != null && channel.id.equals(docked.channel())) {
                channel.dock(dock, new Share(owner, access, docked.linkedBy(), docked.original(), true));
                continue;
            }
            // The Null left this dock. The channel stays shared as it was until its Null is docked again.
            Share share = channel.shares.get(dock);
            if (share != null && share.docked()) {
                channel.shares.put(dock, new Share(owner, access, share.linkedBy(), share.original(), false));
                setDirty();
            }
        }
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
            Channel channel = data.new Channel(
                    id,
                    entry.getBooleanOr(FLUID_ONLY_TAG, false),
                    DeepNullTier.byId(entry.getIntOr(TIER_TAG, 0)),
                    entry.getCompoundOrEmpty(STORAGE_TAG).copy(),
                    originDimension,
                    originPos
            );
            channel.founder = parseUuid(entry.getStringOr(FOUNDER_TAG, ""));
            channel.loadShares(entry.getListOrEmpty(SHARES_TAG));
            data.channels.put(id, channel);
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
            if (channel.founder != null) {
                entry.putString(FOUNDER_TAG, channel.founder.toString());
            }
            if (!channel.shares.isEmpty()) {
                entry.put(SHARES_TAG, channel.saveShares());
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

    /**
     * How a Null is on a channel: through a card, with the player who linked it, or as the original Null.
     */
    public record NullLink(UUID channel, @Nullable UUID linkedBy, boolean original) {
    }

    /**
     * One dock that shows a channel to the players it is shared with.
     *
     * @param linkedBy who linked the docked Null's card, null when not known or for the original Null
     * @param docked   false once the Null was taken out
     */
    private record Share(@Nullable UUID owner, DockAccess access, @Nullable UUID linkedBy, boolean original, boolean docked) {
    }

    public final class Channel {
        private final UUID id;
        private final boolean fluidOnly;
        private final DeepNullTier tier;
        private CompoundTag storage;
        private @Nullable ResourceKey<Level> originDimension;
        private @Nullable BlockPos originPos;
        /** The owner of the dock the channel started at. Cards this player links always work. */
        private @Nullable UUID founder;
        private final Map<GlobalPos, Share> shares = new HashMap<>();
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

        /**
         * Whether cards linked by {@code player} work on this channel: they started it, or a dock showing it is shared
         * with them. Someone else's card in a dock of their own can't pass on more than that player may use. A null
         * player is a card from before 5.0.0, which always works.
         */
        public boolean allows(@Nullable UUID player) {
            return allows(player, new HashSet<>());
        }

        private boolean allows(@Nullable UUID player, Set<GlobalPos> seen) {
            if (player == null || player.equals(founder)) {
                return true;
            }
            for (Map.Entry<GlobalPos, Share> entry : shares.entrySet()) {
                Share share = entry.getValue();
                if (share.access().allows(share.owner(), player) && seen.add(entry.getKey())
                        && (share.original() || allows(share.linkedBy(), seen))) {
                    return true;
                }
            }
            return false;
        }

        private void dock(GlobalPos dock, Share share) {
            Map<GlobalPos, Share> before = Map.copyOf(shares);
            // The dock that holds a Null now decides, not the ones it was taken out of. There is one original Null.
            shares.values().removeIf(old -> !old.docked() && java.util.Objects.equals(old.owner(), share.owner())
                    || old.original() && share.original());
            shares.put(dock, share);
            if (founder == null && share.original() && share.owner() != null) {
                founder = share.owner();
                setDirty();
            }
            if (!before.equals(shares)) {
                setDirty();
            }
        }

        private ListTag saveShares() {
            ListTag list = new ListTag();
            shares.forEach((dock, share) -> {
                CompoundTag entry = new CompoundTag();
                entry.putString(DIMENSION_TAG, dock.dimension().identifier().toString());
                entry.putLong(POS_TAG, dock.pos().asLong());
                if (share.owner() != null) {
                    entry.putString(OWNER_TAG, share.owner().toString());
                }
                entry.putInt(ACCESS_TAG, share.access().ordinal());
                if (share.linkedBy() != null) {
                    entry.putString(LINKED_BY_TAG, share.linkedBy().toString());
                }
                entry.putBoolean(ORIGINAL_TAG, share.original());
                entry.putBoolean(DOCKED_TAG, share.docked());
                list.add(entry);
            });
            return list;
        }

        private void loadShares(ListTag list) {
            for (int index = 0; index < list.size(); index++) {
                CompoundTag entry = list.getCompoundOrEmpty(index);
                Identifier dimension = Identifier.tryParse(entry.getStringOr(DIMENSION_TAG, ""));
                if (dimension != null) {
                    shares.put(GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos.of(entry.getLongOr(POS_TAG, 0L))),
                            new Share(parseUuid(entry.getStringOr(OWNER_TAG, "")), DockAccess.byId(entry.getIntOr(ACCESS_TAG, 0)),
                                    parseUuid(entry.getStringOr(LINKED_BY_TAG, "")), entry.getBooleanOr(ORIGINAL_TAG, false),
                                    entry.getBooleanOr(DOCKED_TAG, false)));
                }
            }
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
