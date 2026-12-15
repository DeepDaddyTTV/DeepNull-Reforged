package dev.deepdaddyttv.deepnullreforged.client.gui;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sends payloads to the server the way the newer NeoForge client distributor does. */
public final class ClientPacketDistributor {
    private ClientPacketDistributor() {
    }

    public static void sendToServer(CustomPacketPayload payload, CustomPacketPayload... payloads) {
        PacketDistributor.sendToServer(payload);
        for (CustomPacketPayload extra : payloads) {
            PacketDistributor.sendToServer(extra);
        }
    }
}
