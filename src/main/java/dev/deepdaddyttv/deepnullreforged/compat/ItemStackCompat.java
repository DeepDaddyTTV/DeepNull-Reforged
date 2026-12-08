package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.world.item.ItemStack;

/**
 * Newer ItemStack helpers that Minecraft 1.19.2 lacks. Loom injects this interface into
 * ItemStack at compile time (fabric.mod.json "loom:injected_interfaces"), and
 * ItemStackCompatMixin applies it at runtime.
 */
public interface ItemStackCompat {
    default ItemStack copyWithCount(int count) {
        ItemStack stack = (ItemStack) (Object) this;
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = stack.copy();
        copy.setCount(count);
        return copy;
    }

    default ItemStack copyAndClear() {
        ItemStack stack = (ItemStack) (Object) this;
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = stack.copy();
        stack.setCount(0);
        return copy;
    }
}
