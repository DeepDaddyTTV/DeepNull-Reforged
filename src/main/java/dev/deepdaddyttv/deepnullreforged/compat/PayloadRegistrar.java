package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.network.FriendlyByteBuf;

import java.util.function.BiConsumer;

/** Registers payload handlers on the DeepNull channel, mirroring the later NeoForge registrar. */
public final class PayloadRegistrar {
    public <T extends CustomPacketPayload> PayloadRegistrar playToServer(CustomPacketPayload.Type<T> type,
                                                                         StreamCodec<? super FriendlyByteBuf, T> codec,
                                                                         BiConsumer<T, DeepNullChannel.PayloadContext> handler) {
        DeepNullChannel.register(type, codec, handler, true);
        return this;
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playToClient(CustomPacketPayload.Type<T> type,
                                                                         StreamCodec<? super FriendlyByteBuf, T> codec,
                                                                         BiConsumer<T, DeepNullChannel.PayloadContext> handler) {
        DeepNullChannel.register(type, codec, handler, false);
        return this;
    }

    /** Stand-in for the registration event: payload classes take one of these and ask it for a registrar. */
    public static final class Event {
        private final PayloadRegistrar registrar = new PayloadRegistrar();

        public PayloadRegistrar registrar(String version) {
            return registrar;
        }
    }
}
