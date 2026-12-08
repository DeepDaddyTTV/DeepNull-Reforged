package dev.deepdaddyttv.deepnullreforged.platform.network;

import net.minecraft.server.level.ServerPlayer;

import java.util.concurrent.Executor;

/** Packet handling context, shaped like Forge's NetworkEvent so packet handlers stay loader-neutral. */
public final class NetworkEvent {
    private NetworkEvent() {
    }

    public static final class Context {
        private final Executor executor;
        private final ServerPlayer sender;

        public Context(Executor executor, ServerPlayer sender) {
            this.executor = executor;
            this.sender = sender;
        }

        public void enqueueWork(Runnable work) {
            executor.execute(work);
        }

        /** The sending player for client-to-server packets, otherwise null. */
        public ServerPlayer getSender() {
            return sender;
        }

        public void setPacketHandled(boolean handled) {
        }
    }
}
