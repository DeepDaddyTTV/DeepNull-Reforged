package dev.deepdaddyttv.deepnullreforged.network.compat;

import net.minecraft.server.level.ServerPlayer;

public final class PacketDistributor {
    private PacketDistributor() {
    }

    public static void sendToServer(CustomPacketPayload payload) {
        DeepNullNetwork.CHANNEL.sendToServer(new DeepNullNetwork.Envelope(payload));
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        DeepNullNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), new DeepNullNetwork.Envelope(payload));
    }
}
