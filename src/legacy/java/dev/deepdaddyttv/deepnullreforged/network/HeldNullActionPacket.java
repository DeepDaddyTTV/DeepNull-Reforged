package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.SHeldItemChangePacket;
import net.minecraft.util.Hand;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client hotkey actions on a DeepNull carried in a player inventory slot (0-35, or 40 for the offhand).
 * The server re-validates the slot contents before acting. Transfer mode changes use {@link #OPEN_MENU_SLOT} for
 * the Null whose storage screen is open, docked or carried.
 */
public final class HeldNullActionPacket {
    public static final int OFFHAND_SLOT = 40;
    public static final int OPEN_MENU_SLOT = -1;

    public enum Action { OPEN, SELECT_SLOT, AUTO_PICKUP, AUTO_FEEDING, AUTO_SMELTING, GLOBAL_AUTO_PICKUP, TRANSFER_MODE, TRANSFER_DIRECTION }

    private final int inventorySlot;
    private final Action action;
    private final int value;

    public HeldNullActionPacket(int inventorySlot, Action action, int value) {
        this.inventorySlot = inventorySlot;
        this.action = action;
        this.value = value;
    }

    public static void encode(HeldNullActionPacket message, PacketBuffer buffer) {
        buffer.writeVarInt(message.inventorySlot);
        buffer.writeEnum(message.action);
        buffer.writeVarInt(message.value);
    }

    public static HeldNullActionPacket decode(PacketBuffer buffer) {
        return new HeldNullActionPacket(buffer.readVarInt(), buffer.readEnum(Action.class), buffer.readVarInt());
    }

    public static void handle(final HeldNullActionPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        final NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(new Runnable() {
            @Override
            public void run() {
                ServerPlayerEntity player = context.getSender();
                if (player != null) apply(player, message.inventorySlot, message.action, message.value);
            }
        });
        context.setPacketHandled(true);
    }

    public static void apply(ServerPlayerEntity player, int inventorySlot, Action action, int value) {
        if (action == Action.GLOBAL_AUTO_PICKUP) {
            boolean next = DeepNullPlayerState.toggleGlobalAutoPickup(player);
            player.displayClientMessage(new TranslationTextComponent(next
                    ? "dn.global_auto_pickup_enabled.desc" : "dn.global_auto_pickup_disabled.desc"), false);
            return;
        }
        if (action == Action.TRANSFER_MODE || action == Action.TRANSFER_DIRECTION) {
            setTransferMode(player, inventorySlot, action, value);
            return;
        }
        ItemStack stack = stackAt(player.inventory, inventorySlot);
        if (action == Action.OPEN && stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DampNullItem) {
            openDampNull(player, inventorySlot);
            return;
        }
        if (!(stack.getItem() instanceof DeepNullItem)) return;
        DeepNullItem item = (DeepNullItem) stack.getItem();
        switch (action) {
            case OPEN:
                open(player, inventorySlot, item);
                break;
            case SELECT_SLOT:
                stack.getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG,
                        Math.max(0, Math.min(item.getTier().slots() - 1, value)));
                break;
            case AUTO_PICKUP:
                DeepNullData.setFlag(stack, DeepNullData.AUTO_PICKUP, value != 0);
                break;
            case AUTO_FEEDING:
                if (DeepNullData.hasUpgrade(stack, "auto_feeding_upgrade")) DeepNullData.setFlag(stack, DeepNullData.AUTO_FEEDING, value != 0);
                break;
            case AUTO_SMELTING:
                if (DeepNullData.hasUpgrade(stack, "auto_smelting_upgrade")) DeepNullData.setFlag(stack, DeepNullData.AUTO_SMELTING, value != 0);
                break;
            default:
                break;
        }
    }

    private static void setTransferMode(ServerPlayerEntity player, int inventorySlot, Action action, int value) {
        net.minecraft.inventory.container.Container open = inventorySlot == OPEN_MENU_SLOT ? player.containerMenu : null;
        ItemStack stack;
        if (open instanceof DeepNullMenu) stack = ((DeepNullMenu) open).getHandler().getOwner();
        else if (open instanceof dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu) stack = ((dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu) open).owner();
        else if (inventorySlot == OPEN_MENU_SLOT) return;
        else stack = stackAt(player.inventory, inventorySlot);
        if (!NullTransfers.isNull(stack)) return;
        if (action == Action.TRANSFER_MODE) NullTransfers.setOutputMode(stack, TransferOutputMode.byId(value));
        else NullTransfers.setDirectionMode(stack, TransferDirectionMode.byId(value));
        if (open instanceof DeepNullMenu) open.broadcastChanges();
        if (open instanceof dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu) {
            net.minecraft.util.math.BlockPos dockPos = ((dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu) open).getDockPos();
            net.minecraft.tileentity.TileEntity dock = dockPos == null ? null : player.level.getBlockEntity(dockPos);
            if (dock instanceof dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity) {
                ((dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity) dock).markNullChanged();
            }
            open.broadcastChanges();
        }
    }

    private static void openDampNull(ServerPlayerEntity player, int inventorySlot) {
        if (inventorySlot == OFFHAND_SLOT) {
            dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu.openHeld(player, Hand.OFF_HAND);
            return;
        }
        if (!PlayerInventory.isHotbarSlot(inventorySlot)) return;
        if (player.inventory.selected != inventorySlot) {
            player.inventory.selected = inventorySlot;
            player.connection.send(new SHeldItemChangePacket(inventorySlot));
        }
        dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu.openHeld(player, Hand.MAIN_HAND);
    }

    private static void open(ServerPlayerEntity player, int inventorySlot, DeepNullItem item) {
        if (inventorySlot == OFFHAND_SLOT) {
            item.openMenu(player, Hand.OFF_HAND);
            return;
        }
        if (!PlayerInventory.isHotbarSlot(inventorySlot)) return;
        // The 1.16.5 menu is bound to a hand, so a hotbar Null is selected before it opens.
        if (player.inventory.selected != inventorySlot) {
            player.inventory.selected = inventorySlot;
            player.connection.send(new SHeldItemChangePacket(inventorySlot));
        }
        item.openMenu(player, Hand.MAIN_HAND);
    }

    public static ItemStack stackAt(PlayerInventory inventory, int inventorySlot) {
        if (inventorySlot == OFFHAND_SLOT) return inventory.offhand.get(0);
        if (inventorySlot < 0 || inventorySlot >= inventory.items.size()) return ItemStack.EMPTY;
        return inventory.items.get(inventorySlot);
    }
}
