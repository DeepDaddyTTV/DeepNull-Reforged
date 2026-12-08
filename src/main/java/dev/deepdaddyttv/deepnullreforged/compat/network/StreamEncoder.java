package dev.deepdaddyttv.deepnullreforged.compat.network;

@FunctionalInterface
public interface StreamEncoder<B, V> {
    void encode(B buffer, V value);
}
