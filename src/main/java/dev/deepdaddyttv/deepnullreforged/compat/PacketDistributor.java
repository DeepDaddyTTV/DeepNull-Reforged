package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.server.level.ServerPlayer;

/** Sends DeepNull payloads, mirroring the later NeoForge PacketDistributor helpers. */
public final class PacketDistributor {
    private PacketDistributor() {
    }

    public static void sendToServer(CustomPacketPayload payload) {
        DeepNullChannel.sendToServer(payload);
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        DeepNullChannel.sendToPlayer(player, payload);
    }
}
