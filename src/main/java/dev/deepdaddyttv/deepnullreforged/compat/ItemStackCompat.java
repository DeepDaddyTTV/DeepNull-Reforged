package dev.deepdaddyttv.deepnullreforged.compat;

import dev.deepdaddyttv.deepnullreforged.compat.component.DataComponentType;
import java.util.function.UnaryOperator;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

/**
 * Newer ItemStack helpers that Minecraft 1.20.1 lacks. Loom injects this interface into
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

    default <T> @Nullable T get(DataComponentType<T> type) {
        return type.get((ItemStack) (Object) this);
    }

    default <T> T getOrDefault(DataComponentType<T> type, T fallback) {
        T value = get(type);
        return value == null ? fallback : value;
    }

    default boolean has(DataComponentType<?> type) {
        return get(type) != null;
    }

    default <T> @Nullable T set(DataComponentType<T> type, @Nullable T value) {
        T previous = get(type);
        type.set((ItemStack) (Object) this, value);
        return previous;
    }

    default <T> @Nullable T remove(DataComponentType<T> type) {
        return set(type, null);
    }

    default <T> @Nullable T update(DataComponentType<T> type, T fallback, UnaryOperator<T> updater) {
        return set(type, updater.apply(getOrDefault(type, fallback)));
    }

    /** Writes this stack for later {@link ItemStacks#parseOptional}; an empty stack gives an empty tag. */
    default CompoundTag saveOptional(RegistryAccess registries) {
        return ItemStacks.save((ItemStack) (Object) this);
    }

    /** A copy of this stack with another item, keeping count and NBT (1.20.5+ transmuteCopy). */
    default ItemStack transmuteCopy(ItemLike item) {
        ItemStack stack = (ItemStack) (Object) this;
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = new ItemStack(item, stack.getCount());
        if (stack.hasTag()) {
            copy.setTag(stack.getTag().copy());
        }
        return copy;
    }
}
