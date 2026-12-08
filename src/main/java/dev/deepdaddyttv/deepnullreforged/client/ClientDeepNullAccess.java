package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.inventory.CarriedDeepNulls;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class ClientDeepNullAccess {
    private ClientDeepNullAccess() {
    }

    public static int findFirstDeepNullSlot(Inventory inventory) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).getItem() instanceof DeepNullItem) {
                return slot;
            }
        }
        return -1;
    }

    public static int findHotbarDeepNullSlot(Inventory inventory) {
        int selected = inventory.selected;
        if (selected >= 0 && selected < Inventory.getSelectionSize() && inventory.getItem(selected).getItem() instanceof DeepNullItem) {
            return selected;
        }
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (inventory.getItem(slot).getItem() instanceof DeepNullItem) {
                return slot;
            }
        }
        return -1;
    }

    public static @Nullable HeldDeepNull findHeldDeepNull(Player player) {
        int mainHandSlot = player.getInventory().selected;
        ItemStack mainHandStack = player.getInventory().getItem(mainHandSlot);
        if (mainHandStack.getItem() instanceof DeepNullItem deepNullItem) {
            return new HeldDeepNull(
                    mainHandSlot,
                    mainHandStack,
                    new DeepNullInventory(deepNullItem.tier(), mainHandStack, player.getLevel().registryAccess(), null)
            );
        }

        ItemStack offhandStack = player.getOffhandItem();
        if (offhandStack.getItem() instanceof DeepNullItem deepNullItem) {
            return new HeldDeepNull(
                    40,
                    offhandStack,
                    new DeepNullInventory(deepNullItem.tier(), offhandStack, player.getLevel().registryAccess(), null)
            );
        }

        return null;
    }

    /**
     * The held Null, or else the first Null worn in an accessory slot. For the HUD and the toggle and cycle hotkeys;
     * shift-scroll and pick-block stay on held Nulls so a worn one does not take over vanilla controls.
     */
    public static @Nullable HeldDeepNull findHeldOrWornDeepNull(Player player) {
        HeldDeepNull held = findHeldDeepNull(player);
        if (held != null) {
            return held;
        }
        int wornSlot = CarriedDeepNulls.firstEquippedSlot(player);
        ItemStack wornStack = CarriedDeepNulls.stackAt(player, wornSlot);
        if (wornStack.getItem() instanceof DeepNullItem deepNullItem) {
            return new HeldDeepNull(
                    wornSlot,
                    wornStack,
                    new DeepNullInventory(deepNullItem.tier(), wornStack, player.getLevel().registryAccess(), null)
            );
        }

        return null;
    }

    public record HeldDeepNull(int inventorySlot, ItemStack stack, DeepNullInventory inventory) {
    }

    public static @Nullable HeldDeepNullPreview peekHeldDeepNull(Player player) {
        int mainHandSlot = player.getInventory().selected;
        ItemStack mainHandStack = player.getInventory().getItem(mainHandSlot);
        if (mainHandStack.getItem() instanceof DeepNullItem deepNullItem) {
            return new HeldDeepNullPreview(
                    mainHandSlot,
                    mainHandStack,
                    DeepNullInventory.peekSelectedForRender(
                            mainHandStack,
                            deepNullItem instanceof DampNullItem,
                            player.getLevel().registryAccess()
                    )
            );
        }

        ItemStack offhandStack = player.getOffhandItem();
        if (offhandStack.getItem() instanceof DeepNullItem deepNullItem) {
            return new HeldDeepNullPreview(
                    40,
                    offhandStack,
                    DeepNullInventory.peekSelectedForRender(
                            offhandStack,
                            deepNullItem instanceof DampNullItem,
                            player.getLevel().registryAccess()
                    )
            );
        }

        int wornSlot = CarriedDeepNulls.firstEquippedSlot(player);
        ItemStack wornStack = CarriedDeepNulls.stackAt(player, wornSlot);
        if (wornStack.getItem() instanceof DeepNullItem deepNullItem) {
            return new HeldDeepNullPreview(
                    wornSlot,
                    wornStack,
                    DeepNullInventory.peekSelectedForRender(
                            wornStack,
                            deepNullItem instanceof DampNullItem,
                            player.getLevel().registryAccess()
                    )
            );
        }

        return null;
    }

    public record HeldDeepNullPreview(
            int inventorySlot,
            ItemStack stack,
            DeepNullInventory.SelectedRenderPreview preview
    ) {
    }
}
