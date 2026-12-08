package dev.deepdaddyttv.deepnullreforged.compat.transfer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Iterator;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;

/** Stand-in for Fabric's newer SlottedStorage, which the 1.19.2 and 1.18.2 Transfer APIs lack. */
public interface SlottedStorage<T> extends Storage<T> {
    int getSlotCount();

    SingleSlotStorage<T> getSlot(int slot);

    /** Views of every slot. The 1.18.2 Transfer API iterates inside a transaction; these views need none. */
    Iterator<? extends StorageView<T>> iterator();

    @Override
    default Iterator<? extends StorageView<T>> iterator(TransactionContext transaction) {
        return iterator();
    }

    default List<SingleSlotStorage<T>> getSlots() {
        List<SingleSlotStorage<T>> slots = new ArrayList<>(getSlotCount());
        for (int slot = 0; slot < getSlotCount(); slot++) {
            slots.add(getSlot(slot));
        }
        return Collections.unmodifiableList(slots);
    }
}
