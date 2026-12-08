package net.neoforged.neoforge.network.event;

import dev.deepdaddyttv.deepnullreforged.compat.network.CustomPacketPayload;
import dev.deepdaddyttv.deepnullreforged.compat.network.StreamCodec;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class RegisterPayloadHandlersEvent {
    private static final List<ClientReceiver<?>> CLIENT_RECEIVERS = new ArrayList<>();
    private static final Map<ResourceLocation, StreamCodec<FriendlyByteBuf, ?>> CODECS = new ConcurrentHashMap<>();

    public static List<ClientReceiver<?>> clientReceivers() {
        return List.copyOf(CLIENT_RECEIVERS);
    }

    @SuppressWarnings("unchecked")
    public static <T extends CustomPacketPayload> StreamCodec<FriendlyByteBuf, T> codec(CustomPacketPayload.Type<T> type) {
        StreamCodec<FriendlyByteBuf, ?> codec = CODECS.get(type.id());
        if (codec == null) {
            throw new IllegalStateException("Unregistered DeepNull payload " + type.id());
        }
        return (StreamCodec<FriendlyByteBuf, T>) codec;
    }

    public Registrar registrar(String version) {
        return new Registrar();
    }

    public static final class Registrar {
        public <T extends CustomPacketPayload> void playToClient(
                CustomPacketPayload.Type<T> type,
                StreamCodec<? super FriendlyByteBuf, T> streamCodec,
                PlayToClientHandler<T> handler
        ) {
            CODECS.put(type.id(), streamCodec.cast());
            CLIENT_RECEIVERS.add(new ClientReceiver<>(type, streamCodec.cast(), handler));
        }

        public <T extends CustomPacketPayload> void playToServer(
                CustomPacketPayload.Type<T> type,
                StreamCodec<? super FriendlyByteBuf, T> streamCodec,
                PlayToServerHandler<T> handler
        ) {
            StreamCodec<FriendlyByteBuf, T> codec = streamCodec.cast();
            CODECS.put(type.id(), codec);
            ServerPlayNetworking.registerGlobalReceiver(type.id(), (server, player, listener, buffer, sender) -> {
                T payload = codec.decode(buffer);
                handler.handle(payload, new Context(server, player));
            });
        }
    }

    public record ClientReceiver<T extends CustomPacketPayload>(
            CustomPacketPayload.Type<T> type,
            StreamCodec<FriendlyByteBuf, T> codec,
            PlayToClientHandler<T> handler
    ) {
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
        private final MinecraftServer server;
        private final ServerPlayer player;

        private Context(MinecraftServer server, ServerPlayer player) {
            this.server = server;
            this.player = player;
        }

        public net.minecraft.world.entity.player.Player player() {
            return player;
        }

        public void enqueueWork(Runnable task) {
            server.execute(task);
        }
    }
}
