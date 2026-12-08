package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/** Primitive codecs matching the later vanilla ByteBufCodecs names. */
public final class ByteBufCodecs {
    public static final StreamCodec<FriendlyByteBuf, Integer> VAR_INT = StreamCodec.of(FriendlyByteBuf::writeVarInt, FriendlyByteBuf::readVarInt);
    public static final StreamCodec<FriendlyByteBuf, Integer> INT = StreamCodec.of((b, v) -> b.writeInt(v), FriendlyByteBuf::readInt);
    public static final StreamCodec<FriendlyByteBuf, Long> VAR_LONG = StreamCodec.of(FriendlyByteBuf::writeVarLong, FriendlyByteBuf::readVarLong);
    public static final StreamCodec<FriendlyByteBuf, Long> LONG = StreamCodec.of((b, v) -> b.writeLong(v), FriendlyByteBuf::readLong);
    public static final StreamCodec<FriendlyByteBuf, Boolean> BOOL = StreamCodec.of((b, v) -> b.writeBoolean(v), FriendlyByteBuf::readBoolean);
    public static final StreamCodec<FriendlyByteBuf, String> STRING_UTF8 = StreamCodec.of(FriendlyByteBuf::writeUtf, b -> b.readUtf());
    public static final StreamCodec<FriendlyByteBuf, ResourceLocation> RESOURCE_LOCATION = StreamCodec.of(FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::readResourceLocation);
    public static final StreamCodec<FriendlyByteBuf, BlockPos> BLOCK_POS = StreamCodec.of(FriendlyByteBuf::writeBlockPos, FriendlyByteBuf::readBlockPos);
    /** Stacks of any size, including empty ones. */
    public static final StreamCodec<FriendlyByteBuf, ItemStack> ITEM_STACK = StreamCodec.of((b, v) -> b.writeItemStack(v, false), FriendlyByteBuf::readItem);
    public static final StreamCodec<FriendlyByteBuf, FluidStack> FLUID_STACK = StreamCodec.of((b, v) -> v.writeToPacket(b), FluidStack::readFromPacket);
    public static final StreamCodec<FriendlyByteBuf, java.util.List<ItemStack>> ITEM_STACK_LIST = StreamCodec.of(
            (b, list) -> {
                b.writeVarInt(list.size());
                list.forEach(stack -> b.writeItemStack(stack, false));
            },
            b -> {
                int size = b.readVarInt();
                java.util.List<ItemStack> list = new java.util.ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    list.add(b.readItem());
                }
                return list;
            });

    private ByteBufCodecs() {
    }
}
