package dev.deepdaddyttv.deepnullreforged.compat.network;

import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Stand-in for the 1.20.5+ StreamCodec. Payloads keep their newer shape and are written to a
 * FriendlyByteBuf through Fabric's 1.20.1 networking.
 */
public interface StreamCodec<B extends FriendlyByteBuf, V> extends StreamDecoder<B, V>, StreamEncoder<B, V> {
    static <B extends FriendlyByteBuf, V> StreamCodec<B, V> of(StreamEncoder<B, V> encoder, StreamDecoder<B, V> decoder) {
        return new StreamCodec<>() {
            @Override
            public V decode(B buffer) {
                return decoder.decode(buffer);
            }

            @Override
            public void encode(B buffer, V value) {
                encoder.encode(buffer, value);
            }
        };
    }

    static <B extends FriendlyByteBuf, V> StreamCodec<B, V> ofMember(StreamMemberEncoder<B, V> encoder, StreamDecoder<B, V> decoder) {
        return of((buffer, value) -> encoder.encode(value, buffer), decoder);
    }

    static <B extends FriendlyByteBuf, V> StreamCodec<B, V> unit(V value) {
        return of((buffer, ignored) -> {
        }, buffer -> value);
    }

    @SuppressWarnings("unchecked")
    default <O extends FriendlyByteBuf> StreamCodec<O, V> cast() {
        return (StreamCodec<O, V>) this;
    }

    default <O> StreamCodec<B, O> map(Function<? super V, ? extends O> to, Function<? super O, ? extends V> from) {
        StreamCodec<B, V> self = this;
        return of((buffer, value) -> self.encode(buffer, from.apply(value)), buffer -> to.apply(self.decode(buffer)));
    }

    static <B extends FriendlyByteBuf, C, T1> StreamCodec<B, C> composite(
            StreamCodec<? super B, T1> codec1, Function<C, T1> getter1,
            Function<T1, C> factory
    ) {
        return of((buffer, value) -> {
            codec1.encode(buffer, getter1.apply(value));
        }, buffer -> {
            T1 v1 = codec1.decode(buffer);
            return factory.apply(v1);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2> StreamCodec<B, C> composite(
            StreamCodec<? super B, T1> codec1, Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2, Function<C, T2> getter2,
            Function2<T1, T2, C> factory
    ) {
        return of((buffer, value) -> {
            codec1.encode(buffer, getter1.apply(value));
            codec2.encode(buffer, getter2.apply(value));
        }, buffer -> {
            T1 v1 = codec1.decode(buffer);
            T2 v2 = codec2.decode(buffer);
            return factory.apply(v1, v2);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3> StreamCodec<B, C> composite(
            StreamCodec<? super B, T1> codec1, Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2, Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3, Function<C, T3> getter3,
            Function3<T1, T2, T3, C> factory
    ) {
        return of((buffer, value) -> {
            codec1.encode(buffer, getter1.apply(value));
            codec2.encode(buffer, getter2.apply(value));
            codec3.encode(buffer, getter3.apply(value));
        }, buffer -> {
            T1 v1 = codec1.decode(buffer);
            T2 v2 = codec2.decode(buffer);
            T3 v3 = codec3.decode(buffer);
            return factory.apply(v1, v2, v3);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3, T4> StreamCodec<B, C> composite(
            StreamCodec<? super B, T1> codec1, Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2, Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3, Function<C, T3> getter3,
            StreamCodec<? super B, T4> codec4, Function<C, T4> getter4,
            Function4<T1, T2, T3, T4, C> factory
    ) {
        return of((buffer, value) -> {
            codec1.encode(buffer, getter1.apply(value));
            codec2.encode(buffer, getter2.apply(value));
            codec3.encode(buffer, getter3.apply(value));
            codec4.encode(buffer, getter4.apply(value));
        }, buffer -> {
            T1 v1 = codec1.decode(buffer);
            T2 v2 = codec2.decode(buffer);
            T3 v3 = codec3.decode(buffer);
            T4 v4 = codec4.decode(buffer);
            return factory.apply(v1, v2, v3, v4);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3, T4, T5> StreamCodec<B, C> composite(
            StreamCodec<? super B, T1> codec1, Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2, Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3, Function<C, T3> getter3,
            StreamCodec<? super B, T4> codec4, Function<C, T4> getter4,
            StreamCodec<? super B, T5> codec5, Function<C, T5> getter5,
            Function5<T1, T2, T3, T4, T5, C> factory
    ) {
        return of((buffer, value) -> {
            codec1.encode(buffer, getter1.apply(value));
            codec2.encode(buffer, getter2.apply(value));
            codec3.encode(buffer, getter3.apply(value));
            codec4.encode(buffer, getter4.apply(value));
            codec5.encode(buffer, getter5.apply(value));
        }, buffer -> {
            T1 v1 = codec1.decode(buffer);
            T2 v2 = codec2.decode(buffer);
            T3 v3 = codec3.decode(buffer);
            T4 v4 = codec4.decode(buffer);
            T5 v5 = codec5.decode(buffer);
            return factory.apply(v1, v2, v3, v4, v5);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3, T4, T5, T6> StreamCodec<B, C> composite(
            StreamCodec<? super B, T1> codec1, Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2, Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3, Function<C, T3> getter3,
            StreamCodec<? super B, T4> codec4, Function<C, T4> getter4,
            StreamCodec<? super B, T5> codec5, Function<C, T5> getter5,
            StreamCodec<? super B, T6> codec6, Function<C, T6> getter6,
            Function6<T1, T2, T3, T4, T5, T6, C> factory
    ) {
        return of((buffer, value) -> {
            codec1.encode(buffer, getter1.apply(value));
            codec2.encode(buffer, getter2.apply(value));
            codec3.encode(buffer, getter3.apply(value));
            codec4.encode(buffer, getter4.apply(value));
            codec5.encode(buffer, getter5.apply(value));
            codec6.encode(buffer, getter6.apply(value));
        }, buffer -> {
            T1 v1 = codec1.decode(buffer);
            T2 v2 = codec2.decode(buffer);
            T3 v3 = codec3.decode(buffer);
            T4 v4 = codec4.decode(buffer);
            T5 v5 = codec5.decode(buffer);
            T6 v6 = codec6.decode(buffer);
            return factory.apply(v1, v2, v3, v4, v5, v6);
        });
    }

    @FunctionalInterface
    interface Function2<T1, T2, R> {
        R apply(T1 t1, T2 t2);
    }

    @FunctionalInterface
    interface Function3<T1, T2, T3, R> {
        R apply(T1 t1, T2 t2, T3 t3);
    }

    @FunctionalInterface
    interface Function4<T1, T2, T3, T4, R> {
        R apply(T1 t1, T2 t2, T3 t3, T4 t4);
    }

    @FunctionalInterface
    interface Function5<T1, T2, T3, T4, T5, R> {
        R apply(T1 t1, T2 t2, T3 t3, T4 t4, T5 t5);
    }

    @FunctionalInterface
    interface Function6<T1, T2, T3, T4, T5, T6, R> {
        R apply(T1 t1, T2 t2, T3 t3, T4 t4, T5 t5, T6 t6);
    }

    @FunctionalInterface
    interface StreamMemberEncoder<B, V> {
        void encode(V value, B buffer);
    }
}
