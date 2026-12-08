package net.neoforged.neoforge.network;

import dev.deepdaddyttv.deepnullreforged.compat.network.CustomPacketPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class PacketDistributor {
    private PacketDistributor() {
    }

    public static void sendToServer(CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload.type().id(), encode(payload));
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload.type().id(), encode(payload));
    }

    @SuppressWarnings("unchecked")
    private static <T extends CustomPacketPayload> FriendlyByteBuf encode(CustomPacketPayload payload) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        RegisterPayloadHandlersEvent.codec((CustomPacketPayload.Type<T>) payload.type()).encode(buffer, (T) payload);
        return buffer;
    }
}
