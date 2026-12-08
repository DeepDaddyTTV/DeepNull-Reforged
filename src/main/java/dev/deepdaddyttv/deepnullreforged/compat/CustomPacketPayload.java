package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.resources.ResourceLocation;

/** A packet body with a stable id, shaped like the later vanilla CustomPacketPayload. */
public interface CustomPacketPayload {
    Type<? extends CustomPacketPayload> type();

    record Type<T extends CustomPacketPayload>(ResourceLocation id) {
    }
}
