package dev.deepdaddyttv.deepnullreforged.compat.network;

import dev.deepdaddyttv.deepnullreforged.compat.network.event.RegisterPayloadHandlersEvent;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class ClientPayloadReceivers {
    private ClientPayloadReceivers() {
    }

    public static void register() {
        for (RegisterPayloadHandlersEvent.ClientReceiver<?> receiver : RegisterPayloadHandlersEvent.clientReceivers()) {
            registerOne(receiver);
        }
    }

    private static <T extends CustomPacketPayload> void registerOne(RegisterPayloadHandlersEvent.ClientReceiver<T> receiver) {
        ClientPlayNetworking.registerGlobalReceiver(receiver.type(), (payload, context) ->
                receiver.handler().handle(payload, task -> context.client().execute(task)));
    }
}
