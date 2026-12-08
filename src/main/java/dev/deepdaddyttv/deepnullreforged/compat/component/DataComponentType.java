package dev.deepdaddyttv.deepnullreforged.compat.component;

import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Stand-in for the 1.20.5+ data component types DeepNull uses. Each type reads and writes the
 * matching part of the stack's NBT.
 */
public final class DataComponentType<T> {
    private final String name;
    private final Function<ItemStack, @Nullable T> getter;
    private final BiConsumer<ItemStack, @Nullable T> setter;

    DataComponentType(String name, Function<ItemStack, @Nullable T> getter, BiConsumer<ItemStack, @Nullable T> setter) {
        this.name = name;
        this.getter = getter;
        this.setter = setter;
    }

    public @Nullable T get(ItemStack stack) {
        return getter.apply(stack);
    }

    public void set(ItemStack stack, @Nullable T value) {
        setter.accept(stack, value);
    }

    @Override
    public String toString() {
        return name;
    }
}
