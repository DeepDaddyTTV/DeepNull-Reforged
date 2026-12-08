package dev.deepdaddyttv.deepnullreforged.compat;

import java.util.Objects;
import net.minecraft.world.item.ItemStack;

/** Static ItemStack helpers that newer Minecraft versions provide on ItemStack itself. */
public final class ItemStacks {
    private ItemStacks() {
    }

    /** Stand-in for ItemStack.hashItemAndComponents: hashes the item and its NBT, not the count. */
    public static int hashItemAndTag(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        return 31 * stack.getItem().hashCode() + Objects.hashCode(stack.getTag());
    }
}
