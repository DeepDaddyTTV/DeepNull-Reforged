package dev.deepdaddyttv.deepnullreforged.platform.transfer;

import dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandler;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;

/** Exposes an {@link IItemHandler} to Fabric's Transfer API (hoppers, pipes and other mods). */
public final class ItemHandlerStorage extends SnapshotParticipant<CompoundTag> implements Storage<ItemVariant> {
    private final Supplier<IItemHandler> handler;
    private final StorageState state;

    public ItemHandlerStorage(Supplier<IItemHandler> handler, StorageState state) {
        this.handler = handler;
        this.state = state;
    }

    @Override
    protected CompoundTag createSnapshot() {
        return state.capture();
    }

    @Override
    protected void readSnapshot(CompoundTag snapshot) {
        state.restore(snapshot);
    }

    @Override
    protected void onFinalCommit() {
        state.commit();
    }

    @Override
    public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        if (resource.isBlank() || maxAmount <= 0) return 0;
        IItemHandler items = handler.get();
        long inserted = 0;
        for (int slot = 0; slot < items.getSlots() && inserted < maxAmount; slot++) {
            int offered = (int) Math.min(Integer.MAX_VALUE, maxAmount - inserted);
            ItemStack offer = resource.toStack(offered);
            if (items.insertItem(slot, offer, true).getCount() == offered) continue;
            updateSnapshots(transaction);
            ItemStack remainder = items.insertItem(slot, offer, false);
            inserted += offered - remainder.getCount();
        }
        return inserted;
    }

    @Override
    public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        if (resource.isBlank() || maxAmount <= 0) return 0;
        IItemHandler items = handler.get();
        long extracted = 0;
        for (int slot = 0; slot < items.getSlots() && extracted < maxAmount; slot++) {
            extracted += extractFrom(items, slot, resource, maxAmount - extracted, transaction);
        }
        return extracted;
    }

    private long extractFrom(IItemHandler items, int slot, ItemVariant resource, long maxAmount, TransactionContext transaction) {
        if (!resource.matches(items.getStackInSlot(slot))) return 0;
        int wanted = (int) Math.min(Integer.MAX_VALUE, maxAmount);
        if (items.extractItem(slot, wanted, true).isEmpty()) return 0;
        updateSnapshots(transaction);
        return items.extractItem(slot, wanted, false).getCount();
    }

    @Override
    public Iterator<StorageView<ItemVariant>> iterator(TransactionContext transaction) {
        IItemHandler items = handler.get();
        List<StorageView<ItemVariant>> views = new ArrayList<StorageView<ItemVariant>>(items.getSlots());
        for (int slot = 0; slot < items.getSlots(); slot++) views.add(new SlotView(slot));
        return views.iterator();
    }

    private final class SlotView implements StorageView<ItemVariant> {
        private final int slot;

        SlotView(int slot) {
            this.slot = slot;
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            IItemHandler items = handler.get();
            return slot < items.getSlots() ? extractFrom(items, slot, resource, maxAmount, transaction) : 0;
        }

        private ItemStack stack() {
            IItemHandler items = handler.get();
            return slot < items.getSlots() ? items.getStackInSlot(slot) : ItemStack.EMPTY;
        }

        @Override
        public boolean isResourceBlank() {
            return stack().isEmpty();
        }

        @Override
        public ItemVariant getResource() {
            return ItemVariant.of(stack());
        }

        @Override
        public long getAmount() {
            return stack().getCount();
        }

        @Override
        public long getCapacity() {
            IItemHandler items = handler.get();
            return slot < items.getSlots() ? items.getSlotLimit(slot) : 0;
        }
    }
}
