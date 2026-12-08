package dev.deepdaddyttv.deepnullreforged.network.compat;

import net.minecraft.network.FriendlyByteBuf;

import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Small stand-in for the vanilla 1.20.5+ stream codec, so payload records can keep one shape across lines.
 */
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

    static <B extends FriendlyByteBuf, T> StreamCodec<B, T> ofMember(BiConsumer<T, B> encoder, Function<B, T> decoder) {
        return of((buffer, value) -> encoder.accept(value, buffer), decoder);
    }

    static <B extends FriendlyByteBuf, T> StreamCodec<B, T> unit(T instance) {
        return of((buffer, value) -> {
        }, buffer -> instance);
    }

    static <B extends FriendlyByteBuf, C, T1> StreamCodec<B, C> composite(
            StreamCodec<? super B, T1> c1, Function<C, T1> g1,
            Function<T1, C> factory) {
        return of((b, v) -> c1.encode(b, g1.apply(v)), b -> factory.apply(c1.decode(b)));
    }

    static <B extends FriendlyByteBuf, C, T1, T2> StreamCodec<B, C> composite(
            StreamCodec<? super B, T1> c1, Function<C, T1> g1,
            StreamCodec<? super B, T2> c2, Function<C, T2> g2,
            Function2<T1, T2, C> factory) {
        return of((b, v) -> {
            c1.encode(b, g1.apply(v));
            c2.encode(b, g2.apply(v));
        }, b -> factory.apply(c1.decode(b), c2.decode(b)));
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3> StreamCodec<B, C> composite(
            StreamCodec<? super B, T1> c1, Function<C, T1> g1,
            StreamCodec<? super B, T2> c2, Function<C, T2> g2,
            StreamCodec<? super B, T3> c3, Function<C, T3> g3,
            Function3<T1, T2, T3, C> factory) {
        return of((b, v) -> {
            c1.encode(b, g1.apply(v));
            c2.encode(b, g2.apply(v));
            c3.encode(b, g3.apply(v));
        }, b -> {
            T1 v1 = c1.decode(b);
            T2 v2 = c2.decode(b);
            return factory.apply(v1, v2, c3.decode(b));
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3, T4> StreamCodec<B, C> composite(
            StreamCodec<? super B, T1> c1, Function<C, T1> g1,
            StreamCodec<? super B, T2> c2, Function<C, T2> g2,
            StreamCodec<? super B, T3> c3, Function<C, T3> g3,
            StreamCodec<? super B, T4> c4, Function<C, T4> g4,
            Function4<T1, T2, T3, T4, C> factory) {
        return of((b, v) -> {
            c1.encode(b, g1.apply(v));
            c2.encode(b, g2.apply(v));
            c3.encode(b, g3.apply(v));
            c4.encode(b, g4.apply(v));
        }, b -> {
            T1 v1 = c1.decode(b);
            T2 v2 = c2.decode(b);
            T3 v3 = c3.decode(b);
            return factory.apply(v1, v2, v3, c4.decode(b));
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3, T4, T5> StreamCodec<B, C> composite(
            StreamCodec<? super B, T1> c1, Function<C, T1> g1,
            StreamCodec<? super B, T2> c2, Function<C, T2> g2,
            StreamCodec<? super B, T3> c3, Function<C, T3> g3,
            StreamCodec<? super B, T4> c4, Function<C, T4> g4,
            StreamCodec<? super B, T5> c5, Function<C, T5> g5,
            Function5<T1, T2, T3, T4, T5, C> factory) {
        return of((b, v) -> {
            c1.encode(b, g1.apply(v));
            c2.encode(b, g2.apply(v));
            c3.encode(b, g3.apply(v));
            c4.encode(b, g4.apply(v));
            c5.encode(b, g5.apply(v));
        }, b -> {
            T1 v1 = c1.decode(b);
            T2 v2 = c2.decode(b);
            T3 v3 = c3.decode(b);
            T4 v4 = c4.decode(b);
            return factory.apply(v1, v2, v3, v4, c5.decode(b));
        });
    }

    static <B extends FriendlyByteBuf, C, T1, T2, T3, T4, T5, T6> StreamCodec<B, C> composite(
            StreamCodec<? super B, T1> c1, Function<C, T1> g1,
            StreamCodec<? super B, T2> c2, Function<C, T2> g2,
            StreamCodec<? super B, T3> c3, Function<C, T3> g3,
            StreamCodec<? super B, T4> c4, Function<C, T4> g4,
            StreamCodec<? super B, T5> c5, Function<C, T5> g5,
            StreamCodec<? super B, T6> c6, Function<C, T6> g6,
            Function6<T1, T2, T3, T4, T5, T6, C> factory) {
        return of((b, v) -> {
            c1.encode(b, g1.apply(v));
            c2.encode(b, g2.apply(v));
            c3.encode(b, g3.apply(v));
            c4.encode(b, g4.apply(v));
            c5.encode(b, g5.apply(v));
            c6.encode(b, g6.apply(v));
        }, b -> {
            T1 v1 = c1.decode(b);
            T2 v2 = c2.decode(b);
            T3 v3 = c3.decode(b);
            T4 v4 = c4.decode(b);
            T5 v5 = c5.decode(b);
            return factory.apply(v1, v2, v3, v4, v5, c6.decode(b));
        });
    }

    @FunctionalInterface
    interface Function2<A, B, R> {
        R apply(A a, B b);
    }

    @FunctionalInterface
    interface Function3<A, B, C, R> {
        R apply(A a, B b, C c);
    }

    @FunctionalInterface
    interface Function4<A, B, C, D, R> {
        R apply(A a, B b, C c, D d);
    }

    @FunctionalInterface
    interface Function5<A, B, C, D, E, R> {
        R apply(A a, B b, C c, D d, E e);
    }

    @FunctionalInterface
    interface Function6<A, B, C, D, E, F, R> {
        R apply(A a, B b, C c, D d, E e, F f);
    }
}
