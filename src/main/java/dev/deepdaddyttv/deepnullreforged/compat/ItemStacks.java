package dev.deepdaddyttv.deepnullreforged.compat;

import java.util.Objects;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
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

    /** True when both stacks hold the same item, ignoring NBT and count (1.20+ ItemStack.isSameItem). */
    public static boolean isSameItem(ItemStack first, ItemStack second) {
        return first.getItem() == second.getItem();
    }

    /** Reads a stack written by {@link ItemStackCompat#saveOptional}; counts above 127 survive. */
    public static ItemStack parseOptional(RegistryAccess registries, CompoundTag tag) {
        return parse(tag);
    }

    public static ItemStack parse(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = ItemStack.of(tag);
        if (!stack.isEmpty() && tag.contains(LARGE_COUNT_TAG, 99)) {
            stack.setCount(tag.getInt(LARGE_COUNT_TAG));
        }
        return stack;
    }

    public static CompoundTag save(ItemStack stack) {
        CompoundTag tag = new CompoundTag();
        if (stack.isEmpty()) {
            return tag;
        }
        stack.save(tag);
        if (stack.getCount() > Byte.MAX_VALUE) {
            tag.putByte("Count", Byte.MAX_VALUE);
            tag.putInt(LARGE_COUNT_TAG, stack.getCount());
        }
        return tag;
    }

    /** 1.20.1 writes ItemStack counts as a byte; DeepNull keeps larger counts here. */
    public static final String LARGE_COUNT_TAG = "DeepNullCount";
}
