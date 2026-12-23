package dev.deepdaddyttv.deepnullreforged.menu;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.tileentity.TileEntity;
import javax.annotation.Nullable;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.ClickType;
import net.minecraft.inventory.container.IContainerListener;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.Hand;
import net.minecraft.util.NonNullList;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraftforge.fml.network.PacketDistributor;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.network.ExtendedSlotPacket;
import net.minecraftforge.items.SlotItemHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DeepNullMenu extends Container {
    private final DeepNullItemHandler handler;
    private final DeepNullTier tier;
    private final Hand hand;
    private final PlayerEntity menuPlayer;
    private final NonNullList<ItemStack> lastExtended;
    /** Opening-data source byte for a docked Null; 0 and 1 are the main hand and offhand. */
    public static final int DOCK_SOURCE = 2;
    @Nullable
    private final BlockPos dockPos;

    public static DeepNullMenu fromNetwork(int id, PlayerInventory inventory, PacketBuffer buffer) {
        int source = buffer.readUnsignedByte();
        DeepNullTier tier = DeepNullTier.byId(buffer.readUnsignedByte());
        if (source == DOCK_SOURCE) {
            BlockPos pos = buffer.readBlockPos();
            TileEntity tile = inventory.player.level.getBlockEntity(pos);
            DeepNullItemHandler handler = tile instanceof DeepNullDockBlockEntity ? ((DeepNullDockBlockEntity) tile).createNullHandler() : null;
            if (handler == null) handler = new DeepNullItemHandler(new ItemStack(ModContent.DEEP_NULLS[tier.id()].get()), tier);
            return forDock(id, inventory, handler, tier, pos);
        }
        Hand hand = source == 0 ? Hand.MAIN_HAND : Hand.OFF_HAND;
        ItemStack held = inventory.player.getItemInHand(hand);
        DeepNullItemHandler handler;
        if (held.getItem() instanceof DeepNullItem) {
            handler = ((DeepNullItem) held.getItem()).createHandler(held);
        } else {
            handler = new DeepNullItemHandler(new ItemStack(ModContent.DEEP_NULLS[tier.id()].get()), tier);
        }
        return new DeepNullMenu(id, inventory, handler, hand, tier);
    }

    public DeepNullMenu(int id, PlayerInventory inventory, DeepNullItemHandler handler, Hand hand, DeepNullTier tier) {
        this(id, inventory, handler, hand, tier, null);
    }

    private DeepNullMenu(int id, PlayerInventory inventory, DeepNullItemHandler handler, Hand hand, DeepNullTier tier, @Nullable BlockPos dockPos) {
        super(ModContent.DEEP_NULL_MENU.get(), id);
        this.dockPos = dockPos;
        this.handler = handler;
        this.tier = tier;
        this.hand = hand;
        this.menuPlayer = inventory.player;
        this.lastExtended = NonNullList.withSize(tier.slots(), ItemStack.EMPTY);
        addStorageSlots();
        addPlayerSlots(inventory);
    }

    private void addStorageSlots() {
        int slot = 0;
        for (int row = 0; row < tier.rows(); row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new SlotItemHandler(handler, slot++, DeepNullLayout.x(col), DeepNullLayout.storageY(row)));
            }
        }
    }

    private void addPlayerSlots(PlayerInventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, DeepNullLayout.x(col), DeepNullLayout.playerY(tier.rows(), row)));
            }
        }
        for (int col = 0; col < 9; col++) {
            final int playerSlot = col;
            addSlot(new Slot(inventory, col, DeepNullLayout.x(col), DeepNullLayout.hotbarY(tier.rows())) {
                @Override
                public boolean mayPickup(PlayerEntity player) {
                    return dockPos != null || !(hand == Hand.MAIN_HAND && inventory.selected == playerSlot);
                }
            });
        }
    }

    /** The same storage screen for a Null in a docking station: no hand is locked, and it stays open near the dock. */
    public static DeepNullMenu forDock(int id, PlayerInventory inventory, DeepNullItemHandler handler, DeepNullTier tier, BlockPos dockPos) {
        DeepNullMenu menu = new DeepNullMenu(id, inventory, handler, Hand.MAIN_HAND, tier, dockPos);
        return menu;
    }

    @Nullable
    public BlockPos getDockPos() {
        return dockPos;
    }

    public DeepNullTier getTier() {
        return tier;
    }

    public DeepNullItemHandler getHandler() {
        return handler;
    }

    public Hand getHand() {
        return hand;
    }

    // ---- Storage controls (main line): shortcut actions and the custom extraction editor ----
    private long lastStorageActionNonce = Long.MIN_VALUE;
    private long extractionEditId = Long.MIN_VALUE;
    private long lastExtractionEditId = Long.MIN_VALUE;
    private List<ExtractionSnapshot> extractionSnapshots = Collections.emptyList();

    public boolean hasCurrentSourceIdentity() {
        return stillValid(menuPlayer);
    }

    private boolean isStorageSlot(int slot) {
        return slot >= 0 && slot < tier.slots();
    }

    public boolean acceptStorageActionNonce(long nonce) {
        if (nonce <= lastStorageActionNonce) return false;
        lastStorageActionNonce = nonce;
        return true;
    }

    public boolean selectStorageSlot(int slot) {
        if (!isStorageSlot(slot) || handler.getStackInSlot(slot).isEmpty()) return false;
        if (!(handler.getOwner().getItem() instanceof DeepNullItem)) return false;
        handler.getOwner().getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, slot);
        return true;
    }

    public boolean cycleExtractionMode(int slot, boolean forward) {
        if (!isStorageSlot(slot) || handler.getStackInSlot(slot).isEmpty()) return false;
        handler.cycleExtractionMode(slot, forward);
        return true;
    }

    public boolean moveStorageSlot(int fromSlot, int toSlot) {
        return isStorageSlot(fromSlot) && isStorageSlot(toSlot) && handler.moveSlot(fromSlot, toSlot);
    }

    public boolean mergeStorageSlot(int fromSlot, int toSlot) {
        return isStorageSlot(fromSlot) && isStorageSlot(toSlot) && handler.mergeSlot(fromSlot, toSlot);
    }

    public boolean compactItemStorage() {
        return handler.compactItemSlots();
    }

    /** Clear voids the slot's contents, as on the main line (the screen asks for two clicks first). */
    public boolean clearStorageSlot(int slot) {
        if (!isStorageSlot(slot) || handler.getStackInSlot(slot).isEmpty()) return false;
        handler.setStackInSlot(slot, ItemStack.EMPTY);
        return true;
    }

    public boolean beginExtractionEdit(long editId, int slot, boolean applyAll) {
        if (editId <= lastExtractionEditId || !hasCurrentSourceIdentity() || !isStorageSlot(slot)
                || handler.getStackInSlot(slot).isEmpty()) {
            return false;
        }
        List<ExtractionSnapshot> snapshots = new ArrayList<>();
        for (int target = 0; target < handler.getSlots(); target++) {
            ItemStack stack = handler.getStackInSlot(target);
            if (stack.isEmpty() || (!applyAll && target != slot)) continue;
            ItemStack identity = stack.copy();
            identity.setCount(1);
            snapshots.add(new ExtractionSnapshot(target, identity, handler.getExtractionMode(target),
                    handler.getExtractionMode(target) == ItemExtractionMode.CUSTOM ? handler.getExtractionMinimum(target) : 0));
        }
        if (snapshots.isEmpty()) return false;
        extractionEditId = editId;
        lastExtractionEditId = editId;
        extractionSnapshots = Collections.unmodifiableList(snapshots);
        return true;
    }

    public boolean setExtractionEdit(long editId, ItemExtractionMode mode, int customAmount) {
        if (!hasExtractionEdit(editId) || mode == null) return false;
        if (!isExtractionSourceValid()) {
            invalidateExtractionEdit();
            return false;
        }
        for (ExtractionSnapshot snapshot : extractionSnapshots) {
            handler.setExtractionSetting(snapshot.slot, mode, customAmount);
        }
        return true;
    }

    /** The slots the open extraction edit changes, for syncing their settings back to the client. */
    public List<Integer> extractionEditSlots() {
        List<Integer> slots = new ArrayList<Integer>(extractionSnapshots.size());
        for (ExtractionSnapshot snapshot : extractionSnapshots) slots.add(snapshot.slot);
        return slots;
    }

    /** Client side: takes the server's extraction settings so the screen and Info tab show what was applied. */
    public void acceptExtractionSettings(int[] slots, int[] modeIds, int[] amounts) {
        for (int i = 0; i < slots.length && i < modeIds.length && i < amounts.length; i++) {
            ItemExtractionMode mode = ItemExtractionMode.byProtocolId(modeIds[i]);
            if (mode != null && slots[i] >= 0 && slots[i] < handler.getSlots()) handler.setExtractionSetting(slots[i], mode, amounts[i]);
        }
    }

    public boolean undoExtractionEdit(long editId) {
        if (!hasExtractionEdit(editId)) return false;
        if (!isExtractionSourceValid()) {
            invalidateExtractionEdit();
            return false;
        }
        for (ExtractionSnapshot snapshot : extractionSnapshots) {
            handler.setExtractionSetting(snapshot.slot, snapshot.mode, snapshot.customAmount);
        }
        return true;
    }

    public boolean invalidateExtractionEdit(long editId) {
        if (extractionEditId != editId) return false;
        invalidateExtractionEdit();
        return true;
    }

    private boolean hasExtractionEdit(long editId) {
        return extractionEditId == editId && !extractionSnapshots.isEmpty();
    }

    private boolean isExtractionSourceValid() {
        if (!hasCurrentSourceIdentity()) return false;
        for (ExtractionSnapshot snapshot : extractionSnapshots) {
            ItemStack current = handler.getStackInSlot(snapshot.slot);
            if (current.isEmpty() || !ItemStack.isSame(current, snapshot.identity)
                    || !ItemStack.tagMatches(current, snapshot.identity)) {
                return false;
            }
        }
        return true;
    }

    private void invalidateExtractionEdit() {
        extractionEditId = Long.MIN_VALUE;
        extractionSnapshots = Collections.emptyList();
    }

    private static final class ExtractionSnapshot {
        final int slot;
        final ItemStack identity;
        final ItemExtractionMode mode;
        final int customAmount;

        ExtractionSnapshot(int slot, ItemStack identity, ItemExtractionMode mode, int customAmount) {
            this.slot = slot;
            this.identity = identity;
            this.mode = mode;
            this.customAmount = customAmount;
        }
    }

    @Override
    public void addSlotListener(IContainerListener listener) {
        super.addSlotListener(listener);
        if (listener instanceof ServerPlayerEntity) syncExtended((ServerPlayerEntity) listener, true);
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (dockPos != null && !menuPlayer.level.isClientSide) {
            TileEntity dock = menuPlayer.level.getBlockEntity(dockPos);
            if (dock instanceof DeepNullDockBlockEntity) ((DeepNullDockBlockEntity) dock).markNullChanged();
        }
        if (menuPlayer instanceof ServerPlayerEntity) syncExtended((ServerPlayerEntity) menuPlayer, false);
    }

    private void syncExtended(ServerPlayerEntity player, boolean force) {
        for (int slot = 0; slot < tier.slots(); slot++) {
            ItemStack current = handler.getStackInSlot(slot);
            if (force || !ItemStack.matches(lastExtended.get(slot), current)) {
                lastExtended.set(slot, current.copy());
                DeepNullNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                        new ExtendedSlotPacket(containerId, slot, current));
            }
        }
    }

    @Override
    public ItemStack clicked(int slotId, int button, ClickType clickType, PlayerEntity player) {
        if (slotId >= 0 && slotId < tier.slots()) {
            if (clickType == ClickType.PICKUP) {
                ItemStack carried = player.inventory.getCarried();
                ItemStack stored = handler.getStackInSlot(slotId);
                if (carried.isEmpty()) {
                    int limit = stored.isEmpty() ? 0 : stored.getMaxStackSize();
                    // Right-click takes half of what is stored; endless Creative storage counts as one stack.
                    // Rounded up without adding first: a full Emerald slot holds Integer.MAX_VALUE.
                    int available = tier.creative() ? limit : stored.getCount();
                    int amount = button == 0 ? limit : Math.min(limit, available - available / 2);
                    player.inventory.setCarried(handler.extractItem(slotId, amount, false));
                } else {
                    int amount = button == 0 ? carried.getCount() : 1;
                    ItemStack offered = carried.copy();
                    offered.setCount(amount);
                    ItemStack remainder = handler.insertItem(slotId, offered, false);
                    int inserted = amount - remainder.getCount();
                    if (inserted > 0) carried.shrink(inserted);
                }
                return ItemStack.EMPTY;
            }
            if (clickType == ClickType.THROW) {
                if ((button != 0 && button != 1) || !player.inventory.getCarried().isEmpty()) return ItemStack.EMPTY;
                ItemStack stored = handler.getStackInSlot(slotId);
                ItemStack dropped = handler.extractItem(slotId, button == 0 ? 1 : stored.getMaxStackSize(), false);
                if (!dropped.isEmpty()) player.drop(dropped, true);
                return ItemStack.EMPTY;
            }
            if (clickType == ClickType.SWAP) {
                swapWithHotbar(slotId, button, player);
                return ItemStack.EMPTY;
            }
            if (clickType == ClickType.QUICK_CRAFT || clickType == ClickType.PICKUP_ALL) {
                return ItemStack.EMPTY;
            }
        }
        return super.clicked(slotId, button, clickType, player);
    }

    /**
     * Number keys (and the off-hand key) over a storage slot, docked or held (main line). The player gets what the
     * slot can give past its keep amount, and the item they held goes into the Null; if it can't all go in, nothing
     * moves. The open Null itself is never moved.
     */
    private void swapWithHotbar(int slotId, int button, PlayerEntity player) {
        PlayerInventory inventory = player.inventory;
        if (button != 40 && (button < 0 || button >= 9)) return;
        if (dockPos == null && button == (hand == Hand.OFF_HAND ? 40 : inventory.selected)) return;
        ItemStack held = inventory.getItem(button);
        ItemStack out = handler.getExtractableStackInSlot(slotId);
        if (held.isEmpty()) {
            if (out.isEmpty()) return;
            inventory.setItem(button, handler.extractItem(slotId, out.getCount(), false));
        } else if (out.isEmpty()) {
            if (!handler.getStackInSlot(slotId).isEmpty()) return;
            inventory.setItem(button, handler.insertItem(slotId, held.copy(), false));
        } else {
            if (ItemStack.isSame(held, out) && ItemStack.tagMatches(held, out)) return;
            if (!fitsInNull(held)) return;
            ItemStack taken = handler.extractItem(slotId, out.getCount(), false);
            handler.insertMatching(held.copy(), true);
            inventory.setItem(button, taken);
        }
        broadcastChanges();
    }

    private boolean fitsInNull(ItemStack stack) {
        ItemStack remainder = stack.copy();
        for (int pass = 0; pass < 2 && !remainder.isEmpty(); pass++) {
            for (int i = 0; i < handler.getSlots() && !remainder.isEmpty(); i++) {
                if (handler.getStackInSlot(i).isEmpty() == (pass == 0)) continue;
                remainder = handler.insertItem(i, remainder, true);
            }
        }
        return remainder.isEmpty();
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        if (dockPos != null) {
            TileEntity tile = player.level.getBlockEntity(dockPos);
            return tile instanceof DeepNullDockBlockEntity
                    && ((DeepNullDockBlockEntity) tile).getNull() == handler.getOwner()
                    && player.distanceToSqr(dockPos.getX() + 0.5D, dockPos.getY() + 0.5D, dockPos.getZ() + 0.5D) <= 64.0D;
        }
        ItemStack held = player.getItemInHand(hand);
        return held.getItem() instanceof DeepNullItem && ((DeepNullItem) held.getItem()).getTier() == tier;
    }

    @Override
    public ItemStack quickMoveStack(PlayerEntity player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return result;
        ItemStack source = slot.getItem();
        result = source.copy();
        int storageSlots = tier.slots();
        if (index < storageSlots) {
            // Shift-click takes what the slot's extraction mode allows, one stack at a time (main line).
            ItemStack movable = handler.getExtractableStackInSlot(index);
            if (movable.isEmpty()) return ItemStack.EMPTY;
            ItemStack remaining = movable.copy();
            if (!moveItemStackTo(remaining, storageSlots, slots.size(), true)) return ItemStack.EMPTY;
            int moved = movable.getCount() - remaining.getCount();
            if (moved <= 0) return ItemStack.EMPTY;
            handler.extractItem(index, moved, false);
            slot.setChanged();
            return ItemStack.EMPTY;
        } else {
            // Merge into a slot already holding the item before opening a new one: vanilla
            // merging stops at 64, so a full-stack slot would look full (main line inserts by match).
            ItemStack remainder = handler.insertMatching(source.copy(), true);
            if (remainder.getCount() == source.getCount()) return ItemStack.EMPTY;
            source.setCount(remainder.getCount());
        }
        if (source.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return result;
    }
}
