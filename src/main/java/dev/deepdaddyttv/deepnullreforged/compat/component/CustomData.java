package dev.deepdaddyttv.deepnullreforged.compat.component;

import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** Stand-in for the 1.20.5+ CustomData component: an immutable view of a stack's NBT. */
public final class CustomData {
    public static final CustomData EMPTY = new CustomData(new CompoundTag());

    private final CompoundTag tag;

    private CustomData(CompoundTag tag) {
        this.tag = tag;
    }

    public static CustomData of(CompoundTag tag) {
        return new CustomData(DataComponents.copyOrEmpty(tag));
    }

    public static void update(DataComponentType<CustomData> type, ItemStack stack, Consumer<CompoundTag> updater) {
        CustomData current = type.get(stack);
        CompoundTag copy = current == null ? new CompoundTag() : current.copyTag();
        updater.accept(copy);
        type.set(stack, copy.isEmpty() ? null : new CustomData(copy));
    }

    public CompoundTag copyTag() {
        return tag.copy();
    }

    /** The backing tag. Callers must not modify it. */
    public CompoundTag getUnsafe() {
        return tag;
    }

    public boolean isEmpty() {
        return tag.isEmpty();
    }

    public boolean contains(String key) {
        return tag.contains(key);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CustomData data && tag.equals(data.tag);
    }

    @Override
    public int hashCode() {
        return tag.hashCode();
    }

    @Override
    public String toString() {
        return "CustomData" + tag;
    }
}
