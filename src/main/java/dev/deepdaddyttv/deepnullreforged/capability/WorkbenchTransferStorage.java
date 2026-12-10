package dev.deepdaddyttv.deepnullreforged.capability;

import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.compat.items.IItemHandler;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.item.ItemStack;

/**
 * Fabric Transfer API view of the Null Workbench's automation slots (the craft inputs and the output), registered
 * on both halves of the Workbench so hoppers and pipes reach it from either one. Changes are journaled, so an
 * aborted transaction restores the slots and the craft progress.
 */
public final class WorkbenchTransferStorage implements SlottedStorage<ItemVariant> {
    private final NullWorkbenchBlockEntity workbench;
    private final Journal journal = new Journal();

    public WorkbenchTransferStorage(NullWorkbenchBlockEntity workbench) {
        this.workbench = workbench;
    }

    private IItemHandler handler() {
        return workbench.getAutomationHandler();
    }

    private static int clampInt(long value) {
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, value));
    }

    @Override
    public int getSlotCount() {
        return handler().getSlots();
    }

    @Override
    public SingleSlotStorage<ItemVariant> getSlot(int slot) {
        return new Slot(slot);
    }

    @Override
    public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        long inserted = 0;
        for (int slot = 0; slot < getSlotCount() && inserted < maxAmount; slot++) {
            inserted += new Slot(slot).insert(resource, maxAmount - inserted, transaction);
        }
        return inserted;
    }

    @Override
    public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        long extracted = 0;
        for (int slot = 0; slot < getSlotCount() && extracted < maxAmount; slot++) {
            extracted += new Slot(slot).extract(resource, maxAmount - extracted, transaction);
        }
        return extracted;
    }

    @Override
    public Iterator<StorageView<ItemVariant>> iterator() {
        List<StorageView<ItemVariant>> views = new ArrayList<>();
        for (int slot = 0; slot < getSlotCount(); slot++) {
            views.add(new Slot(slot));
        }
        return views.iterator();
    }

    private final class Journal extends SnapshotParticipant<NullWorkbenchBlockEntity.AutomationState> {
        @Override
        protected NullWorkbenchBlockEntity.AutomationState createSnapshot() {
            return workbench.snapshotAutomationState();
        }

        @Override
        protected void readSnapshot(NullWorkbenchBlockEntity.AutomationState snapshot) {
            workbench.restoreAutomationState(snapshot);
        }

        @Override
        protected void onFinalCommit() {
            workbench.setChanged();
        }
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
            ItemStack offered = resource.toStack(clampInt(maxAmount));
            int accepted = offered.getCount() - handler().insertItem(slot, offered.copy(), true).getCount();
            if (accepted <= 0) {
                return 0;
            }
            journal.updateSnapshots(transaction);
            return accepted - handler().insertItem(slot, offered.copyWithCount(accepted), false).getCount();
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource.isBlank() || maxAmount <= 0 || !resource.matches(handler().getStackInSlot(slot))) {
                return 0;
            }
            ItemStack simulated = handler().extractItem(slot, clampInt(maxAmount), true);
            if (simulated.isEmpty() || !resource.matches(simulated)) {
                return 0;
            }
            journal.updateSnapshots(transaction);
            return handler().extractItem(slot, simulated.getCount(), false).getCount();
        }

        @Override
        public boolean isResourceBlank() {
            return handler().getStackInSlot(slot).isEmpty();
        }

        @Override
        public ItemVariant getResource() {
            return ItemVariant.of(handler().getStackInSlot(slot));
        }

        @Override
        public long getAmount() {
            return handler().getStackInSlot(slot).getCount();
        }

        @Override
        public long getCapacity() {
            return handler().getSlotLimit(slot);
        }
    }
}
