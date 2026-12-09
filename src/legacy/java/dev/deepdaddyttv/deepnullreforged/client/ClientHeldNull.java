package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

import javax.annotation.Nullable;

/** The DeepNull a client hotkey acts on: main hand first, then offhand, as on main. */
final class ClientHeldNull {
    final int inventorySlot;
    final Hand hand;
    final ItemStack stack;
    final DeepNullItemHandler handler;

    private ClientHeldNull(int inventorySlot, Hand hand, ItemStack stack) {
        this.inventorySlot = inventorySlot;
        this.hand = hand;
        this.stack = stack;
        this.handler = ((DeepNullItem) stack.getItem()).createHandler(stack);
    }

    @Nullable
    static ClientHeldNull find(PlayerEntity player) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof DeepNullItem) return new ClientHeldNull(player.inventory.selected, Hand.MAIN_HAND, main);
        ItemStack off = player.getOffhandItem();
        if (off.getItem() instanceof DeepNullItem) return new ClientHeldNull(HeldNullActionPacket.OFFHAND_SLOT, Hand.OFF_HAND, off);
        return null;
    }

    /** Selected hotbar Null if any, else the first hotbar Null; -1 when none. */
    static int findHotbarSlot(PlayerInventory inventory) {
        // DampNulls open their tank screen the same way (main line).
        if (dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers.isNull(inventory.getItem(inventory.selected))) return inventory.selected;
        for (int slot = 0; slot < PlayerInventory.getSelectionSize(); slot++) {
            if (dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers.isNull(inventory.getItem(slot))) return slot;
        }
        return -1;
    }

    int selectedSlot() {
        return Math.max(0, Math.min(handler.getSlots() - 1, stack.getOrCreateTag().getInt(DeepNullItem.SELECTED_SLOT_TAG)));
    }
}
