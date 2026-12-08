package dev.deepdaddyttv.deepnullreforged.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * NBT helpers that stand in for item data components on 1.20.1. A stack's "custom data" is its whole tag here.
 * Every write sets a fresh tag object so identity-based caches see the change.
 */
public final class StackCompat {
    private static final String[] VANILLA_KEYS = {"display", "Enchantments", "RepairCost", "Damage", "Unbreakable", "HideFlags"};

    private StackCompat() {
    }

    public static CompoundTag copyCustomData(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? new CompoundTag() : tag.copy();
    }

    /** Read-only view; callers must not mutate it. */
    public static @Nullable CompoundTag customDataView(ItemStack stack) {
        return stack.getTag();
    }

    public static void setCustomData(ItemStack stack, CompoundTag tag) {
        stack.setTag(tag == null || tag.isEmpty() ? null : tag);
    }

    public static void updateCustomData(ItemStack stack, Consumer<CompoundTag> updater) {
        CompoundTag tag = copyCustomData(stack);
        updater.accept(tag);
        setCustomData(stack, tag);
    }

    /** Clears mod data but keeps vanilla display, enchantment and damage data. */
    public static void removeCustomData(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return;
        }
        CompoundTag kept = new CompoundTag();
        for (String key : VANILLA_KEYS) {
            Tag value = tag.get(key);
            if (value != null) {
                kept.put(key, value.copy());
            }
        }
        setCustomData(stack, kept);
    }

    public static ItemStack parseItem(CompoundTag tag) {
        if (tag == null || tag.isEmpty() || !tag.contains("id")) {
            return ItemStack.EMPTY;
        }
        CompoundTag copy = tag;
        // Newer saves write "count" as an int; 1.20.1 reads "Count" as a byte.
        if (!tag.contains("Count") && tag.contains("count")) {
            copy = tag.copy();
            copy.putByte("Count", (byte) Math.min(Byte.MAX_VALUE, tag.getInt("count")));
        }
        ItemStack stack = ItemStack.of(copy);
        if (tag.contains("count", Tag.TAG_INT) && !stack.isEmpty()) {
            stack.setCount(tag.getInt("count"));
        }
        return stack;
    }

    public static Optional<ItemStack> parseItemPresent(CompoundTag tag) {
        ItemStack stack = parseItem(tag);
        return stack.isEmpty() ? Optional.empty() : Optional.of(stack);
    }

    public static CompoundTag save(ItemStack stack) {
        if (stack.isEmpty()) {
            return new CompoundTag();
        }
        CompoundTag tag = stack.save(new CompoundTag());
        if (stack.getCount() > Byte.MAX_VALUE) {
            tag.putInt("count", stack.getCount());
        }
        return tag;
    }

    public static FluidStack parseFluid(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return FluidStack.EMPTY;
        }
        return FluidStack.loadFluidStackFromNBT(tag);
    }

    public static CompoundTag save(FluidStack stack) {
        if (stack.isEmpty()) {
            return new CompoundTag();
        }
        return stack.writeToNBT(new CompoundTag());
    }

    public static FluidStack withAmount(FluidStack stack, int amount) {
        if (stack.isEmpty() || amount <= 0) {
            return FluidStack.EMPTY;
        }
        FluidStack copy = stack.copy();
        copy.setAmount(amount);
        return copy;
    }

    public static boolean sameFluid(FluidStack first, FluidStack second) {
        return first.isFluidEqual(second);
    }

    public static ItemStack transmuteCopy(ItemStack stack, net.minecraft.world.level.ItemLike item) {
        ItemStack result = new ItemStack(item, stack.getCount());
        CompoundTag tag = stack.getTag();
        result.setTag(tag == null ? null : tag.copy());
        return result;
    }
}
