package dev.deepdaddyttv.deepnullreforged.compat;

import com.google.common.collect.MapMaker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Immutable view of an ItemStack's NBT tag, shaped like the later CustomData component so the
 * shared storage code keeps one form across loaders. Every write replaces the stack's tag with a
 * fresh copy, so wrapper identity changes exactly when the stored data changes.
 */
public final class CustomData {
    public static final CustomData EMPTY = new CustomData(new CompoundTag());
    private static final Map<CompoundTag, CustomData> VIEWS = new MapMaker().weakKeys().makeMap();
    /** Vanilla keys that live in the same tag on 1.19; they are kept on writes and hidden from reads. */
    private static final Set<String> VANILLA_KEYS = Set.of("display", "Enchantments", "StoredEnchantments",
            "Damage", "RepairCost", "Unbreakable", "HideFlags", "AttributeModifiers", "CanDestroy", "CanPlaceOn");

    private final CompoundTag tag;

    private CustomData(CompoundTag tag) {
        this.tag = tag;
    }

    public static CustomData of(CompoundTag tag) {
        return new CustomData(tag.copy());
    }

    /** Returns the stack's data, or null when it carries no tag. */
    public static CustomData get(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return null;
        }
        return VIEWS.computeIfAbsent(tag, CustomData::view);
    }

    private static CustomData view(CompoundTag tag) {
        boolean hasVanilla = false;
        for (String key : VANILLA_KEYS) {
            if (tag.contains(key)) {
                hasVanilla = true;
                break;
            }
        }
        if (!hasVanilla) {
            return new CustomData(tag);
        }
        CompoundTag filtered = tag.copy();
        VANILLA_KEYS.forEach(filtered::remove);
        return new CustomData(filtered);
    }

    public static CustomData getOrEmpty(ItemStack stack) {
        CustomData data = get(stack);
        return data == null ? EMPTY : data;
    }

    public static void set(ItemStack stack, CustomData data) {
        CompoundTag copy = data == null ? new CompoundTag() : data.tag.copy();
        VANILLA_KEYS.forEach(copy::remove);
        CompoundTag previous = stack.getTag();
        if (previous != null) {
            for (String key : VANILLA_KEYS) {
                if (previous.contains(key)) {
                    copy.put(key, previous.get(key).copy());
                }
            }
        }
        stack.setTag(copy.isEmpty() ? null : copy);
    }

    public static void remove(ItemStack stack) {
        set(stack, EMPTY);
    }

    public static void update(ItemStack stack, Consumer<CompoundTag> updater) {
        CompoundTag copy = getOrEmpty(stack).copyTag();
        updater.accept(copy);
        set(stack, new CustomData(copy));
    }

    public CompoundTag copyTag() {
        return tag.copy();
    }

    /** Direct read access; callers must not mutate the returned tag. */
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
        return other == this || other instanceof CustomData data && tag.equals(data.tag);
    }

    @Override
    public int hashCode() {
        return tag.hashCode();
    }

    @Override
    public String toString() {
        return tag.toString();
    }
}
