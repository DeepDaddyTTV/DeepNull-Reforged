package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.core.NonNullList;
import dev.deepdaddyttv.deepnullreforged.platform.Constants;
import dev.deepdaddyttv.deepnullreforged.platform.items.ItemHandlerHelper;
import dev.deepdaddyttv.deepnullreforged.platform.items.ItemStackHandler;

import javax.annotation.Nonnull;
import java.util.Arrays;

public class DeepNullItemHandler extends ItemStackHandler {
    public static final String INVENTORY_TAG = "DeepNullInventory";
    private final ItemStack owner;
    private final DeepNullTier tier;
    private boolean loading;
    private CompoundTag lastSaved;
    // The Ender channel's contents (or the client's copy of them) this handler shows; null for the Null's own.
    private CompoundTag lastView;
    private static final CompoundTag EMPTY_VIEW = new CompoundTag();
    private final ItemExtractionMode[] extractionModes;
    private final int[] customExtractionAmounts;
    private final ItemPlacementMode[] placementModes;

    public DeepNullItemHandler(ItemStack owner, DeepNullTier tier) {
        super(tier.slots());
        this.owner = owner;
        this.tier = tier;
        this.extractionModes = new ItemExtractionMode[tier.slots()];
        this.customExtractionAmounts = new int[tier.slots()];
        this.placementModes = new ItemPlacementMode[tier.slots()];
        Arrays.fill(extractionModes, ItemExtractionMode.KEEP_1);
        Arrays.fill(placementModes, ItemPlacementMode.KEEP_1);
        lastSaved = owner.getTagElement(INVENTORY_TAG);
        CompoundTag view = currentView();
        if (lastSaved != null || view != null) loadFrom(lastSaved == null ? new CompoundTag() : lastSaved, view);
    }

    /**
     * What the slots show when this Null is on an Ender channel: the channel's contents on the server, or the
     * client's copy of them. Null when the Null shows its own storage.
     */
    private CompoundTag currentView() {
        EnderChannels.Channel channel = EnderLink.resolve(owner);
        if (channel != null) return channel.storage();
        if (!EnderLink.isOnChannel(owner)) return null;
        CompoundTag mirror = EnderLink.mirror(owner);
        return mirror == null ? EMPTY_VIEW : mirror;
    }

    // The stack's tag (or the channel) can change under a live handler.
    private void refresh() {
        CompoundTag current = owner.getTagElement(INVENTORY_TAG);
        CompoundTag view = currentView();
        if (current != lastSaved || view != lastView) {
            loadFrom(current == null ? new CompoundTag() : current, view);
            lastSaved = current;
        }
    }

    private void loadFrom(CompoundTag own, CompoundTag view) {
        lastView = view;
        if (view == null) {
            deserializeNBT(own);
            return;
        }
        CompoundTag merged = own.copy();
        merged.put("Items", view.getList("Items", Constants.NBT.TAG_COMPOUND));
        deserializeNBT(merged);
        EnderChannels.Channel channel = EnderLink.resolve(owner);
        if (channel != null) EnderLink.updateMirror(owner, channel.storage());
    }

    @Nonnull
    @Override
    public ItemStack getStackInSlot(int slot) {
        refresh();
        return super.getStackInSlot(slot);
    }

    @Override
    public void setStackInSlot(int slot, @Nonnull ItemStack stack) {
        refresh();
        super.setStackInSlot(slot, stack);
    }

    public DeepNullTier getTier() {
        return tier;
    }

    public ItemStack getOwner() {
        return owner;
    }

    @Override
    public int getSlotLimit(int slot) {
        return tier.itemCapacity();
    }

    @Override
    protected int getStackLimit(int slot, @Nonnull ItemStack stack) {
        return tier.itemCapacity();
    }

    @Override
    public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
        return !(stack.getItem() instanceof DeepNullItem) && !(stack.getItem() instanceof DampNullItem)
                && DeepNullFilters.passes(owner, stack);
    }

    @Override
    @Nonnull
    public ItemStack insertItem(int slot, @Nonnull ItemStack incoming, boolean simulate) {
        refresh();
        validateSlotIndex(slot);
        if (incoming.isEmpty() || !isItemValid(slot, incoming)) return incoming;

        ItemStack existing = stacks.get(slot);
        if (!existing.isEmpty() && !canStack(existing, incoming)) return incoming;

        if (tier.creative()) {
            if (!simulate && existing.isEmpty()) {
                ItemStack stored = incoming.copy();
                stored.setCount(Math.max(1, Math.min(incoming.getCount(), incoming.getMaxStackSize())));
                stacks.set(slot, stored);
                onContentsChanged(slot);
            }
            return ItemStack.EMPTY;
        }

        long room = (long) getSlotLimit(slot) - (existing.isEmpty() ? 0L : existing.getCount());
        if (room <= 0L) return incoming;
        int accepted = (int) Math.min(room, (long) incoming.getCount());

        if (!simulate) {
            if (existing.isEmpty()) {
                ItemStack stored = incoming.copy();
                stored.setCount(accepted);
                stacks.set(slot, stored);
            } else {
                existing.grow(accepted);
            }
            onContentsChanged(slot);
        }

        if (accepted == incoming.getCount()) return ItemStack.EMPTY;
        ItemStack remainder = incoming.copy();
        remainder.shrink(accepted);
        return remainder;
    }

    /** Automation and hand extraction: keeps back the slot's extraction-mode amount (main line). */
    @Override
    @Nonnull
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return extract(slot, amount, simulate, false);
    }

    /** Internal consumption (use, feeding) and docked-Null hand access ignore the extraction mode. */
    @Nonnull
    public ItemStack extractItemIgnoreExtractionMode(int slot, int amount, boolean simulate) {
        return extract(slot, amount, simulate, true);
    }

    private ItemStack extract(int slot, int amount, boolean simulate, boolean ignoreExtractionMode) {
        refresh();
        validateSlotIndex(slot);
        if (amount <= 0) return ItemStack.EMPTY;
        ItemStack existing = stacks.get(slot);
        if (existing.isEmpty()) return ItemStack.EMPTY;

        // Creative storage is endless, so it hands out up to a stack whatever its stored count.
        int available = !ignoreExtractionMode ? getExtractableAmount(slot)
                : tier.creative() ? existing.getMaxStackSize() : existing.getCount();
        int extracted = Math.min(amount, available);
        if (!ignoreExtractionMode) extracted = Math.min(extracted, existing.getMaxStackSize());
        if (extracted <= 0) return ItemStack.EMPTY;
        ItemStack result = ItemHandlerHelper.copyStackWithSize(existing, extracted);
        if (!simulate && !tier.creative()) {
            existing.shrink(extracted);
            if (existing.isEmpty()) stacks.set(slot, ItemStack.EMPTY);
            onContentsChanged(slot);
        }
        return result;
    }

    public ItemExtractionMode getExtractionMode(int slot) {
        refresh();
        validateSlotIndex(slot);
        return extractionModes[slot];
    }

    public int getExtractionMinimum(int slot) {
        refresh();
        validateSlotIndex(slot);
        return extractionModes[slot] == ItemExtractionMode.CUSTOM
                ? Math.max(0, customExtractionAmounts[slot])
                : Math.max(0, extractionModes[slot].keptAmount());
    }

    public net.minecraft.network.chat.Component getExtractionTooltip(int slot) {
        return getExtractionMode(slot).tooltip(getExtractionMinimum(slot));
    }

    public void setExtractionMode(int slot, ItemExtractionMode mode) {
        refresh();
        validateSlotIndex(slot);
        extractionModes[slot] = mode == null ? ItemExtractionMode.KEEP_1 : mode;
        if (extractionModes[slot] != ItemExtractionMode.CUSTOM) customExtractionAmounts[slot] = 0;
        saveOwner();
    }

    /** Sets a kept amount, snapping 0/1/16/64 to their named modes and anything else to Custom. */
    public boolean setCustomExtractionMinimum(int slot, int amount) {
        refresh();
        validateSlotIndex(slot);
        int clamped = Math.max(0, Math.min(getSlotLimit(slot), amount));
        ItemExtractionMode next;
        switch (clamped) {
            case 0: next = ItemExtractionMode.KEEP_NONE; break;
            case 1: next = ItemExtractionMode.KEEP_1; break;
            case 16: next = ItemExtractionMode.KEEP_16; break;
            case 64: next = ItemExtractionMode.KEEP_64; break;
            default: next = ItemExtractionMode.CUSTOM;
        }
        int nextAmount = next == ItemExtractionMode.CUSTOM ? clamped : 0;
        if (extractionModes[slot] == next && customExtractionAmounts[slot] == nextAmount) return false;
        extractionModes[slot] = next;
        customExtractionAmounts[slot] = nextAmount;
        saveOwner();
        return true;
    }

    /** Sets one slot's extraction mode and custom amount together (the custom extraction editor). */
    public boolean setExtractionSetting(int slot, ItemExtractionMode mode, int customAmount) {
        refresh();
        validateSlotIndex(slot);
        ItemExtractionMode next = mode == null ? ItemExtractionMode.KEEP_1 : mode;
        int nextAmount = next == ItemExtractionMode.CUSTOM ? Math.max(0, Math.min(getSlotLimit(slot), customAmount)) : 0;
        if (extractionModes[slot] == next && customExtractionAmounts[slot] == nextAmount) return false;
        extractionModes[slot] = next;
        customExtractionAmounts[slot] = nextAmount;
        saveOwner();
        return true;
    }

    /** Swaps two slots with their settings; the selected slot follows its item. */
    public boolean moveSlot(int fromSlot, int toSlot) {
        refresh();
        validateSlotIndex(fromSlot);
        validateSlotIndex(toSlot);
        if (fromSlot == toSlot) return false;
        ItemStack fromStack = stacks.get(fromSlot);
        ItemStack toStack = stacks.get(toSlot);
        if (fromStack.isEmpty() && toStack.isEmpty()) return false;
        stacks.set(fromSlot, toStack);
        stacks.set(toSlot, fromStack);
        ItemExtractionMode extraction = extractionModes[fromSlot];
        extractionModes[fromSlot] = extractionModes[toSlot];
        extractionModes[toSlot] = extraction;
        int custom = customExtractionAmounts[fromSlot];
        customExtractionAmounts[fromSlot] = customExtractionAmounts[toSlot];
        customExtractionAmounts[toSlot] = custom;
        ItemPlacementMode placement = placementModes[fromSlot];
        placementModes[fromSlot] = placementModes[toSlot];
        placementModes[toSlot] = placement;
        int selected = getSelectedSlot();
        if (selected == fromSlot) setSelectedSlotTag(toSlot);
        else if (selected == toSlot) setSelectedSlotTag(fromSlot);
        saveOwner();
        return true;
    }

    /** Moves as much of one stack as fits onto a matching stack. */
    public boolean mergeSlot(int fromSlot, int toSlot) {
        refresh();
        validateSlotIndex(fromSlot);
        validateSlotIndex(toSlot);
        if (fromSlot == toSlot) return false;
        ItemStack fromStack = stacks.get(fromSlot);
        ItemStack toStack = stacks.get(toSlot);
        if (!canStack(fromStack, toStack)) return false;
        int moved = Math.min(Math.max(0, getSlotLimit(toSlot) - toStack.getCount()), fromStack.getCount());
        if (moved <= 0) return false;
        toStack.grow(moved);
        fromStack.shrink(moved);
        if (fromStack.isEmpty()) stacks.set(fromSlot, ItemStack.EMPTY);
        if (getSelectedSlot() == fromSlot) setSelectedSlotTag(toSlot);
        saveOwner();
        return true;
    }

    /** DeepNull Sorting: closes the gaps by moving later stacks into empty slots, keeping their order. */
    public boolean compactItemSlots() {
        refresh();
        boolean changed = false;
        for (int target = 0; target < getSlots(); target++) {
            if (!stacks.get(target).isEmpty()) continue;
            int source = -1;
            for (int slot = target + 1; slot < getSlots(); slot++) {
                if (!stacks.get(slot).isEmpty()) {
                    source = slot;
                    break;
                }
            }
            if (source < 0) break;
            changed |= moveSlot(source, target);
        }
        return changed;
    }

    public int getSelectedSlot() {
        CompoundTag tag = owner.getTag();
        // An unset tag means slot 0, as everywhere else the selection is read.
        return tag == null ? 0 : tag.getInt(DeepNullItem.SELECTED_SLOT_TAG);
    }

    private void setSelectedSlotTag(int slot) {
        if (owner.getItem() instanceof DeepNullItem) owner.getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, slot);
    }

    public void cycleExtractionMode(int slot, boolean forward) {
        setExtractionMode(slot, getExtractionMode(slot).cycle(forward));
    }

    public ItemPlacementMode getPlacementMode(int slot) {
        refresh();
        validateSlotIndex(slot);
        return placementModes[slot];
    }

    public void setPlacementMode(int slot, ItemPlacementMode mode) {
        refresh();
        validateSlotIndex(slot);
        placementModes[slot] = mode == null ? ItemPlacementMode.KEEP_1 : mode;
        saveOwner();
    }

    public void cyclePlacementMode(int slot, boolean forward) {
        setPlacementMode(slot, getPlacementMode(slot).cycle(forward));
    }

    public int getExtractableAmount(int slot) {
        ItemStack stack = getStackInSlot(slot);
        if (stack.isEmpty()) return 0;
        int kept = getExtractionMinimum(slot);
        if (kept == Integer.MAX_VALUE) return 0;
        if (tier.creative()) return stack.getMaxStackSize();
        return Math.max(0, stack.getCount() - kept);
    }

    public int getPlaceableAmount(int slot) {
        ItemStack stack = getStackInSlot(slot);
        if (stack.isEmpty()) return 0;
        int kept = getPlacementMode(slot).keptAmount();
        if (kept == Integer.MAX_VALUE) return 0;
        if (tier.creative()) return stack.getMaxStackSize();
        return Math.max(0, stack.getCount() - kept);
    }

    /** What a shift-click can take: the extractable amount, capped at one stack. */
    public ItemStack getExtractableStackInSlot(int slot) {
        ItemStack stack = getStackInSlot(slot);
        int amount = Math.min(stack.getMaxStackSize(), getExtractableAmount(slot));
        return amount <= 0 ? ItemStack.EMPTY : ItemHandlerHelper.copyStackWithSize(stack, amount);
    }

    public ItemStack insertMatching(ItemStack incoming, boolean allowEmptySlot) {
        ItemStack remainder = incoming;
        for (int i = 0; i < getSlots() && !remainder.isEmpty(); i++) {
            ItemStack existing = getStackInSlot(i);
            if (!existing.isEmpty() && canStack(existing, remainder)) {
                remainder = insertItem(i, remainder, false);
            }
        }
        if (allowEmptySlot) {
            for (int i = 0; i < getSlots() && !remainder.isEmpty(); i++) {
                if (getStackInSlot(i).isEmpty()) remainder = insertItem(i, remainder, false);
            }
        }
        return remainder;
    }

    public boolean containsMatching(ItemStack stack) {
        for (int i = 0; i < getSlots(); i++) {
            if (canStack(getStackInSlot(i), stack)) return true;
        }
        return false;
    }

    public boolean canAcceptMatching(ItemStack incoming) {
        return simulateMatching(incoming).isEmpty();
    }

    /** What {@link #insertMatching} would leave over in the matching slots, without storing anything. */
    public ItemStack simulateMatching(ItemStack incoming) {
        ItemStack remainder = incoming;
        for (int i = 0; i < getSlots() && !remainder.isEmpty(); i++) {
            ItemStack existing = getStackInSlot(i);
            if (!existing.isEmpty() && canStack(existing, remainder)) {
                remainder = insertItem(i, remainder, true);
            }
        }
        return remainder;
    }

    /** Next occupied slot after {@code current} in the given direction, wrapping; main-line selection order. */
    public int findNextOccupiedSlot(int current, boolean forward) {
        int slots = getSlots();
        if (slots == 0) return -1;
        if (current < 0 || current >= slots) {
            for (int slot = 0; slot < slots; slot++) if (!getStackInSlot(slot).isEmpty()) return slot;
            return Math.max(0, Math.min(slots - 1, current));
        }
        for (int offset = 1; offset <= slots; offset++) {
            int slot = forward ? (current + offset) % slots : Math.floorMod(current - offset, slots);
            if (!getStackInSlot(slot).isEmpty()) return slot;
        }
        return current;
    }

    /** Slot holding the same item and tag, else the same item; -1 when none (pick-block selection). */
    public int findMatchingSlot(ItemStack stack) {
        if (stack.isEmpty()) return -1;
        for (int slot = 0; slot < getSlots(); slot++) if (canStack(getStackInSlot(slot), stack)) return slot;
        for (int slot = 0; slot < getSlots(); slot++) if (ItemStack.isSame(getStackInSlot(slot), stack)) return slot;
        return -1;
    }

    private static boolean canStack(ItemStack first, ItemStack second) {
        return !first.isEmpty() && !second.isEmpty() && ItemStack.isSame(first, second) && ItemStack.tagMatches(first, second);
    }

    @Override
    protected void onContentsChanged(int slot) {
        // Slot settings stay with the slot when it empties, extraction and placement alike (main line).
        if (!loading) saveOwner();
    }

    public void saveOwner() {
        CompoundTag full = serializeNBT();
        CompoundTag view = currentView();
        if (view == null) {
            lastSaved = full;
            lastView = null;
            owner.getOrCreateTag().put(INVENTORY_TAG, lastSaved);
            return;
        }
        // On an Ender channel the slots hold the channel's contents: they go to the channel, never into this Null's
        // own storage, which keeps its hidden items. Slot settings stay with the Null.
        CompoundTag own = full.copy();
        CompoundTag previous = owner.getTagElement(INVENTORY_TAG);
        own.put("Items", previous == null ? new ListTag() : previous.getList("Items", Constants.NBT.TAG_COMPOUND).copy());
        EnderChannels.Channel channel = EnderLink.resolve(owner);
        if (channel != null) {
            CompoundTag storage = channel.storage().copy();
            storage.put("Items", full.getList("Items", Constants.NBT.TAG_COMPOUND));
            channel.setStorage(storage);
            EnderLink.updateMirror(owner, storage);
            lastView = storage;
        }
        lastSaved = own;
        owner.getOrCreateTag().put(INVENTORY_TAG, own);
    }

    @Override
    public CompoundTag serializeNBT() {
        refresh();
        ListTag list = new ListTag();
        for (int slot = 0; slot < stacks.size(); slot++) {
            ItemStack stack = stacks.get(slot);
            if (stack.isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putInt("Slot", slot);
            stack.save(entry);
            // The vanilla byte Count overflows above 127; ExtendedCount is authoritative.
            entry.putByte("Count", (byte) Math.min(stack.getCount(), 127));
            entry.putInt("ExtendedCount", stack.getCount());
            list.add(entry);
        }
        CompoundTag root = new CompoundTag();
        root.put("Items", list);
        int[] extraction = new int[extractionModes.length];
        int[] placement = new int[placementModes.length];
        for (int slot = 0; slot < extraction.length; slot++) {
            extraction[slot] = extractionModes[slot].ordinal();
            placement[slot] = placementModes[slot].ordinal();
        }
        root.putIntArray("ExtractionModes", extraction);
        root.putIntArray("CustomExtractionModes", Arrays.copyOf(customExtractionAmounts, customExtractionAmounts.length));
        root.putIntArray("PlacementModes", placement);
        return root;
    }

    private void readModes(CompoundTag root) {
        int[] extraction = root.getIntArray("ExtractionModes");
        int[] custom = root.getIntArray("CustomExtractionModes");
        int[] placement = root.getIntArray("PlacementModes");
        ItemExtractionMode[] extractionValues = ItemExtractionMode.values();
        ItemPlacementMode[] placementValues = ItemPlacementMode.values();
        for (int slot = 0; slot < extractionModes.length; slot++) {
            int e = slot < extraction.length ? extraction[slot] : -1;
            int p = slot < placement.length ? placement[slot] : -1;
            extractionModes[slot] = e >= 0 && e < extractionValues.length ? extractionValues[e] : ItemExtractionMode.KEEP_1;
            placementModes[slot] = p >= 0 && p < placementValues.length ? placementValues[p] : ItemPlacementMode.KEEP_1;
            customExtractionAmounts[slot] = slot < custom.length ? custom[slot] : 0;
            // Same clean-up as the main line's sanitizeState; empty slots keep their settings.
            if (extractionModes[slot] == ItemExtractionMode.CUSTOM) {
                if (customExtractionAmounts[slot] <= 0) {
                    extractionModes[slot] = ItemExtractionMode.KEEP_NONE;
                    customExtractionAmounts[slot] = 0;
                } else {
                    customExtractionAmounts[slot] = Math.min(customExtractionAmounts[slot], getSlotLimit(slot));
                }
            } else {
                customExtractionAmounts[slot] = 0;
            }
        }
    }

    @Override
    public void deserializeNBT(CompoundTag root) {
        loading = true;
        stacks = NonNullList.withSize(tier.slots(), ItemStack.EMPTY);
        ListTag list = root.getList("Items", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getInt("Slot");
            if (slot < 0 || slot >= stacks.size()) continue;
            ItemStack stack = ItemStack.of(entry);
            if (entry.contains("ExtendedCount", Constants.NBT.TAG_INT)) {
                // Keep stored counts above a lowered configured capacity; inserts stop until it drains.
                stack.setCount(entry.getInt("ExtendedCount"));
            }
            stacks.set(slot, stack);
        }
        readModes(root);
        loading = false;
        onLoad();
    }
}
