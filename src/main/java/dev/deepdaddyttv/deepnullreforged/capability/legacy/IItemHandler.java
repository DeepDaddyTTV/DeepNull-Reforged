package dev.deepdaddyttv.deepnullreforged.capability.legacy;

import net.minecraft.world.item.ItemStack;

/** A slot-based item inventory. Inserts and extracts return what did not fit or what was taken. */
public interface IItemHandler {
    int getSlots();

    ItemStack getStackInSlot(int slot);

    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

    ItemStack extractItem(int slot, int amount, boolean simulate);

    int getSlotLimit(int slot);

    boolean isItemValid(int slot, ItemStack stack);
}
