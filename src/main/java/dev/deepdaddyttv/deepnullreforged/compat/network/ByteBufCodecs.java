package dev.deepdaddyttv.deepnullreforged.compat.network;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Stand-in for the 1.20.5+ ByteBufCodecs, plus codecs that newer versions keep on the value classes. */
public final class ByteBufCodecs {
    public static final StreamCodec<FriendlyByteBuf, Boolean> BOOL = StreamCodec.of(FriendlyByteBuf::writeBoolean, FriendlyByteBuf::readBoolean);
    public static final StreamCodec<FriendlyByteBuf, Integer> VAR_INT = StreamCodec.of(FriendlyByteBuf::writeVarInt, FriendlyByteBuf::readVarInt);
    public static final StreamCodec<FriendlyByteBuf, Integer> INT = StreamCodec.of(FriendlyByteBuf::writeInt, FriendlyByteBuf::readInt);
    public static final StreamCodec<FriendlyByteBuf, Long> VAR_LONG = StreamCodec.of(FriendlyByteBuf::writeVarLong, FriendlyByteBuf::readVarLong);
    public static final StreamCodec<FriendlyByteBuf, Long> LONG = StreamCodec.of(FriendlyByteBuf::writeLong, FriendlyByteBuf::readLong);
    public static final StreamCodec<FriendlyByteBuf, Float> FLOAT = StreamCodec.of(FriendlyByteBuf::writeFloat, FriendlyByteBuf::readFloat);
    public static final StreamCodec<FriendlyByteBuf, Double> DOUBLE = StreamCodec.of(FriendlyByteBuf::writeDouble, FriendlyByteBuf::readDouble);
    public static final StreamCodec<FriendlyByteBuf, String> STRING_UTF8 = StreamCodec.of(FriendlyByteBuf::writeUtf, buffer -> buffer.readUtf());
    public static final StreamCodec<FriendlyByteBuf, UUID> UUID_CODEC = StreamCodec.of(FriendlyByteBuf::writeUUID, FriendlyByteBuf::readUUID);
    public static final StreamCodec<FriendlyByteBuf, Component> COMPONENT = StreamCodec.of(FriendlyByteBuf::writeComponent, FriendlyByteBuf::readComponent);
    public static final StreamCodec<FriendlyByteBuf, BlockPos> BLOCK_POS = StreamCodec.of(FriendlyByteBuf::writeBlockPos, FriendlyByteBuf::readBlockPos);
    public static final StreamCodec<FriendlyByteBuf, ResourceLocation> RESOURCE_LOCATION = StreamCodec.of(FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::readResourceLocation);
    public static final StreamCodec<FriendlyByteBuf, ItemStack> OPTIONAL_ITEM_STACK = StreamCodec.of(FriendlyByteBuf::writeItem, FriendlyByteBuf::readItem);
    public static final StreamCodec<FriendlyByteBuf, List<ItemStack>> OPTIONAL_ITEM_STACK_LIST = list(OPTIONAL_ITEM_STACK);

    private ByteBufCodecs() {
    }

    public static <B extends FriendlyByteBuf, V> StreamCodec<B, List<V>> list(StreamCodec<? super B, V> element) {
        return StreamCodec.of((buffer, values) -> {
            buffer.writeVarInt(values.size());
            for (V value : values) {
                element.encode(buffer, value);
            }
        }, buffer -> {
            int size = buffer.readVarInt();
            List<V> values = new ArrayList<>(Math.min(size, 65536));
            for (int i = 0; i < size; i++) {
                values.add(element.decode(buffer));
            }
            return values;
        });
    }

    public static <B extends FriendlyByteBuf, V, C extends java.util.Collection<V>> StreamCodec<B, C> collection(
            IntFunction<C> factory, StreamCodec<? super B, V> element) {
        return StreamCodec.of((buffer, values) -> {
            buffer.writeVarInt(values.size());
            for (V value : values) {
                element.encode(buffer, value);
            }
        }, buffer -> {
            int size = buffer.readVarInt();
            C values = factory.apply(size);
            for (int i = 0; i < size; i++) {
                values.add(element.decode(buffer));
            }
            return values;
        });
    }
}
