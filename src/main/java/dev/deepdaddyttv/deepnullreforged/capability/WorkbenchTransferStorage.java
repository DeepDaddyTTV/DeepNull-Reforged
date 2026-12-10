package dev.deepdaddyttv.deepnullreforged.capability;

import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.compat.transfer.SlottedStorage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * Fabric Transfer API view of the Null Workbench's automation slots (crafting inputs in, output out), so hoppers
 * and pipes on either half of the Workbench reach it. Every change is journaled as a copy of the automation
 * slots, so an aborted transaction puts them back.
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

    private static int clampInt(long value) {
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, value));
    }

    private final class Journal extends SnapshotParticipant<List<ItemStack>> {
        @Override
        protected List<ItemStack> createSnapshot() {
            List<ItemStack> stacks = new ArrayList<>();
            for (int slot = 0; slot < handler().getSlots(); slot++) {
                stacks.add(handler().getStackInSlot(slot).copy());
            }
            return stacks;
        }

        @Override
        protected void readSnapshot(List<ItemStack> snapshot) {
            if (handler() instanceof IItemHandlerModifiable modifiable) {
                for (int slot = 0; slot < snapshot.size(); slot++) {
                    if (!ItemStack.matches(modifiable.getStackInSlot(slot), snapshot.get(slot))) {
                        modifiable.setStackInSlot(slot, snapshot.get(slot).copy());
                    }
                }
            }
        }
    }

    private final class Slot implements SingleSlotStorage<ItemVariant> {
        private final int slot;

        private Slot(int slot) {
            this.slot = slot;
        }

        private boolean valid() {
            return slot >= 0 && slot < handler().getSlots();
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource.isBlank() || maxAmount <= 0 || !valid()) {
                return 0;
            }
            ItemStack offered = resource.toStack(clampInt(maxAmount));
            int accepted = offered.getCount() - handler().insertItem(slot, offered, true).getCount();
            if (accepted <= 0) {
                return 0;
            }
            journal.updateSnapshots(transaction);
            return accepted - handler().insertItem(slot, offered.copyWithCount(accepted), false).getCount();
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource.isBlank() || maxAmount <= 0 || !valid() || !resource.matches(handler().getStackInSlot(slot))) {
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
            return getResource().isBlank();
        }

        @Override
        public ItemVariant getResource() {
            return valid() ? ItemVariant.of(handler().getStackInSlot(slot)) : ItemVariant.blank();
        }

        @Override
        public long getAmount() {
            return valid() ? handler().getStackInSlot(slot).getCount() : 0;
        }

        @Override
        public long getCapacity() {
            return valid() ? handler().getSlotLimit(slot) : 0;
        }
    }
}
