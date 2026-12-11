package dev.deepdaddyttv.deepnullreforged.capability.legacy;

import net.minecraft.world.item.ItemStack;

/** An item handler whose slots can be overwritten directly. */
public interface IItemHandlerModifiable extends IItemHandler {
    void setStackInSlot(int slot, ItemStack stack);
}
