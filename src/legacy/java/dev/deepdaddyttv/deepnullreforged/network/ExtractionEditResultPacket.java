package dev.deepdaddyttv.deepnullreforged.network;

import net.minecraft.network.PacketBuffer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class ExtractionEditResultPacket {
    public final int containerId;
    public final long editId;
    public final int operation;
    public final boolean success;
    public final int modeId;
    public final int minimum;

    public ExtractionEditResultPacket(int containerId, long editId, int operation, boolean success, int modeId, int minimum) {
        this.containerId = containerId;
        this.editId = editId;
        this.operation = operation;
        this.success = success;
        this.modeId = modeId;
        this.minimum = minimum;
    }

    public static void encode(ExtractionEditResultPacket message, PacketBuffer buffer) {
        buffer.writeVarInt(message.containerId);
        buffer.writeVarLong(message.editId);
        buffer.writeVarInt(message.operation);
        buffer.writeBoolean(message.success);
        buffer.writeVarInt(message.modeId);
        buffer.writeVarInt(message.minimum);
    }

    public static ExtractionEditResultPacket decode(PacketBuffer buffer) {
        return new ExtractionEditResultPacket(buffer.readVarInt(), buffer.readVarLong(), buffer.readVarInt(),
                buffer.readBoolean(), buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(final ExtractionEditResultPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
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
