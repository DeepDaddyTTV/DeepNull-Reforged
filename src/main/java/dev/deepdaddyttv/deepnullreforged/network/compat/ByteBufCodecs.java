package dev.deepdaddyttv.deepnullreforged.network.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

public final class ByteBufCodecs {
    public static final StreamCodec<FriendlyByteBuf, Integer> VAR_INT = StreamCodec.of(FriendlyByteBuf::writeVarInt, FriendlyByteBuf::readVarInt);
    public static final StreamCodec<FriendlyByteBuf, Long> VAR_LONG = StreamCodec.of(FriendlyByteBuf::writeVarLong, FriendlyByteBuf::readVarLong);
    public static final StreamCodec<FriendlyByteBuf, Boolean> BOOL = StreamCodec.of(FriendlyByteBuf::writeBoolean, FriendlyByteBuf::readBoolean);
    public static final StreamCodec<FriendlyByteBuf, String> STRING_UTF8 = StreamCodec.of(FriendlyByteBuf::writeUtf, FriendlyByteBuf::readUtf);

    /** Item stack with full tag and an int count, so stacks above 127 survive the trip. */
    public static final StreamCodec<FriendlyByteBuf, ItemStack> OPTIONAL_ITEM_STACK = StreamCodec.of(ByteBufCodecs::writeItem, ByteBufCodecs::readItem);
    public static final StreamCodec<FriendlyByteBuf, List<ItemStack>> OPTIONAL_ITEM_STACK_LIST = StreamCodec.of(
            (buffer, list) -> {
                buffer.writeVarInt(list.size());
                for (ItemStack stack : list) {
                    writeItem(buffer, stack);
                }
            },
            buffer -> {
                int size = buffer.readVarInt();
                List<ItemStack> list = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    list.add(readItem(buffer));
                }
                return list;
            });
    public static final StreamCodec<FriendlyByteBuf, FluidStack> OPTIONAL_FLUID_STACK = StreamCodec.of(
            (buffer, stack) -> buffer.writeFluidStack(stack == null ? FluidStack.EMPTY : stack),
            FriendlyByteBuf::readFluidStack);
    public static final StreamCodec<FriendlyByteBuf, BlockPos> BLOCK_POS = StreamCodec.of(FriendlyByteBuf::writeBlockPos, FriendlyByteBuf::readBlockPos);
    public static final StreamCodec<FriendlyByteBuf, ResourceLocation> RESOURCE_LOCATION = StreamCodec.of(FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::readResourceLocation);

    public static void writeItem(FriendlyByteBuf buffer, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            buffer.writeVarInt(0);
            return;
        }
        buffer.writeVarInt(stack.getCount());
        buffer.writeItemStack(stack.copyWithCount(1), false);
    }

    public static ItemStack readItem(FriendlyByteBuf buffer) {
        int count = buffer.readVarInt();
        if (count <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = buffer.readItem();
        if (!stack.isEmpty()) {
            stack.setCount(count);
        }
        return stack;
    }

    private ByteBufCodecs() {
    }
}
