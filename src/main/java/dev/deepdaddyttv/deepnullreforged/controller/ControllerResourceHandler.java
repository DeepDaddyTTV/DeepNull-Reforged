package dev.deepdaddyttv.deepnullreforged.controller;

import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * One storage over every active member's own dock storage. Slots run through the members in priority order. The
 * controller keeps nothing itself: every insert and extract is the member dock's own, so Keep amounts, extraction
 * modes, filters and the matching-slot-first insert all hold, and each dock snapshots its Ender channel. What a member's
 * filter discards is destroyed only when no member stores it.
 */
final class ControllerResourceHandler<T extends TransferVariant<?>> implements SlottedStorage<T> {
    /**
     * A member's storage, whether the controller may take from it, the smallest amount it stores (tanks hold whole
     * millibuckets), and what its filter discards. The storage itself refuses those.
     */
    record Part<T extends TransferVariant<?>>(SlottedStorage<T> handler, boolean mayExtract, long unit, Predicate<T> discards) {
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
                return new MemberSlot(part.handler().getSlot(offset), part);
            }
            offset -= size;
        }
        throw new IndexOutOfBoundsException(index);
    }

    /**
     * Members already holding the resource first, then the rest, each in priority order. What none of them stores is
     * destroyed if a member's filter discards it, and refused otherwise.
     */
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
        if (inserted < maxAmount && members.stream().anyMatch(part -> part.discards().test(resource))
                && !storesMore(members, resource, maxAmount - inserted, transaction)) {
            return maxAmount;
        }
        return inserted;
    }

    /** Whether a member refused the rest only because it is less than the smallest amount it stores. */
    private static <T extends TransferVariant<?>> boolean storesMore(List<Part<T>> members, T resource, long rest, TransactionContext transaction) {
        for (Part<T> part : members) {
            if (rest < part.unit()) {
                try (Transaction attempt = transaction.openNested()) {
                    if (part.handler().insert(resource, part.unit(), attempt) > 0) {
                        return true;
                    }
                }
            }
        }
        return false;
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

    /** A member's slot, which the controller may be allowed to fill but not take from. */
    private final class MemberSlot implements SingleSlotStorage<T> {
        private final SingleSlotStorage<T> delegate;
        private final Part<T> part;

        private MemberSlot(SingleSlotStorage<T> delegate, Part<T> part) {
            this.delegate = delegate;
            this.part = part;
        }

        @Override
        public long insert(T resource, long maxAmount, TransactionContext transaction) {
            // Aimed at a Null that discards the resource: another member may still want to store it.
            return part.discards().test(resource)
                    ? ControllerResourceHandler.this.insert(resource, maxAmount, transaction)
                    : delegate.insert(resource, maxAmount, transaction);
        }

        @Override
        public long extract(T resource, long maxAmount, TransactionContext transaction) {
            return part.mayExtract() ? delegate.extract(resource, maxAmount, transaction) : 0;
        }

        @Override
        public boolean supportsExtraction() {
            return part.mayExtract() && delegate.supportsExtraction();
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
