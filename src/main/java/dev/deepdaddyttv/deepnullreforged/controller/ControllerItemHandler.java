package dev.deepdaddyttv.deepnullreforged.controller;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * One item handler over every active member's own dock handler. Slots run through the members in priority order. The
 * controller keeps nothing itself: every insert and extract is the member dock's own, so Keep amounts, extraction
 * modes, filters and the matching-slot-first insert all hold. What a member's filter discards is destroyed only when no
 * member stores it.
 */
final class ControllerItemHandler implements IItemHandler {
    /** A member's handler, whether the controller may take from it, and what its filter discards. The handler refuses those. */
    record Part(IItemHandler handler, boolean mayExtract, Predicate<ItemStack> discards) {
    }

    private final Supplier<List<Part>> parts;

    ControllerItemHandler(Supplier<List<Part>> parts) {
        this.parts = parts;
    }

    private record Located(Part part, int slot) {
    }

    private Located locate(int slot) {
        int offset = slot;
        for (Part part : parts.get()) {
            int size = part.handler().getSlots();
            if (offset < size) {
                return new Located(part, offset);
            }
            offset -= size;
        }
        return null;
    }

    @Override
    public int getSlots() {
        int total = 0;
        for (Part part : parts.get()) {
            total += part.handler().getSlots();
        }
        return total;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        Located at = locate(slot);
        return at == null ? ItemStack.EMPTY : at.part().handler().getStackInSlot(at.slot());
    }

    /**
     * Inserting into one slot goes to the members as a whole: members already holding the item first, then the rest,
     * each in priority order. Hoppers and pipes then never start a second stack while a member has room for it.
     * What none of them stores is destroyed if a member's filter discards it, and refused otherwise.
     */
    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return stack;
        }
        List<Part> members = parts.get();
        ItemStack remaining = stack;
        for (int pass = 0; pass < 2 && !remaining.isEmpty(); pass++) {
            for (Part part : members) {
                if (holds(part.handler(), remaining) != (pass == 0)) {
                    continue;
                }
                remaining = insertInto(part.handler(), remaining, simulate);
                if (remaining.isEmpty()) {
                    break;
                }
            }
        }
        return isDiscarded(remaining) ? ItemStack.EMPTY : remaining;
    }

    private boolean isDiscarded(ItemStack stack) {
        return !stack.isEmpty() && parts.get().stream().anyMatch(part -> part.discards().test(stack));
    }

    private static ItemStack insertInto(IItemHandler handler, ItemStack stack, boolean simulate) {
        ItemStack remaining = stack;
        for (int slot = 0; slot < handler.getSlots() && !remaining.isEmpty(); slot++) {
            remaining = handler.insertItem(slot, remaining, simulate);
        }
        return remaining;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        Located at = locate(slot);
        return at == null || !at.part().mayExtract() ? ItemStack.EMPTY : at.part().handler().extractItem(at.slot(), amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        Located at = locate(slot);
        return at == null ? 0 : at.part().handler().getSlotLimit(at.slot());
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        Located at = locate(slot);
        return at != null && (at.part().handler().isItemValid(at.slot(), stack) || at.part().discards().test(stack));
    }

    private static boolean holds(IItemHandler handler, ItemStack stack) {
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (ItemStack.isSameItemSameComponents(handler.getStackInSlot(slot), stack)) {
                return true;
            }
        }
        return false;
    }
}
