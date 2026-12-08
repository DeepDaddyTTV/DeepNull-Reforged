package dev.deepdaddyttv.deepnullreforged.platform.network;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * One play channel carrying every DeepNull packet, each prefixed with a discriminator byte,
 * the same framing Forge's SimpleChannel uses.
 */
public final class SimpleChannel {
    public enum Direction { TO_SERVER, TO_CLIENT }

    public interface Handler<M> {
        void handle(M message, Supplier<NetworkEvent.Context> context);
    }

    public static final class Message<M> {
        final int id;
        final Class<M> type;
        final BiConsumer<M, FriendlyByteBuf> encoder;
        final Function<FriendlyByteBuf, M> decoder;
        final Handler<M> handler;
        final Direction direction;

        Message(int id, Class<M> type, BiConsumer<M, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, M> decoder,
                Handler<M> handler, Direction direction) {
            this.id = id;
            this.type = type;
            this.encoder = encoder;
            this.decoder = decoder;
            this.handler = handler;
            this.direction = direction;
        }

        public Direction direction() {
            return direction;
        }

        public void decodeAndHandle(FriendlyByteBuf buffer, final NetworkEvent.Context context) {
            final M message = decoder.apply(buffer);
            handler.handle(message, () -> context);
        }
    }

    private final ResourceLocation name;
    private final List<Message<?>> byId = new ArrayList<Message<?>>();
    private final Map<Class<?>, Message<?>> byType = new HashMap<Class<?>, Message<?>>();

    public SimpleChannel(ResourceLocation name) {
        this.name = name;
    }

    public ResourceLocation getName() {
        return name;
    }

    public <M> void registerMessage(int id, Class<M> type, BiConsumer<M, FriendlyByteBuf> encoder,
                                    Function<FriendlyByteBuf, M> decoder, Handler<M> handler, Direction direction) {
        if (id != byId.size()) throw new IllegalArgumentException("Packet ids must be registered in order");
        Message<M> message = new Message<M>(id, type, encoder, decoder, handler, direction);
        byId.add(message);
        byType.put(type, message);
    }

    /** Server-side receiver for client-to-server packets. Call once during common initialization. */
    public void registerServerReceiver() {
        ServerPlayNetworking.registerGlobalReceiver(name, (server, player, listener, buffer, sender) -> {
            Message<?> message = lookup(buffer.readUnsignedByte());
            if (message == null || message.direction != Direction.TO_SERVER) return;
            message.decodeAndHandle(buffer, new NetworkEvent.Context(server, player));
        });
    }

    public Message<?> lookup(int id) {
        return id >= 0 && id < byId.size() ? byId.get(id) : null;
    }

    public <M> FriendlyByteBuf encode(M message) {
        @SuppressWarnings("unchecked")
        Message<M> entry = (Message<M>) byType.get(message.getClass());
        if (entry == null) throw new IllegalArgumentException("Unregistered packet " + message.getClass().getName());
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        buffer.writeByte(entry.id);
        entry.encoder.accept(message, buffer);
        return buffer;
    }

    public <M> void sendTo(ServerPlayer player, M message) {
        ServerPlayNetworking.send(player, name, encode(message));
    }

    /** Client-to-server send; the client half lives in a client-only class. */
    public <M> void sendToServer(M message) {
        ClientChannelBridge.send(this, message);
    }
}
