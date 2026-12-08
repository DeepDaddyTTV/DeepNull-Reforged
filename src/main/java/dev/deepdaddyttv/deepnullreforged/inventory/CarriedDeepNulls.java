package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.integration.trinkets.TrinketsCompat;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;

/**
 * Nulls a player carries: the player's own inventory slots, then Nulls worn in accessory slots (Trinkets).
 *
 * <p>Held-item menus, payloads and hotkeys address a Null by an inventory slot index. A worn Null gets a virtual
 * index of {@link #EQUIPPED_SLOT_BASE} plus its position among the player's worn Nulls; both sides see the same
 * order because the accessory mod syncs the slots.
 */
public final class CarriedDeepNulls {
    public static final int EQUIPPED_SLOT_BASE = 1000;

    private CarriedDeepNulls() {
    }

    /** Worn Nulls, in a stable order. Empty when no accessory mod is loaded. */
    public static List<ItemStack> equipped(Player player) {
        if (ModList.get().isLoaded("trinkets")) {
            return TrinketsCompat.equippedDeepNulls(player);
        }
        return List.of();
    }

    public static boolean isEquippedSlot(int slot) {
        return slot >= EQUIPPED_SLOT_BASE;
    }

    /** The stack at a menu slot index: an inventory slot, or a worn Null. Empty when the index is not valid. */
    public static ItemStack stackAt(Player player, int slot) {
        if (slot >= 0 && slot < player.getInventory().getContainerSize()) {
            return player.getInventory().getItem(slot);
        }
        if (isEquippedSlot(slot)) {
            List<ItemStack> equipped = equipped(player);
            int index = slot - EQUIPPED_SLOT_BASE;
            if (index < equipped.size()) {
                return equipped.get(index);
            }
        }
        return ItemStack.EMPTY;
    }

    /** The first worn Null's slot index, or -1. */
    public static int firstEquippedSlot(Player player) {
        return equipped(player).isEmpty() ? -1 : EQUIPPED_SLOT_BASE;
    }

    /** Every Null in the inventory, then every worn one. */
    public static List<ItemStack> all(Player player) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.getItem() instanceof DeepNullItem) {
                stacks.add(stack);
            }
        }
        stacks.addAll(equipped(player));
        return stacks;
    }
}
