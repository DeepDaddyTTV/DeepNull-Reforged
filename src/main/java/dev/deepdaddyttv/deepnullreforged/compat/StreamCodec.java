package dev.deepdaddyttv.deepnullreforged.compat;

import com.mojang.datafixers.util.Function3;
import com.mojang.datafixers.util.Function4;
import com.mojang.datafixers.util.Function5;
import com.mojang.datafixers.util.Function6;
import com.mojang.datafixers.util.Function7;
import com.mojang.datafixers.util.Function8;
import com.mojang.datafixers.util.Function9;
import com.mojang.datafixers.util.Function10;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;

/** Minimal packet codec, shaped like the later vanilla StreamCodec, over FriendlyByteBuf. */
public interface StreamCodec<B extends FriendlyByteBuf, T> {
    T decode(B buffer);

    void encode(B buffer, T value);

    static <B extends FriendlyByteBuf, T> StreamCodec<B, T> of(BiConsumer<B, T> encoder, Function<B, T> decoder) {
        return new StreamCodec<>() {
            @Override
            public T decode(B buffer) {
                return decoder.apply(buffer);
            }

            @Override
            public void encode(B buffer, T value) {
                encoder.accept(buffer, value);
            }
        };
    }

    /** Member encoder: {@code value.write(buffer)}. */
    static <B extends FriendlyByteBuf, T> StreamCodec<B, T> ofMember(BiConsumer<T, B> encoder, Function<B, T> decoder) {
        return of((buffer, value) -> encoder.accept(value, buffer), decoder);
    }

    static <B extends FriendlyByteBuf, T> StreamCodec<B, T> unit(T instance) {
        return of((buffer, value) -> { }, buffer -> instance);
    }

    default <O> StreamCodec<B, O> map(Function<? super T, ? extends O> to, Function<? super O, ? extends T> from) {
        StreamCodec<B, T> self = this;
        return of((buffer, value) -> self.encode(buffer, from.apply(value)), buffer -> to.apply(self.decode(buffer)));
    }

    @SuppressWarnings("unchecked")
    default <S extends B> StreamCodec<S, T> cast() {
        return (StreamCodec<S, T>) this;
    }

    static <B extends FriendlyByteBuf, C, T1> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, Function<T1, C> factory) {
        return of((buffer, value) -> {
            c1.encode(buffer, g1.apply(value));
        }, buffer -> {
            T1 v1 = c1.decode(buffer);
            return factory.apply(v1);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, BiFunction<T1, T2, C> factory) {
        return of((buffer, value) -> {
            c1.encode(buffer, g1.apply(value));
            c2.encode(buffer, g2.apply(value));
        }, buffer -> {
            T1 v1 = c1.decode(buffer);
            T2 v2 = c2.decode(buffer);
            return factory.apply(v1, v2);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, Function3<T1, T2, T3, C> factory) {
        return of((buffer, value) -> {
            c1.encode(buffer, g1.apply(value));
            c2.encode(buffer, g2.apply(value));
            c3.encode(buffer, g3.apply(value));
        }, buffer -> {
            T1 v1 = c1.decode(buffer);
            T2 v2 = c2.decode(buffer);
            T3 v3 = c3.decode(buffer);
            return factory.apply(v1, v2, v3);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3, T4> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, StreamCodec<? super B, T4> c4, Function<C, T4> g4, Function4<T1, T2, T3, T4, C> factory) {
        return of((buffer, value) -> {
            c1.encode(buffer, g1.apply(value));
            c2.encode(buffer, g2.apply(value));
            c3.encode(buffer, g3.apply(value));
            c4.encode(buffer, g4.apply(value));
        }, buffer -> {
            T1 v1 = c1.decode(buffer);
            T2 v2 = c2.decode(buffer);
            T3 v3 = c3.decode(buffer);
            T4 v4 = c4.decode(buffer);
            return factory.apply(v1, v2, v3, v4);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3, T4, T5> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, StreamCodec<? super B, T4> c4, Function<C, T4> g4, StreamCodec<? super B, T5> c5, Function<C, T5> g5, Function5<T1, T2, T3, T4, T5, C> factory) {
        return of((buffer, value) -> {
            c1.encode(buffer, g1.apply(value));
            c2.encode(buffer, g2.apply(value));
            c3.encode(buffer, g3.apply(value));
            c4.encode(buffer, g4.apply(value));
            c5.encode(buffer, g5.apply(value));
        }, buffer -> {
            T1 v1 = c1.decode(buffer);
            T2 v2 = c2.decode(buffer);
            T3 v3 = c3.decode(buffer);
            T4 v4 = c4.decode(buffer);
            T5 v5 = c5.decode(buffer);
            return factory.apply(v1, v2, v3, v4, v5);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3, T4, T5, T6> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, StreamCodec<? super B, T4> c4, Function<C, T4> g4, StreamCodec<? super B, T5> c5, Function<C, T5> g5, StreamCodec<? super B, T6> c6, Function<C, T6> g6, Function6<T1, T2, T3, T4, T5, T6, C> factory) {
        return of((buffer, value) -> {
            c1.encode(buffer, g1.apply(value));
            c2.encode(buffer, g2.apply(value));
            c3.encode(buffer, g3.apply(value));
            c4.encode(buffer, g4.apply(value));
            c5.encode(buffer, g5.apply(value));
            c6.encode(buffer, g6.apply(value));
        }, buffer -> {
            T1 v1 = c1.decode(buffer);
            T2 v2 = c2.decode(buffer);
            T3 v3 = c3.decode(buffer);
            T4 v4 = c4.decode(buffer);
            T5 v5 = c5.decode(buffer);
            T6 v6 = c6.decode(buffer);
            return factory.apply(v1, v2, v3, v4, v5, v6);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3, T4, T5, T6, T7> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, StreamCodec<? super B, T4> c4, Function<C, T4> g4, StreamCodec<? super B, T5> c5, Function<C, T5> g5, StreamCodec<? super B, T6> c6, Function<C, T6> g6, StreamCodec<? super B, T7> c7, Function<C, T7> g7, Function7<T1, T2, T3, T4, T5, T6, T7, C> factory) {
        return of((buffer, value) -> {
            c1.encode(buffer, g1.apply(value));
            c2.encode(buffer, g2.apply(value));
            c3.encode(buffer, g3.apply(value));
            c4.encode(buffer, g4.apply(value));
            c5.encode(buffer, g5.apply(value));
            c6.encode(buffer, g6.apply(value));
            c7.encode(buffer, g7.apply(value));
        }, buffer -> {
            T1 v1 = c1.decode(buffer);
            T2 v2 = c2.decode(buffer);
            T3 v3 = c3.decode(buffer);
            T4 v4 = c4.decode(buffer);
            T5 v5 = c5.decode(buffer);
            T6 v6 = c6.decode(buffer);
            T7 v7 = c7.decode(buffer);
            return factory.apply(v1, v2, v3, v4, v5, v6, v7);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3, T4, T5, T6, T7, T8> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, StreamCodec<? super B, T4> c4, Function<C, T4> g4, StreamCodec<? super B, T5> c5, Function<C, T5> g5, StreamCodec<? super B, T6> c6, Function<C, T6> g6, StreamCodec<? super B, T7> c7, Function<C, T7> g7, StreamCodec<? super B, T8> c8, Function<C, T8> g8, Function8<T1, T2, T3, T4, T5, T6, T7, T8, C> factory) {
        return of((buffer, value) -> {
            c1.encode(buffer, g1.apply(value));
            c2.encode(buffer, g2.apply(value));
            c3.encode(buffer, g3.apply(value));
            c4.encode(buffer, g4.apply(value));
            c5.encode(buffer, g5.apply(value));
            c6.encode(buffer, g6.apply(value));
            c7.encode(buffer, g7.apply(value));
            c8.encode(buffer, g8.apply(value));
        }, buffer -> {
            T1 v1 = c1.decode(buffer);
            T2 v2 = c2.decode(buffer);
            T3 v3 = c3.decode(buffer);
            T4 v4 = c4.decode(buffer);
            T5 v5 = c5.decode(buffer);
            T6 v6 = c6.decode(buffer);
            T7 v7 = c7.decode(buffer);
            T8 v8 = c8.decode(buffer);
            return factory.apply(v1, v2, v3, v4, v5, v6, v7, v8);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3, T4, T5, T6, T7, T8, T9> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, StreamCodec<? super B, T4> c4, Function<C, T4> g4, StreamCodec<? super B, T5> c5, Function<C, T5> g5, StreamCodec<? super B, T6> c6, Function<C, T6> g6, StreamCodec<? super B, T7> c7, Function<C, T7> g7, StreamCodec<? super B, T8> c8, Function<C, T8> g8, StreamCodec<? super B, T9> c9, Function<C, T9> g9, Function9<T1, T2, T3, T4, T5, T6, T7, T8, T9, C> factory) {
        return of((buffer, value) -> {
            c1.encode(buffer, g1.apply(value));
            c2.encode(buffer, g2.apply(value));
            c3.encode(buffer, g3.apply(value));
            c4.encode(buffer, g4.apply(value));
            c5.encode(buffer, g5.apply(value));
            c6.encode(buffer, g6.apply(value));
            c7.encode(buffer, g7.apply(value));
            c8.encode(buffer, g8.apply(value));
            c9.encode(buffer, g9.apply(value));
        }, buffer -> {
            T1 v1 = c1.decode(buffer);
            T2 v2 = c2.decode(buffer);
            T3 v3 = c3.decode(buffer);
            T4 v4 = c4.decode(buffer);
            T5 v5 = c5.decode(buffer);
            T6 v6 = c6.decode(buffer);
            T7 v7 = c7.decode(buffer);
            T8 v8 = c8.decode(buffer);
            T9 v9 = c9.decode(buffer);
            return factory.apply(v1, v2, v3, v4, v5, v6, v7, v8, v9);
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, StreamCodec<? super B, T4> c4, Function<C, T4> g4, StreamCodec<? super B, T5> c5, Function<C, T5> g5, StreamCodec<? super B, T6> c6, Function<C, T6> g6, StreamCodec<? super B, T7> c7, Function<C, T7> g7, StreamCodec<? super B, T8> c8, Function<C, T8> g8, StreamCodec<? super B, T9> c9, Function<C, T9> g9, StreamCodec<? super B, T10> c10, Function<C, T10> g10, Function10<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, C> factory) {
        return of((buffer, value) -> {
            c1.encode(buffer, g1.apply(value));
            c2.encode(buffer, g2.apply(value));
            c3.encode(buffer, g3.apply(value));
            c4.encode(buffer, g4.apply(value));
            c5.encode(buffer, g5.apply(value));
            c6.encode(buffer, g6.apply(value));
            c7.encode(buffer, g7.apply(value));
            c8.encode(buffer, g8.apply(value));
            c9.encode(buffer, g9.apply(value));
            c10.encode(buffer, g10.apply(value));
        }, buffer -> {
            T1 v1 = c1.decode(buffer);
            T2 v2 = c2.decode(buffer);
            T3 v3 = c3.decode(buffer);
            T4 v4 = c4.decode(buffer);
            T5 v5 = c5.decode(buffer);
            T6 v6 = c6.decode(buffer);
            T7 v7 = c7.decode(buffer);
            T8 v8 = c8.decode(buffer);
            T9 v9 = c9.decode(buffer);
            T10 v10 = c10.decode(buffer);
            return factory.apply(v1, v2, v3, v4, v5, v6, v7, v8, v9, v10);
        });
    }
}
