package dev.deepdaddyttv.deepnullreforged.platform.fluids;

import net.minecraft.world.item.ItemStack;

public interface IFluidHandlerItem extends IFluidHandler {
    ItemStack getContainer();
}
