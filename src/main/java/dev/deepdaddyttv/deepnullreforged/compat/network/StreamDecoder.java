package dev.deepdaddyttv.deepnullreforged.compat.network;

@FunctionalInterface
public interface StreamDecoder<B, V> {
    V decode(B buffer);
}
