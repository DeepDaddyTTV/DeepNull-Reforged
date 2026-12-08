package dev.deepdaddyttv.deepnullreforged.compat.network.event;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public final class RegisterPayloadHandlersEvent {
    private static final List<ClientReceiver<?>> CLIENT_RECEIVERS = new ArrayList<>();

    public static List<ClientReceiver<?>> clientReceivers() {
        return List.copyOf(CLIENT_RECEIVERS);
    }

    public Registrar registrar(String version) {
        return new Registrar();
    }

    public static final class Registrar {
        public <T extends CustomPacketPayload> void playToClient(
                CustomPacketPayload.Type<T> type,
                StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec,
                PlayToClientHandler<T> handler
        ) {
            PayloadTypeRegistry.clientboundPlay().register(type, streamCodec.cast());
            CLIENT_RECEIVERS.add(new ClientReceiver<>(type, handler));
        }

        public <T extends CustomPacketPayload> void playToServer(
                CustomPacketPayload.Type<T> type,
                StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec,
                PlayToServerHandler<T> handler
        ) {
            PayloadTypeRegistry.serverboundPlay().register(type, streamCodec.cast());
            ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                    handler.handle(payload, new Context(context)));
        }
    }

    public record ClientReceiver<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type, PlayToClientHandler<T> handler) {
    }

    @FunctionalInterface
    public interface PlayToClientHandler<T extends CustomPacketPayload> {
        void handle(T payload, ClientContext context);
    }

    @FunctionalInterface
    public interface ClientContext {
        void enqueueWork(Runnable task);
    }

    @FunctionalInterface
    public interface PlayToServerHandler<T extends CustomPacketPayload> {
        void handle(T payload, Context context);
    }

    public static final class Context {
        private final ServerPlayNetworking.Context context;

        private Context(ServerPlayNetworking.Context context) {
            this.context = context;
        }

        public ServerPlayer player() {
            return context.player();
        }

        public void enqueueWork(Runnable task) {
            context.server().execute(task);
        }
    }
}
