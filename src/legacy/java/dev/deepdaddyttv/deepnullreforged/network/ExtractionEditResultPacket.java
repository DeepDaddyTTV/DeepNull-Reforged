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
    /** After Set or Undo: the server's settings for the edited slots, so the client's copy shows what was applied. */
    public final int[] slots;
    public final int[] slotModeIds;
    public final int[] slotAmounts;

    public ExtractionEditResultPacket(int containerId, long editId, int operation, boolean success, int modeId, int minimum) {
        this(containerId, editId, operation, success, modeId, minimum, new int[0], new int[0], new int[0]);
    }

    public ExtractionEditResultPacket(int containerId, long editId, int operation, boolean success, int modeId, int minimum,
                                      int[] slots, int[] slotModeIds, int[] slotAmounts) {
        this.slots = slots;
        this.slotModeIds = slotModeIds;
        this.slotAmounts = slotAmounts;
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
        buffer.writeVarInt(message.slots.length);
        for (int i = 0; i < message.slots.length; i++) {
            buffer.writeVarInt(message.slots[i]);
            buffer.writeVarInt(message.slotModeIds[i]);
            buffer.writeVarInt(message.slotAmounts[i]);
        }
    }

    public static ExtractionEditResultPacket decode(PacketBuffer buffer) {
        int containerId = buffer.readVarInt();
        long editId = buffer.readVarLong();
        int operation = buffer.readVarInt();
        boolean success = buffer.readBoolean();
        int modeId = buffer.readVarInt();
        int minimum = buffer.readVarInt();
        int count = Math.max(0, Math.min(buffer.readVarInt(), 4096));
        int[] slots = new int[count], modes = new int[count], amounts = new int[count];
        for (int i = 0; i < count; i++) {
            slots[i] = buffer.readVarInt();
            modes[i] = buffer.readVarInt();
            amounts[i] = buffer.readVarInt();
        }
        return new ExtractionEditResultPacket(containerId, editId, operation, success, modeId, minimum, slots, modes, amounts);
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
