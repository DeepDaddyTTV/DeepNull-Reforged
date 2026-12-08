package dev.deepdaddyttv.deepnullreforged.compat.network;

import net.minecraft.resources.ResourceLocation;

/** Stand-in for the 1.20.5+ CustomPacketPayload; the type id is the Fabric channel id. */
public interface CustomPacketPayload {
    Type<? extends CustomPacketPayload> type();

    record Type<T extends CustomPacketPayload>(ResourceLocation id) {
    }
}
