package dev.deepdaddyttv.deepnullreforged.platform.items;

import net.minecraft.world.item.ItemStack;

/** Slot-based item storage, matching the Forge contract used by the shared DeepNull code. */
public interface IItemHandler {
    int getSlots();

    ItemStack getStackInSlot(int slot);

    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

    ItemStack extractItem(int slot, int amount, boolean simulate);

    int getSlotLimit(int slot);

    boolean isItemValid(int slot, ItemStack stack);
}
