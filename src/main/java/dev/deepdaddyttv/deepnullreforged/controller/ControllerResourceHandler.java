package dev.deepdaddyttv.deepnullreforged.controller;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * One handler over every active member's own dock handler. Indexes run through the members in priority order. The
 * controller keeps nothing itself: every insert and extract is the member dock's own, so Keep amounts, extraction
 * modes, filters and the matching-slot-first insert all hold, and each dock snapshots its Ender channel. What a member's
 * filter discards is destroyed only when no member stores it.
 */
final class ControllerResourceHandler<T extends Resource> implements ResourceHandler<T> {
    /** A member's handler, whether the controller may take from it, and what its filter discards. The handler refuses those. */
    record Part<T extends Resource>(ResourceHandler<T> handler, boolean mayExtract, Predicate<T> discards) {
    }

    private final Supplier<List<Part<T>>> parts;

    ControllerResourceHandler(Supplier<List<Part<T>>> parts) {
        this.parts = parts;
    }

    private record Located<T extends Resource>(Part<T> part, int index) {
    }

    private Located<T> locate(int index) {
        int offset = index;
        for (Part<T> part : parts.get()) {
            int size = part.handler().size();
            if (offset < size) {
                return new Located<>(part, offset);
            }
            offset -= size;
        }
        return null;
    }

    @Override
    public int size() {
        int total = 0;
        for (Part<T> part : parts.get()) {
            total += part.handler().size();
        }
        return total;
    }

    @Override
    public T getResource(int index) {
        Located<T> at = locate(index);
        if (at == null) {
            throw new IndexOutOfBoundsException(index);
        }
        return at.part().handler().getResource(at.index());
    }

    @Override
    public long getAmountAsLong(int index) {
        Located<T> at = locate(index);
        return at == null ? 0 : at.part().handler().getAmountAsLong(at.index());
    }

    @Override
    public long getCapacityAsLong(int index, T resource) {
        Located<T> at = locate(index);
        return at == null ? 0 : at.part().handler().getCapacityAsLong(at.index(), resource);
    }

    @Override
    public boolean isValid(int index, T resource) {
        Located<T> at = locate(index);
        return at != null && (at.part().handler().isValid(at.index(), resource) || at.part().discards().test(resource));
    }

    @Override
    public int insert(int index, T resource, int amount, TransactionContext transaction) {
        Located<T> at = locate(index);
        if (at == null) {
            return 0;
        }
        // Aimed at a Null that discards the resource: another member may still want to store it.
        return at.part().discards().test(resource)
                ? insert(resource, amount, transaction)
                : at.part().handler().insert(at.index(), resource, amount, transaction);
    }

    @Override
    public int extract(int index, T resource, int amount, TransactionContext transaction) {
        Located<T> at = locate(index);
        return at == null || !at.part().mayExtract() ? 0 : at.part().handler().extract(at.index(), resource, amount, transaction);
    }

    /**
     * Members already holding the resource first, then the rest, each in priority order. What none of them stores is
     * destroyed if a member's filter discards it, and refused otherwise.
     */
    @Override
    public int insert(T resource, int amount, TransactionContext transaction) {
        if (resource.isEmpty() || amount <= 0) {
            return 0;
        }
        List<Part<T>> members = parts.get();
        int inserted = 0;
        for (int pass = 0; pass < 2 && inserted < amount; pass++) {
            for (Part<T> part : members) {
                if (holds(part.handler(), resource) != (pass == 0)) {
                    continue;
                }
                inserted += part.handler().insert(resource, amount - inserted, transaction);
                if (inserted >= amount) {
                    break;
                }
            }
        }
        if (inserted < amount && members.stream().anyMatch(part -> part.discards().test(resource))) {
            return amount;
        }
        return inserted;
    }

    @Override
    public int extract(T resource, int amount, TransactionContext transaction) {
        if (resource.isEmpty() || amount <= 0) {
            return 0;
        }
        int extracted = 0;
        for (Part<T> part : parts.get()) {
            if (!part.mayExtract()) {
                continue;
            }
            extracted += part.handler().extract(resource, amount - extracted, transaction);
            if (extracted >= amount) {
                break;
            }
        }
        return extracted;
    }

    private static <T extends Resource> boolean holds(ResourceHandler<T> handler, T resource) {
        for (int index = 0; index < handler.size(); index++) {
            if (handler.getResource(index).equals(resource) && handler.getAmountAsLong(index) > 0) {
                return true;
            }
        }
        return false;
    }
}
