package dev.deepdaddyttv.deepnullreforged.capability;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import dev.deepdaddyttv.deepnullreforged.compat.transfer.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.ArrayList;
import java.util.List;

/**
 * Exposes an item handler to the Fabric Transfer API, slot by slot, for hoppers, pipes and storage mods.
 * Inserts and extracts go through the handler's own rules; an aborted transaction puts every slot back.
 */
public final class ItemHandlerSlottedStorage extends SnapshotParticipant<List<ItemStack>> implements SlottedStorage<ItemVariant> {
    private final IItemHandlerModifiable handler;
    private final Runnable onCommit;

    public ItemHandlerSlottedStorage(IItemHandlerModifiable handler, Runnable onCommit) {
        this.handler = handler;
        this.onCommit = onCommit;
    }

    @Override
    public int getSlotCount() {
        return handler.getSlots();
    }

    @Override
    public SingleSlotStorage<ItemVariant> getSlot(int slot) {
        return new Slot(slot);
    }

    @Override
    public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        long inserted = 0;
        for (int slot = 0; slot < handler.getSlots() && inserted < maxAmount; slot++) {
            inserted += new Slot(slot).insert(resource, maxAmount - inserted, transaction);
        }
        return inserted;
    }

    @Override
    public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        long extracted = 0;
        for (int slot = 0; slot < handler.getSlots() && extracted < maxAmount; slot++) {
            extracted += new Slot(slot).extract(resource, maxAmount - extracted, transaction);
        }
        return extracted;
    }

    @Override
    public java.util.Iterator<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<ItemVariant>> iterator() {
        List<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<ItemVariant>> views = new ArrayList<>();
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            views.add(new Slot(slot));
        }
        return views.iterator();
    }

    @Override
    protected List<ItemStack> createSnapshot() {
        List<ItemStack> copy = new ArrayList<>(handler.getSlots());
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            copy.add(handler.getStackInSlot(slot).copy());
        }
        return copy;
    }

    @Override
    protected void readSnapshot(List<ItemStack> snapshot) {
        for (int slot = 0; slot < snapshot.size(); slot++) {
            handler.setStackInSlot(slot, snapshot.get(slot));
        }
    }

    @Override
    protected void onFinalCommit() {
        onCommit.run();
    }

    private static int clamp(long amount) {
        return (int) Math.min(Integer.MAX_VALUE, amount);
    }

    private final class Slot implements SingleSlotStorage<ItemVariant> {
        private final int slot;

        private Slot(int slot) {
            this.slot = slot;
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource.isBlank() || maxAmount <= 0) {
                return 0;
            }
            ItemStack offered = resource.toStack(clamp(maxAmount));
            int accepted = offered.getCount() - handler.insertItem(slot, offered, true).getCount();
            if (accepted <= 0) {
                return 0;
            }
            updateSnapshots(transaction);
            return accepted - handler.insertItem(slot, resource.toStack(accepted), false).getCount();
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource.isBlank() || maxAmount <= 0 || !resource.matches(handler.getStackInSlot(slot))) {
                return 0;
            }
            ItemStack simulated = handler.extractItem(slot, clamp(maxAmount), true);
            if (simulated.isEmpty() || !resource.matches(simulated)) {
                return 0;
            }
            updateSnapshots(transaction);
            return handler.extractItem(slot, simulated.getCount(), false).getCount();
        }

        @Override
        public boolean isResourceBlank() {
            return handler.getStackInSlot(slot).isEmpty();
        }

        @Override
        public ItemVariant getResource() {
            return ItemVariant.of(handler.getStackInSlot(slot));
        }

        @Override
        public long getAmount() {
            return handler.getStackInSlot(slot).getCount();
        }

        @Override
        public long getCapacity() {
            return handler.getSlotLimit(slot);
        }
    }
}
