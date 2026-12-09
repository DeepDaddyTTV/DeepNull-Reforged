package dev.deepdaddyttv.deepnullreforged.network;

import java.util.List;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.PacketDistributor;

import java.util.function.Supplier;

/** Custom extraction editor session: begin, set, undo and invalidate (main line). */
public class ExtractionEditPacket {
    public static final int BEGIN = 1;
    public static final int SET = 2;
    public static final int UNDO = 3;
    public static final int INVALIDATE = 4;

    final int containerId;
    final long editId;
    final int operation;
    final int slot;
    final boolean applyAll;
    final int modeId;
    final int customAmount;

    public ExtractionEditPacket(int containerId, long editId, int operation, int slot, boolean applyAll, int modeId, int customAmount) {
        this.containerId = containerId;
        this.editId = editId;
        this.operation = operation;
        this.slot = slot;
        this.applyAll = applyAll;
        this.modeId = modeId;
        this.customAmount = customAmount;
    }

    public static ExtractionEditPacket begin(int containerId, long editId, int slot, boolean applyAll) {
        return new ExtractionEditPacket(containerId, editId, BEGIN, slot, applyAll, 0, 0);
    }

    public static ExtractionEditPacket set(int containerId, long editId, ItemExtractionMode mode, int amount) {
        return new ExtractionEditPacket(containerId, editId, SET, 0, false, mode.protocolId(), amount);
    }

    public static ExtractionEditPacket simple(int containerId, long editId, int operation) {
        return new ExtractionEditPacket(containerId, editId, operation, 0, false, 0, 0);
    }

    public static void encode(ExtractionEditPacket message, PacketBuffer buffer) {
        buffer.writeVarInt(message.containerId);
        buffer.writeVarLong(message.editId);
        buffer.writeVarInt(message.operation);
        buffer.writeVarInt(message.slot);
        buffer.writeBoolean(message.applyAll);
        buffer.writeVarInt(message.modeId);
        buffer.writeVarInt(message.customAmount);
    }

    public static ExtractionEditPacket decode(PacketBuffer buffer) {
        return new ExtractionEditPacket(buffer.readVarInt(), buffer.readVarLong(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readBoolean(), buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(final ExtractionEditPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player == null) return;
            ExtractionEditResultPacket result = apply(
                    player.containerMenu instanceof DeepNullMenu ? (DeepNullMenu) player.containerMenu : null, message);
            DeepNullNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), result);
        });
        context.setPacketHandled(true);
    }

    public static ExtractionEditResultPacket apply(DeepNullMenu menu, ExtractionEditPacket message) {
        boolean valid = menu != null && menu.containerId == message.containerId;
        boolean success = false;
        int modeId = -1;
        int minimum = 0;
        switch (message.operation) {
            case BEGIN:
                success = valid && menu.beginExtractionEdit(message.editId, message.slot, message.applyAll);
                if (success) {
                    DeepNullItemHandler handler = menu.getHandler();
                    ItemExtractionMode mode = handler.getExtractionMode(message.slot);
                    modeId = mode.protocolId();
                    minimum = mode == ItemExtractionMode.KEEP_ALL ? handler.getSlotLimit(message.slot) : handler.getExtractionMinimum(message.slot);
                }
                break;
            case SET:
                ItemExtractionMode mode = ItemExtractionMode.byProtocolId(message.modeId);
                success = valid && mode != null && menu.setExtractionEdit(message.editId, mode, message.customAmount);
                if (success) menu.broadcastChanges();
                break;
            case UNDO:
                success = valid && menu.undoExtractionEdit(message.editId);
                if (success) menu.broadcastChanges();
                break;
            case INVALIDATE:
                success = valid && menu.invalidateExtractionEdit(message.editId);
                break;
            default:
                break;
        }
        if (success && (message.operation == SET || message.operation == UNDO)) {
            // Send the applied settings back so the client's copy (and the Info tab) shows them (main line).
            List<Integer> edited = menu.extractionEditSlots();
            DeepNullItemHandler handler = menu.getHandler();
            int[] slots = new int[edited.size()], modes = new int[edited.size()], amounts = new int[edited.size()];
            for (int i = 0; i < slots.length; i++) {
                slots[i] = edited.get(i);
                modes[i] = handler.getExtractionMode(slots[i]).protocolId();
                amounts[i] = handler.getExtractionMinimum(slots[i]);
            }
            return new ExtractionEditResultPacket(message.containerId, message.editId, message.operation, true, modeId, minimum, slots, modes, amounts);
        }
        return new ExtractionEditResultPacket(message.containerId, message.editId, message.operation, success, modeId, minimum);
    }
}
