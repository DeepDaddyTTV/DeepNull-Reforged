package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraft.util.NonNullList;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.server.MinecraftServer;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Ender channels on a Null stack (main line). A Null is on a channel through its installed Ender card, or as the
 * Null a channel started from on a Docking Station. While it is, its item or fluid handler reads and writes the
 * channel instead of its own storage; its own storage stays hidden until it leaves the channel.
 *
 * <p>Tags on the Null: {@code EnderChannel} (the channel it started), {@code EnderCard} (the installed card's link)
 * and {@code EnderMirror} (a copy of the channel's contents for the client, which can't reach channels).</p>
 */
public final class EnderLink {
    public static final String ORIGIN_TAG = "EnderChannel";
    public static final String CARD_TAG = "EnderCard";
    public static final String MIRROR_TAG = "EnderMirror";
    public static final String DAMP_TANKS_TAG = "DampNullTanks";

    private EnderLink() {
    }

    // ---- Which channel a Null is on ----

    /** The tag that holds this Null's own storage, for its kind. */
    public static String ownStorageTag(ItemStack nullStack) {
        return DeepNullUpgrades.isFluidOnly(nullStack) ? DAMP_TANKS_TAG : DeepNullItemHandler.INVENTORY_TAG;
    }

    /** The list a channel and a Null's own storage keep their contents under. */
    public static String listKey(boolean fluidOnly) {
        return fluidOnly ? "Fluids" : "Items";
    }

    @Nullable
    public static UUID originChannel(ItemStack nullStack) {
        CompoundNBT tag = nullStack.getTag();
        return tag == null ? null : EnderChannels.parseUuid(tag.getString(ORIGIN_TAG));
    }

    /** The installed card's link, as card data, or null when no linked card is installed. */
    @Nullable
    public static CompoundNBT installedCard(ItemStack nullStack) {
        CompoundNBT tag = nullStack.getTag();
        if (tag == null || !tag.contains(CARD_TAG, Constants.NBT.TAG_COMPOUND)
                || !DeepNullUpgrades.has(nullStack, DeepNullUpgradeType.ENDER)) return null;
        return tag.getCompound(CARD_TAG);
    }

    /** The channel this Null shows: its card's, if the card matches the Null, otherwise the one it started. */
    @Nullable
    public static UUID channelId(ItemStack nullStack) {
        DeepNullTier tier = DeepNullUpgrades.tierOf(nullStack);
        if (tier == null) return null;
        CompoundNBT card = installedCard(nullStack);
        if (card != null && EnderUpgradeItem.matchesData(card, tier, DeepNullUpgrades.isFluidOnly(nullStack))) {
            UUID id = EnderChannels.parseUuid(card.getString(EnderUpgradeItem.CHANNEL_TAG));
            if (id != null) return id;
        }
        return originChannel(nullStack);
    }

    /** True when this Null is on a channel. Works on the client too, where the channel itself can't be read. */
    public static boolean isOnChannel(ItemStack nullStack) {
        return channelId(nullStack) != null;
    }

    /**
     * The channel this Null shows, on the server thread. A channel that was unlinked elsewhere is gone: the Null
     * and its card go back to being unlinked. Returns null anywhere the channels can't be read.
     */
    @Nullable
    public static EnderChannels.Channel resolve(ItemStack nullStack) {
        UUID id = channelId(nullStack);
        if (id == null) return null;
        EnderChannels channels = EnderChannels.get();
        if (channels == null) return null;
        DeepNullTier tier = DeepNullUpgrades.tierOf(nullStack);
        EnderChannels.Channel channel = channels.channel(id);
        if (channel != null && tier != null && channel.matches(tier, DeepNullUpgrades.isFluidOnly(nullStack))) return channel;
        leaveChannel(nullStack, id);
        return null;
    }

    private static void leaveChannel(ItemStack nullStack, UUID id) {
        CompoundNBT tag = nullStack.getTag();
        if (tag == null) return;
        CompoundNBT card = installedCard(nullStack);
        if (card != null && id.equals(EnderChannels.parseUuid(card.getString(EnderUpgradeItem.CHANNEL_TAG)))) tag.remove(CARD_TAG);
        if (id.equals(originChannel(nullStack))) tag.remove(ORIGIN_TAG);
        if (!isOnChannel(nullStack)) tag.remove(MIRROR_TAG);
    }

    /** The client's copy of the channel's contents, or null when there is none yet. */
    @Nullable
    public static CompoundNBT mirror(ItemStack nullStack) {
        CompoundNBT tag = nullStack.getTag();
        return tag == null || !tag.contains(MIRROR_TAG, Constants.NBT.TAG_COMPOUND) ? null : tag.getCompound(MIRROR_TAG);
    }

    /** Keeps the client's copy in step with the channel; only writes when it differs. */
    public static void updateMirror(ItemStack nullStack, CompoundNBT storage) {
        CompoundNBT current = mirror(nullStack);
        if (current == null || !current.equals(storage)) nullStack.getOrCreateTag().put(MIRROR_TAG, storage.copy());
    }

    // ---- The installed card ----

    /** The Ender Upgrade item the Upgrades screen shows for this Null: linked if its card is. */
    public static ItemStack cardFor(ItemStack nullStack, ItemStack blank) {
        CompoundNBT card = installedCard(nullStack);
        if (card == null || blank.isEmpty()) return blank;
        ItemStack linked = blank.copy();
        EnderUpgradeItem.applyData(linked, card);
        return linked;
    }

    /**
     * A card was just installed. Its link goes onto the Null; when it is on a channel this Null can use, the Null's
     * own items move into the channel. Whatever does not fit stays as this Null's own (hidden while the card is in,
     * back when it comes out), so nothing is copied.
     */
    public static void onCardInstalled(ItemStack nullStack, ItemStack card) {
        CompoundNBT data = EnderUpgradeItem.linkData(card);
        CompoundNBT tag = nullStack.getOrCreateTag();
        if (data == null) {
            tag.remove(CARD_TAG);
            return;
        }
        tag.put(CARD_TAG, data);
        if (DeepNullUpgrades.isFluidOnly(nullStack)) return;
        EnderChannels.Channel channel = resolve(nullStack);
        if (channel == null) return;
        // The Null that started this channel already lives in it.
        if (channel.id().equals(originChannel(nullStack))) return;
        DeepNullTier tier = DeepNullUpgrades.tierOf(nullStack);
        NonNullList<ItemStack> channelItems = readItems(channel.storage().getList("Items", Constants.NBT.TAG_COMPOUND), tier.slots());
        CompoundNBT own = tag.getCompound(DeepNullItemHandler.INVENTORY_TAG);
        NonNullList<ItemStack> ownItems = readItems(own.getList("Items", Constants.NBT.TAG_COMPOUND), tier.slots());
        int limit = slotLimit(nullStack);
        List<ItemStack> leftovers = new ArrayList<ItemStack>();
        for (ItemStack stack : ownItems) {
            if (stack.isEmpty()) continue;
            ItemStack remaining = placeStored(channelItems, stack.copy(), limit);
            if (!remaining.isEmpty()) leftovers.add(remaining);
        }
        CompoundNBT storage = channel.storage().copy();
        storage.put("Items", writeItems(channelItems));
        channel.setStorage(storage);
        NonNullList<ItemStack> remainingOwn = NonNullList.withSize(tier.slots(), ItemStack.EMPTY);
        for (int index = 0; index < leftovers.size() && index < remainingOwn.size(); index++) remainingOwn.set(index, leftovers.get(index));
        CompoundNBT newOwn = own.copy();
        newOwn.put("Items", writeItems(remainingOwn));
        tag.put(DeepNullItemHandler.INVENTORY_TAG, newOwn);
        updateMirror(nullStack, storage);
    }

    /** The card came out: the Null shows its own storage again. */
    public static void onCardRemoved(ItemStack nullStack) {
        CompoundNBT tag = nullStack.getTag();
        if (tag == null) return;
        tag.remove(CARD_TAG);
        if (!isOnChannel(nullStack)) tag.remove(MIRROR_TAG);
    }

    // ---- Linking from a Docking Station ----

    /**
     * Links a card to the Null docked at {@code dock}. If that Null is not on a channel yet, a new channel is made,
     * the Null's items or fluids move into it, and the Null becomes the channel's original Null. A relinked card
     * leaves its old channel behind; that one is deleted when it holds nothing.
     *
     * @return the channel the card now points at, or null when nothing was linked
     */
    @Nullable
    public static UUID linkDockedNull(DeepNullDockBlockEntity dock, ItemStack card) {
        EnderChannels channels = EnderChannels.get();
        ItemStack nullStack = dock.getNull();
        DeepNullTier tier = DeepNullUpgrades.tierOf(nullStack);
        if (channels == null || tier == null || card.isEmpty()) return null;
        boolean fluidOnly = DeepNullUpgrades.isFluidOnly(nullStack);
        UUID previous = EnderUpgradeItem.getChannel(card);
        UUID id = startChannelFromDock(channels, dock);
        if (id == null) return null;
        EnderUpgradeItem.setChannel(card, id, fluidOnly, tier);
        if (previous != null && !previous.equals(id)) {
            EnderChannels.Channel old = channels.channel(previous);
            if (old != null && isStorageEmpty(old.storage())) channels.remove(previous);
        }
        return id;
    }

    @Nullable
    private static UUID startChannelFromDock(EnderChannels channels, DeepNullDockBlockEntity dock) {
        ItemStack nullStack = dock.getNull();
        World level = dock.getLevel();
        DeepNullTier tier = DeepNullUpgrades.tierOf(nullStack);
        if (nullStack.isEmpty() || tier == null) return null;
        // Already on a channel, through its own card or as an original Null: share that channel.
        UUID existing = channelId(nullStack);
        if (existing != null && channels.channel(existing) != null) return existing;

        boolean fluidOnly = DeepNullUpgrades.isFluidOnly(nullStack);
        EnderChannels.Channel channel = channels.create(fluidOnly, tier, level == null ? null : level.dimension(), dock.getBlockPos());
        CompoundNBT tag = nullStack.getOrCreateTag();
        String ownTag = ownStorageTag(nullStack);
        String key = listKey(fluidOnly);
        CompoundNBT own = tag.getCompound(ownTag).copy();
        CompoundNBT storage = new CompoundNBT();
        storage.put(key, own.getList(key, Constants.NBT.TAG_COMPOUND).copy());
        own.put(key, new ListNBT());
        if (fluidOnly && own.contains("Gases")) {
            // Stored Mekanism gases go to the channel with the fluids.
            storage.put("Gases", own.getList("Gases", Constants.NBT.TAG_COMPOUND).copy());
            own.remove("Gases");
        }
        tag.put(ownTag, own);
        tag.putString(ORIGIN_TAG, channel.id().toString());
        channel.setStorage(storage);
        updateMirror(nullStack, storage);
        dock.markNullChanged();
        return channel.id();
    }

    public static boolean isStorageEmpty(CompoundNBT storage) {
        return storage.getList("Items", Constants.NBT.TAG_COMPOUND).isEmpty()
                && storage.getList("Fluids", Constants.NBT.TAG_COMPOUND).isEmpty()
                && storage.getList("Gases", Constants.NBT.TAG_COMPOUND).isEmpty();
    }

    // ---- Unlink ----

    public enum UnlinkResult {
        UNLINKED_TO_ORIGINAL("upgrade.ender_upgrade.unlinked_to_original"),
        UNLINKED_HERE("upgrade.ender_upgrade.unlinked_here"),
        NOT_LINKED("upgrade.ender_upgrade.unlink_not_linked"),
        TANKS_IN_THE_WAY("upgrade.ender_upgrade.unlink_tanks_full");

        private final String messageKey;

        UnlinkResult(String messageKey) {
            this.messageKey = messageKey;
        }

        public String messageKey() {
            return messageKey;
        }

        public boolean unlinked() {
            return this == UNLINKED_TO_ORIGINAL || this == UNLINKED_HERE;
        }
    }

    /**
     * Ends this Null's channel. Its contents go to the channel's original Null if it is still docked where the
     * channel started, otherwise into this Null. Items that do not fit go to the player, or drop. The channel is
     * deleted, so every card on it becomes blank.
     */
    public static UnlinkResult unlink(ItemStack nullStack, @Nullable PlayerEntity player) {
        EnderChannels channels = EnderChannels.get();
        EnderChannels.Channel channel = resolve(nullStack);
        if (channels == null || channel == null) return UnlinkResult.NOT_LINKED;
        UUID id = channel.id();
        CompoundNBT contents = channel.storage().copy();
        DeepNullDockBlockEntity originDock = originDockHolding(channel);
        boolean isOriginal = originDock != null && originDock.getNull() == nullStack;
        boolean toOriginal = originDock != null && !isOriginal;
        ItemStack target = toOriginal ? originDock.getNull() : nullStack;
        boolean fluidOnly = channel.fluidOnly();
        if (fluidOnly && !tanksFree(target, contents)) return UnlinkResult.TANKS_IN_THE_WAY;

        // Leave the channel first, so this Null shows its own storage again.
        leaveChannel(nullStack, id);
        if (toOriginal) leaveChannel(target, id);
        channels.remove(id);

        List<ItemStack> leftovers = deposit(target, contents, fluidOnly);
        if (toOriginal) originDock.markNullChanged();
        dropLeftovers(leftovers, player, toOriginal ? originDock : null);
        return toOriginal || isOriginal ? UnlinkResult.UNLINKED_TO_ORIGINAL : UnlinkResult.UNLINKED_HERE;
    }

    @Nullable
    private static DeepNullDockBlockEntity originDockHolding(EnderChannels.Channel channel) {
        MinecraftServer server = EnderChannels.server();
        if (server == null || channel.originDimension() == null || channel.originPos() == null) return null;
        World level = server.getLevel(channel.originDimension());
        if (level == null || !level.isLoaded(channel.originPos())) return null;
        TileEntity tile = level.getBlockEntity(channel.originPos());
        if (!(tile instanceof DeepNullDockBlockEntity)) return null;
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) tile;
        return channel.id().equals(originChannel(dock.getNull())) ? dock : null;
    }

    // Every non-empty tank in the channel needs an empty tank at the same index in the target's own storage.
    private static boolean tanksFree(ItemStack target, CompoundNBT contents) {
        boolean[] occupied = new boolean[512];
        CompoundNBT ownTanks = target.getOrCreateTag().getCompound(DAMP_TANKS_TAG);
        for (String key : new String[]{"Fluids", "Gases"}) {
            ListNBT own = ownTanks.getList(key, Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < own.size(); i++) {
                int tank = own.getCompound(i).getInt("Tank");
                if (tank >= 0 && tank < occupied.length) occupied[tank] = true;
            }
        }
        for (String key : new String[]{"Fluids", "Gases"}) {
            ListNBT incoming = contents.getList(key, Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < incoming.size(); i++) {
                int tank = incoming.getCompound(i).getInt("Tank");
                if (tank >= 0 && tank < occupied.length && occupied[tank]) return false;
            }
        }
        return true;
    }

    private static List<ItemStack> deposit(ItemStack target, CompoundNBT contents, boolean fluidOnly) {
        List<ItemStack> leftovers = new ArrayList<ItemStack>();
        CompoundNBT tag = target.getOrCreateTag();
        if (fluidOnly) {
            CompoundNBT tanks = tag.getCompound(DAMP_TANKS_TAG).copy();
            for (String key : new String[]{"Fluids", "Gases"}) {
                ListNBT list = tanks.getList(key, Constants.NBT.TAG_COMPOUND).copy();
                ListNBT incoming = contents.getList(key, Constants.NBT.TAG_COMPOUND);
                if (incoming.isEmpty() && !tanks.contains(key)) continue;
                for (int i = 0; i < incoming.size(); i++) list.add(incoming.getCompound(i).copy());
                tanks.put(key, list);
            }
            tag.put(DAMP_TANKS_TAG, tanks);
            return leftovers;
        }
        DeepNullTier tier = DeepNullUpgrades.tierOf(target);
        CompoundNBT own = tag.getCompound(DeepNullItemHandler.INVENTORY_TAG).copy();
        NonNullList<ItemStack> items = readItems(own.getList("Items", Constants.NBT.TAG_COMPOUND), tier.slots());
        int limit = slotLimit(target);
        for (ItemStack stack : readItems(contents.getList("Items", Constants.NBT.TAG_COMPOUND), tier.slots())) {
            if (stack.isEmpty()) continue;
            ItemStack remaining = placeStored(items, stack.copy(), limit);
            if (!remaining.isEmpty()) leftovers.add(remaining);
        }
        own.put("Items", writeItems(items));
        tag.put(DeepNullItemHandler.INVENTORY_TAG, own);
        return leftovers;
    }

    private static void dropLeftovers(List<ItemStack> leftovers, @Nullable PlayerEntity player, @Nullable DeepNullDockBlockEntity dock) {
        for (ItemStack stack : leftovers) {
            // Stored counts can pass a stack's size; hand them out in normal stacks.
            while (!stack.isEmpty()) {
                ItemStack part = stack.split(Math.max(1, stack.getMaxStackSize()));
                if (player != null) {
                    if (!player.inventory.add(part)) player.drop(part, false);
                } else if (dock != null && dock.getLevel() != null) {
                    ItemEntity entity = new ItemEntity(dock.getLevel(), dock.getBlockPos().getX() + 0.5D,
                            dock.getBlockPos().getY() + 1.0D, dock.getBlockPos().getZ() + 0.5D, part);
                    entity.setDefaultPickUpDelay();
                    dock.getLevel().addFreshEntity(entity);
                }
            }
        }
    }

    // ---- Stored item lists ----

    private static int slotLimit(ItemStack nullStack) {
        DeepNullTier tier = DeepNullUpgrades.tierOf(nullStack);
        return tier == null ? 64 : tier.creative() ? Integer.MAX_VALUE : tier.itemCapacity();
    }

    // Places a stack straight into the list, ignoring filters and locks: these items already belonged here.
    private static ItemStack placeStored(NonNullList<ItemStack> items, ItemStack stack, int limit) {
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int slot = 0; slot < items.size() && !stack.isEmpty(); slot++) {
                ItemStack existing = items.get(slot);
                if (pass == 0) {
                    if (existing.isEmpty() || !ItemHandlerHelper.canItemStacksStack(existing, stack)) continue;
                    int moved = (int) Math.min((long) limit - existing.getCount(), stack.getCount());
                    if (moved <= 0) continue;
                    existing.grow(moved);
                    stack.shrink(moved);
                } else if (existing.isEmpty()) {
                    int moved = Math.min(limit, stack.getCount());
                    items.set(slot, ItemHandlerHelper.copyStackWithSize(stack, moved));
                    stack.shrink(moved);
                }
            }
        }
        return stack;
    }

    public static NonNullList<ItemStack> readItems(ListNBT list, int size) {
        NonNullList<ItemStack> items = NonNullList.withSize(size, ItemStack.EMPTY);
        for (int i = 0; i < list.size(); i++) {
            CompoundNBT entry = list.getCompound(i);
            int slot = entry.getInt("Slot");
            if (slot < 0 || slot >= size) continue;
            ItemStack stack = ItemStack.of(entry);
            if (entry.contains("ExtendedCount", Constants.NBT.TAG_INT)) stack.setCount(entry.getInt("ExtendedCount"));
            items.set(slot, stack);
        }
        return items;
    }

    public static ListNBT writeItems(NonNullList<ItemStack> items) {
        ListNBT list = new ListNBT();
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) continue;
            CompoundNBT entry = new CompoundNBT();
            entry.putInt("Slot", slot);
            stack.save(entry);
            // The vanilla byte Count overflows above 127; ExtendedCount is authoritative.
            entry.putByte("Count", (byte) Math.min(stack.getCount(), 127));
            entry.putInt("ExtendedCount", stack.getCount());
            list.add(entry);
        }
        return list;
    }
}
