package dev.deepdaddyttv.deepnullreforged.network.compat;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Routes payload records over one Forge SimpleChannel. Every payload travels inside an {@link Envelope}
 * that writes the payload id first, then the payload's own codec.
 */
public final class DeepNullNetwork {
    public static final String PROTOCOL_VERSION = "4";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            DeepNullReforged.id("main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );
    private static final Map<ResourceLocation, Entry<?>> ENTRIES = new HashMap<>();
    private static boolean channelReady;

    private DeepNullNetwork() {
    }

    public static Registrar registrar() {
        if (!channelReady) {
            channelReady = true;
            CHANNEL.registerMessage(0, Envelope.class, DeepNullNetwork::encodeEnvelope, DeepNullNetwork::decodeEnvelope, DeepNullNetwork::handleEnvelope);
        }
        return new Registrar();
    }

    public interface Context {
        Player player();

        void enqueueWork(Runnable work);
    }

    @FunctionalInterface
    public interface Handler<T> {
        void handle(T payload, Context context);
    }

    public record Envelope(CustomPacketPayload payload) {
    }

    private record Entry<T extends CustomPacketPayload>(StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Handler<T> handler, NetworkDirection direction) {
    }

    public static final class Registrar {
        public <T extends CustomPacketPayload> void playToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Handler<T> handler) {
            ENTRIES.put(type.id(), new Entry<>(codec, handler, NetworkDirection.PLAY_TO_CLIENT));
        }

        public <T extends CustomPacketPayload> void playToServer(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Handler<T> handler) {
            ENTRIES.put(type.id(), new Entry<>(codec, handler, NetworkDirection.PLAY_TO_SERVER));
        }
    }

    @SuppressWarnings("unchecked")
    private static void encodeEnvelope(Envelope envelope, FriendlyByteBuf buffer) {
        ResourceLocation id = envelope.payload().type().id();
        Entry<CustomPacketPayload> entry = (Entry<CustomPacketPayload>) ENTRIES.get(id);
        if (entry == null) {
            throw new IllegalStateException("Unregistered DeepNull payload " + id);
        }
        buffer.writeResourceLocation(id);
        entry.codec().encode(RegistryFriendlyByteBuf.wrap(buffer), envelope.payload());
    }

    private static Envelope decodeEnvelope(FriendlyByteBuf buffer) {
        ResourceLocation id = buffer.readResourceLocation();
        Entry<?> entry = ENTRIES.get(id);
        if (entry == null) {
            throw new IllegalStateException("Unknown DeepNull payload " + id);
        }
        return new Envelope(entry.codec().decode(RegistryFriendlyByteBuf.wrap(buffer)));
    }

    @SuppressWarnings("unchecked")
    private static void handleEnvelope(Envelope envelope, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        Entry<CustomPacketPayload> entry = (Entry<CustomPacketPayload>) ENTRIES.get(envelope.payload().type().id());
        context.setPacketHandled(true);
        if (entry == null || entry.direction() != context.getDirection()) {
            return;
        }
        Player sender = context.getSender();
        context.enqueueWork(() -> {
            Player player = sender != null ? sender : clientPlayer();
            entry.handler().handle(envelope.payload(), new Context() {
                @Override
                public Player player() {
                    return player;
                }

                @Override
                public void enqueueWork(Runnable work) {
                    // Already on the game thread.
                    work.run();
                }
            });
        });
    }

    private static Player clientPlayer() {
        return DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> ClientPlayerAccess::player);
    }

    private static final class ClientPlayerAccess {
        private ClientPlayerAccess() {
        }

        static Player player() {
            return net.minecraft.client.Minecraft.getInstance().player;
        }
    }
}
