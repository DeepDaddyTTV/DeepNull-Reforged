package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.PacketDistributor;

import java.util.function.Supplier;

/** Swap, merge, clear, sort, select and cycle requests from the storage screen (main line). */
public class StorageActionPacket {
    final int containerId;
    final long nonce;
    final int actionId;
    final int sourceSlot;
    final int targetSlot;

    public StorageActionPacket(int containerId, long nonce, int actionId, int sourceSlot, int targetSlot) {
        this.containerId = containerId;
        this.nonce = nonce;
        this.actionId = actionId;
        this.sourceSlot = sourceSlot;
        this.targetSlot = targetSlot;
    }

    public static void encode(StorageActionPacket message, PacketBuffer buffer) {
        buffer.writeVarInt(message.containerId);
        buffer.writeVarLong(message.nonce);
        buffer.writeVarInt(message.actionId);
        buffer.writeVarInt(message.sourceSlot);
        buffer.writeVarInt(message.targetSlot);
    }

    public static StorageActionPacket decode(PacketBuffer buffer) {
        return new StorageActionPacket(buffer.readVarInt(), buffer.readVarLong(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(final StorageActionPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player == null) return;
            boolean success = player.containerMenu instanceof dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu
                    ? player.containerMenu.containerId == message.containerId && player.containerMenu.stillValid(player)
                    && ((dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu) player.containerMenu)
                    .applyStorageAction(message.nonce, message.actionId, message.sourceSlot, message.targetSlot)
                    : apply(player.containerMenu instanceof DeepNullMenu ? (DeepNullMenu) player.containerMenu : null, message);
            DeepNullNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StorageActionResultPacket(
                    message.containerId, message.nonce, message.actionId, message.sourceSlot, message.targetSlot, success));
        });
        context.setPacketHandled(true);
    }

    public static boolean apply(DeepNullMenu menu, StorageActionPacket message) {
        NullStorageAction action = NullStorageAction.byId(message.actionId);
        if (menu == null || menu.containerId != message.containerId || action == null
                || !menu.hasCurrentSourceIdentity() || !menu.acceptStorageActionNonce(message.nonce)) {
            return false;
        }
        boolean success;
        switch (action) {
            case SWAP:
                success = menu.moveStorageSlot(message.sourceSlot, message.targetSlot);
                break;
            case MERGE:
                success = menu.mergeStorageSlot(message.sourceSlot, message.targetSlot);
                break;
            case CLEAR:
                success = message.sourceSlot == message.targetSlot && menu.clearStorageSlot(message.targetSlot);
                break;
            case SORT:
                success = message.targetSlot >= 0 && message.targetSlot < menu.getTier().slots()
                        && menu.getHandler().getStackInSlot(message.targetSlot).isEmpty()
                        && menu.compactItemStorage();
                break;
            case SELECT:
                success = menu.selectStorageSlot(message.targetSlot);
                break;
            case CYCLE_FORWARD:
            case CYCLE_BACKWARD:
                success = menu.cycleExtractionMode(message.targetSlot, action == NullStorageAction.CYCLE_FORWARD);
                break;
            default:
                success = false;
        }
        if (success) menu.broadcastChanges();
        return success;
    }
}
