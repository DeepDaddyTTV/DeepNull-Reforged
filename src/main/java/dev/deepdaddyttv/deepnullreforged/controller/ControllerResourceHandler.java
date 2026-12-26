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
 * modes, filters and the matching-slot-first insert all hold, and each dock snapshots its Ender channel. What a member's
 * filter discards is destroyed only when no member stores it.
 */
final class ControllerResourceHandler<T extends TransferVariant<?>> implements SlottedStorage<T> {
    /** A member's storage, whether the controller may take from it, and what its filter discards. The storage refuses those. */
    record Part<T extends TransferVariant<?>>(SlottedStorage<T> handler, boolean mayExtract, Discards<T> discards) {
    }

    /** How much of an amount a member's filter destroys: nothing unless the resource is on its Discarded list. */
    @FunctionalInterface
    interface Discards<T> {
        long amount(T resource, long amount);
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
                return new MemberSlot(part, part.handler().getSlot(offset));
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
        long left = maxAmount - inserted;
        long discarded = 0;
        for (int member = 0; member < members.size() && left > 0 && discarded == 0; member++) {
            discarded = members.get(member).discards().amount(resource, left);
        }
        return inserted + discarded;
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

    /** One slot of a member. The controller only takes from it when it may extract from that member. */
    private final class MemberSlot implements SingleSlotStorage<T> {
        private final Part<T> part;
        private final SingleSlotStorage<T> delegate;

        private MemberSlot(Part<T> part, SingleSlotStorage<T> delegate) {
            this.part = part;
            this.delegate = delegate;
        }

        @Override
        public long insert(T resource, long maxAmount, TransactionContext transaction) {
            // Aimed at a Null that discards the resource: another member may still want to store it.
            return !resource.isBlank() && part.discards().amount(resource, maxAmount) > 0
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
