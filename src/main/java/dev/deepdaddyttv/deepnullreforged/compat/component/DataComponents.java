package dev.deepdaddyttv.deepnullreforged.compat.component;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;

/** NBT-backed stand-ins for the data components DeepNull reads and writes. */
public final class DataComponents {
    /** The stack's whole NBT tag. */
    public static final DataComponentType<CustomData> CUSTOM_DATA = new DataComponentType<>(
            "custom_data",
            stack -> stack.hasTag() && !stack.getTag().isEmpty() ? CustomData.of(stack.getTag()) : null,
            (stack, data) -> stack.setTag(data == null || data.isEmpty() ? null : data.copyTag())
    );

    public static final DataComponentType<Component> CUSTOM_NAME = new DataComponentType<>(
            "custom_name",
            stack -> stack.hasCustomHoverName() ? stack.getHoverName() : null,
            (stack, name) -> {
                if (name == null) {
                    stack.resetHoverName();
                } else {
                    stack.setHoverName(name);
                }
            }
    );

    public static final DataComponentType<FoodProperties> FOOD = new DataComponentType<>(
            "food",
            stack -> stack.getItem().getFoodProperties(),
            (stack, food) -> {
                throw new UnsupportedOperationException("Food cannot be set on an item stack in 1.20.1");
            }
    );

    /** 1.20.1 has no per-stack max size; reads give the item's max, writes are ignored. */
    public static final DataComponentType<Integer> MAX_STACK_SIZE = new DataComponentType<>(
            "max_stack_size",
            stack -> stack.getMaxStackSize(),
            (stack, size) -> {
            }
    );

    private DataComponents() {
    }

    static CompoundTag copyOrEmpty(CompoundTag tag) {
        return tag == null ? new CompoundTag() : tag.copy();
    }
}
