package dev.deepdaddyttv.deepnullreforged.controller;

import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;

/**
 * One storage over every active member's own dock storage. Slots run through the members in priority order. The
 * controller keeps nothing itself: every insert and extract is the member dock's own, so Keep amounts, extraction
 * modes, filters and the matching-slot-first insert all hold, and each dock snapshots its Ender channel.
 */
final class ControllerResourceHandler<T extends TransferVariant<?>> implements SlottedStorage<T> {
    /** A member's storage and whether the controller may take from it. */
    record Part<T extends TransferVariant<?>>(SlottedStorage<T> handler, boolean mayExtract) {
    }

    private final Supplier<List<Part<T>>> parts;

    ControllerResourceHandler(Supplier<List<Part<T>>> parts) {
        this.parts = parts;
    }

    @Override
    public int getSlotCount() {
        int total = 0;
        for (Part<T> part : parts.get()) {
            total += part.handler().getSlotCount();
        }
        return total;
    }

    @Override
    public SingleSlotStorage<T> getSlot(int index) {
        int offset = index;
        for (Part<T> part : parts.get()) {
            int size = part.handler().getSlotCount();
            if (offset < size) {
                SingleSlotStorage<T> slot = part.handler().getSlot(offset);
                return part.mayExtract() ? slot : new InsertOnlySlot<>(slot);
            }
            offset -= size;
        }
        throw new IndexOutOfBoundsException(index);
    }

    /** Members already holding the resource first, then the rest, each in priority order. */
    @Override
    public long insert(T resource, long maxAmount, TransactionContext transaction) {
        if (resource.isBlank() || maxAmount <= 0) {
            return 0;
        }
        List<Part<T>> members = parts.get();
        long inserted = 0;
        for (int pass = 0; pass < 2 && inserted < maxAmount; pass++) {
            for (Part<T> part : members) {
                if (holds(part.handler(), resource) != (pass == 0)) {
                    continue;
                }
                inserted += part.handler().insert(resource, maxAmount - inserted, transaction);
                if (inserted >= maxAmount) {
                    break;
                }
            }
        }
        return inserted;
    }

    @Override
    public long extract(T resource, long maxAmount, TransactionContext transaction) {
        if (resource.isBlank() || maxAmount <= 0) {
            return 0;
        }
        long extracted = 0;
        for (Part<T> part : parts.get()) {
            if (!part.mayExtract()) {
                continue;
            }
            extracted += part.handler().extract(resource, maxAmount - extracted, transaction);
            if (extracted >= maxAmount) {
                break;
            }
        }
        return extracted;
    }

    @Override
    public Iterator<StorageView<T>> iterator() {
        List<StorageView<T>> views = new ArrayList<>();
        int count = getSlotCount();
        for (int index = 0; index < count; index++) {
            views.add(getSlot(index));
        }
        return views.iterator();
    }

    private static <T extends TransferVariant<?>> boolean holds(SlottedStorage<T> handler, T resource) {
        for (int index = 0; index < handler.getSlotCount(); index++) {
            SingleSlotStorage<T> slot = handler.getSlot(index);
            if (!slot.isResourceBlank() && slot.getResource().equals(resource) && slot.getAmount() > 0) {
                return true;
            }
        }
        return false;
    }

    /** A member slot the controller may fill but not take from. */
    private record InsertOnlySlot<T>(SingleSlotStorage<T> delegate) implements SingleSlotStorage<T> {
        @Override
        public long insert(T resource, long maxAmount, TransactionContext transaction) {
            return delegate.insert(resource, maxAmount, transaction);
        }

        @Override
        public long extract(T resource, long maxAmount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public boolean supportsExtraction() {
            return false;
        }

        @Override
        public boolean isResourceBlank() {
            return delegate.isResourceBlank();
        }

        @Override
        public T getResource() {
            return delegate.getResource();
        }

        @Override
        public long getAmount() {
            return delegate.getAmount();
        }

        @Override
        public long getCapacity() {
            return delegate.getCapacity();
        }
    }
}
