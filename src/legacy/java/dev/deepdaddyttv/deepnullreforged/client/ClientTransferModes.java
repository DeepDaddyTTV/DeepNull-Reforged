package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket;
import dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket.Action;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

/** Cycles a Null's transfer output and direction modes from a hotkey or the screen's lock tab (main line). */
public final class ClientTransferModes {
    private ClientTransferModes() {
    }

    /** Main hand first, then offhand; the inventory slot of the held Null, or -1 when none. */
    static int heldSlot(PlayerEntity player) {
        if (NullTransfers.isNull(player.getMainHandItem())) return player.inventory.selected;
        if (NullTransfers.isNull(player.getOffhandItem())) return HeldNullActionPacket.OFFHAND_SLOT;
        return -1;
    }

    /** Cycles the output mode of {@code stack}, sent to the server for {@code inventorySlot}, and returns the chat line. */
    public static ITextComponent cycleOutput(ItemStack stack, int inventorySlot) {
        TransferOutputMode next = NullTransfers.outputMode(stack).cycle();
        NullTransfers.setOutputMode(stack, next);
        DeepNullNetwork.CHANNEL.sendToServer(new HeldNullActionPacket(inventorySlot, Action.TRANSFER_MODE, next.ordinal()));
        return outputMessage(stack, next);
    }

    public static ITextComponent cycleDirection(ItemStack stack, int inventorySlot) {
        TransferDirectionMode next = NullTransfers.directionMode(stack).cycle();
        NullTransfers.setDirectionMode(stack, next);
        DeepNullNetwork.CHANNEL.sendToServer(new HeldNullActionPacket(inventorySlot, Action.TRANSFER_DIRECTION, next.ordinal()));
        return new TranslationTextComponent(isFluid(stack) ? "dn.fluid_transfer_direction.desc" : "dn.item_transfer_direction.desc")
                .append(": ").append(new TranslationTextComponent(next.translationKey()));
    }

    public static ITextComponent outputMessage(ItemStack stack, TransferOutputMode mode) {
        return new TranslationTextComponent(isFluid(stack) ? "dn.fluid_output_mode.desc" : "dn.item_output_mode.desc")
                .append(": ").append(new TranslationTextComponent(mode.translationKey()));
    }

    private static boolean isFluid(ItemStack stack) {
        return stack.getItem() instanceof DampNullItem;
    }
}
