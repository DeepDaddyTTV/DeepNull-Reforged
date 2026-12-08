package dev.deepdaddyttv.deepnullreforged.platform.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Client half of {@link SimpleChannel}. Only loaded on the physical client. */
@Environment(EnvType.CLIENT)
public final class ClientChannelBridge {
    private ClientChannelBridge() {
    }

    static <M> void send(SimpleChannel channel, M message) {
        ClientPlayNetworking.send(channel.getName(), channel.encode(message));
    }

    public static void registerClientReceiver(final SimpleChannel channel) {
        ClientPlayNetworking.registerGlobalReceiver(channel.getName(), (client, listener, buffer, sender) -> {
            SimpleChannel.Message<?> message = channel.lookup(buffer.readUnsignedByte());
            if (message == null || message.direction() != SimpleChannel.Direction.TO_CLIENT) return;
            message.decodeAndHandle(buffer, new NetworkEvent.Context(client, null));
        });
    }
}
