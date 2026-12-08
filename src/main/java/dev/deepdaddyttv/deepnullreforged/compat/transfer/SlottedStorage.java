package dev.deepdaddyttv.deepnullreforged.compat.transfer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;

/** Stand-in for Fabric's newer SlottedStorage, kept so this code matches the newer lines. */
public interface SlottedStorage<T> extends Storage<T> {
    int getSlotCount();

    SingleSlotStorage<T> getSlot(int slot);

    default List<SingleSlotStorage<T>> getSlots() {
        List<SingleSlotStorage<T>> slots = new ArrayList<>(getSlotCount());
        for (int slot = 0; slot < getSlotCount(); slot++) {
            slots.add(getSlot(slot));
        }
        return Collections.unmodifiableList(slots);
    }
}
