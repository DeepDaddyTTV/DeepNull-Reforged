package dev.deepdaddyttv.deepnullreforged.capability.legacy;

import net.minecraft.world.item.ItemStack;

/** A fluid handler for an item. {@link #getContainer()} returns the item as it is after any changes. */
public interface IFluidHandlerItem extends IFluidHandler {
    ItemStack getContainer();
}
