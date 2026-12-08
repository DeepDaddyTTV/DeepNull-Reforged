package net.neoforged.neoforge.network;

import dev.deepdaddyttv.deepnullreforged.compat.network.CustomPacketPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ClientPayloadReceivers {
    private ClientPayloadReceivers() {
    }

    public static void register() {
        for (RegisterPayloadHandlersEvent.ClientReceiver<?> receiver : RegisterPayloadHandlersEvent.clientReceivers()) {
            registerOne(receiver);
        }
    }

    private static <T extends CustomPacketPayload> void registerOne(RegisterPayloadHandlersEvent.ClientReceiver<T> receiver) {
        ClientPlayNetworking.registerGlobalReceiver(receiver.type().id(), (client, listener, buffer, sender) -> {
            T payload = receiver.codec().decode(buffer);
            receiver.handler().handle(payload, client::execute);
        });
    }
}
