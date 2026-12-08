package dev.deepdaddyttv.deepnullreforged.network;

import net.minecraft.network.PacketBuffer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class StorageActionResultPacket {
    public final int containerId;
    public final long nonce;
    public final int actionId;
    public final int sourceSlot;
    public final int targetSlot;
    public final boolean success;

    public StorageActionResultPacket(int containerId, long nonce, int actionId, int sourceSlot, int targetSlot, boolean success) {
        this.containerId = containerId;
        this.nonce = nonce;
        this.actionId = actionId;
        this.sourceSlot = sourceSlot;
        this.targetSlot = targetSlot;
        this.success = success;
    }

    public static void encode(StorageActionResultPacket message, PacketBuffer buffer) {
        buffer.writeVarInt(message.containerId);
        buffer.writeVarLong(message.nonce);
        buffer.writeVarInt(message.actionId);
        buffer.writeVarInt(message.sourceSlot);
        buffer.writeVarInt(message.targetSlot);
        buffer.writeBoolean(message.success);
    }

    public static StorageActionResultPacket decode(PacketBuffer buffer) {
        return new StorageActionResultPacket(buffer.readVarInt(), buffer.readVarLong(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean());
    }

    public static void handle(final StorageActionResultPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(new Runnable() {
            @Override
            public void run() {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.apply(message));
            }
        });
        context.setPacketHandled(true);
    }
}
