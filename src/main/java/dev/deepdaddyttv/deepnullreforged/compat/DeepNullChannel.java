package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * One SimpleChannel carrying every DeepNull payload. Each payload travels in an envelope that
 * names its registered index, so payload records keep the later vanilla payload shape.
 */
public final class DeepNullChannel {
    public static final String PROTOCOL = "4";
    private static SimpleChannel channel;
    private static final List<Entry<?>> ENTRIES = new ArrayList<>();
    private static final Map<ResourceLocation, Entry<?>> BY_ID = new HashMap<>();

    private DeepNullChannel() {
    }

    public static synchronized void init(ResourceLocation name) {
        if (channel != null) {
            return;
        }
        channel = NetworkRegistry.newSimpleChannel(name, () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
        channel.messageBuilder(Envelope.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DeepNullChannel::encode)
                .decoder(DeepNullChannel::decode)
                .consumer(DeepNullChannel::handleOnMainThread)
                .add();
        channel.messageBuilder(Envelope.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DeepNullChannel::encode)
                .decoder(DeepNullChannel::decode)
                .consumer(DeepNullChannel::handleOnMainThread)
                .add();
    }

    static <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec,
                                                         BiConsumer<T, PayloadContext> handler, boolean toServer) {
        if (BY_ID.containsKey(type.id())) {
            throw new IllegalStateException("Duplicate DeepNull payload " + type.id());
        }
        Entry<T> entry = new Entry<>(ENTRIES.size(), type, codec, handler, toServer);
        ENTRIES.add(entry);
        BY_ID.put(type.id(), entry);
    }

    public static void sendToServer(CustomPacketPayload payload) {
        channel.sendToServer(new Envelope(payload));
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        channel.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), new Envelope(payload));
    }

    @SuppressWarnings("unchecked")
    private static void encode(Envelope envelope, FriendlyByteBuf buffer) {
        Entry<CustomPacketPayload> entry = (Entry<CustomPacketPayload>) BY_ID.get(envelope.payload.type().id());
        if (entry == null) {
            throw new IllegalStateException("Unregistered DeepNull payload " + envelope.payload.type().id());
        }
        buffer.writeVarInt(entry.index);
        entry.codec.encode(buffer, envelope.payload);
    }

    private static Envelope decode(FriendlyByteBuf buffer) {
        int index = buffer.readVarInt();
        if (index < 0 || index >= ENTRIES.size()) {
            throw new IllegalArgumentException("Unknown DeepNull payload index " + index);
        }
        return new Envelope(ENTRIES.get(index).codec.decode(buffer));
    }

    @SuppressWarnings("unchecked")
    private static void handle(Envelope envelope, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        Entry<CustomPacketPayload> entry = (Entry<CustomPacketPayload>) BY_ID.get(envelope.payload.type().id());
        boolean fromClient = context.getDirection().getReceptionSide().isServer();
        if (entry == null || entry.toServer != fromClient) {
            return;
        }
        Player player = fromClient ? context.getSender() : clientPlayer();
        entry.handler.accept(envelope.payload, new PayloadContext(player));
    }

    private static void handleOnMainThread(Envelope envelope, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> handle(envelope, contextSupplier));
        context.setPacketHandled(true);
    }

    private static Player clientPlayer() {
        return DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> Minecraft.getInstance().player);
    }

    /** Context handed to payload handlers; handlers already run on the main thread. */
    public record PayloadContext(Player player) {
        public void enqueueWork(Runnable work) {
            work.run();
        }
    }

    private record Entry<T extends CustomPacketPayload>(int index, CustomPacketPayload.Type<T> type,
                                                        StreamCodec<? super FriendlyByteBuf, T> codec,
                                                        BiConsumer<T, PayloadContext> handler, boolean toServer) {
    }

    public record Envelope(CustomPacketPayload payload) {
    }

    public static Optional<SimpleChannel> channel() {
        return Optional.ofNullable(channel);
    }
}
