package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import java.util.Optional;

/** Item and fluid NBT helpers shaped like the later registry-aware save and parse calls. */
public final class Stacks {
    private static final String COUNT = "Count";

    private Stacks() {
    }

    /** Saves a stack, keeping counts above 127 that the 1.19 byte Count field would truncate. */
    public static CompoundTag save(ItemStack stack) {
        if (stack.isEmpty()) {
            return new CompoundTag();
        }
        CompoundTag tag = stack.save(new CompoundTag());
        if (stack.getCount() > Byte.MAX_VALUE) {
            tag.putInt(COUNT, stack.getCount());
        }
        return tag;
    }

    public static ItemStack parseOptional(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = ItemStack.of(tag);
        if (!stack.isEmpty() && tag.contains(COUNT, Tag.TAG_INT)) {
            stack.setCount(tag.getInt(COUNT));
        }
        return stack;
    }

    public static Optional<ItemStack> parse(CompoundTag tag) {
        ItemStack stack = parseOptional(tag);
        return stack.isEmpty() ? Optional.empty() : Optional.of(stack);
    }

    public static CompoundTag saveFluid(FluidStack stack) {
        return stack.isEmpty() ? new CompoundTag() : stack.writeToNBT(new CompoundTag());
    }

    public static FluidStack parseFluid(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return FluidStack.EMPTY;
        }
        return FluidStack.loadFluidStackFromNBT(tag);
    }

    /** Copies a stack onto another item, keeping its count and tag. */
    public static ItemStack transmuteCopy(ItemStack stack, net.minecraft.world.level.ItemLike item) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = new ItemStack(item, stack.getCount());
        if (stack.getTag() != null) {
            copy.setTag(stack.getTag().copy());
        }
        return copy;
    }

    public static ItemStack copyWithCount(ItemStack stack, int count) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = stack.copy();
        copy.setCount(count);
        return copy;
    }

    public static FluidStack copyWithAmount(FluidStack stack, int amount) {
        if (stack.isEmpty()) {
            return FluidStack.EMPTY;
        }
        FluidStack copy = stack.copy();
        copy.setAmount(amount);
        return copy;
    }

    public static dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical copyWithAmount(
            dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical stack, long amount) {
        return stack.copyWithAmount(amount);
    }

    /** Same item, ignoring count and tag. */
    public static boolean isSameItem(ItemStack first, ItemStack second) {
        return first.getItem() == second.getItem();
    }

    /** Same item and same tag, ignoring count. */
    public static boolean isSameItemSameComponents(ItemStack first, ItemStack second) {
        if (first.isEmpty() || second.isEmpty()) {
            return first.isEmpty() && second.isEmpty();
        }
        return ItemStack.isSameItemSameTags(first, second);
    }

    public static boolean isSameFluidSameComponents(FluidStack first, FluidStack second) {
        if (first.isEmpty() || second.isEmpty()) {
            return first.isEmpty() && second.isEmpty();
        }
        return first.isFluidEqual(second);
    }

    public static int hashItemAndComponents(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        int hash = stack.getItem().hashCode();
        return 31 * hash + (stack.getTag() == null ? 0 : stack.getTag().hashCode());
    }
}
