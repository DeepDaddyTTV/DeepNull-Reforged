package dev.deepdaddyttv.deepnullreforged.capability.legacy;

import net.minecraft.world.item.ItemStack;

/** Small helpers over {@link IItemHandler}. */
public final class ItemHandlerHelper {
    private ItemHandlerHelper() {
    }

    /** Inserts into each slot in order and returns what did not fit. */
    public static ItemStack insertItem(IItemHandler handler, ItemStack stack, boolean simulate) {
        if (handler == null || stack.isEmpty()) {
            return stack;
        }
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            stack = handler.insertItem(slot, stack, simulate);
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
        }
        return stack;
    }
}
