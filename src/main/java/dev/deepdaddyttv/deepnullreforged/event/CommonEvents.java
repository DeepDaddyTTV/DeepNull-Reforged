package dev.deepdaddyttv.deepnullreforged.event;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class CommonEvents {
    private static final int THROWN_ITEM_PICKUP_DELAY_TICKS = 20 * 5;

    private CommonEvents() {
    }

    public static void register() {
    }

    public static void markPlayerTossedItem(Player player, ItemEntity itemEntity) {
        // Only delay items a DeepNull would immediately reabsorb; unrelated tosses keep vanilla timing.
        if (!DeepNullPlayerState.isGlobalAutoPickupEnabled(player)) {
            return;
        }
        if (!applyDeepNullAutoPickup(player, itemEntity.getItem(), true).handled()) {
            return;
        }
        itemEntity.setThrower(player.getUUID());
        itemEntity.setPickUpDelay(THROWN_ITEM_PICKUP_DELAY_TICKS);
    }

    public static boolean handleItemPickup(Player player, ItemEntity itemEntity) {
        if (!DeepNullPlayerState.isGlobalAutoPickupEnabled(player) || itemEntity.hasPickUpDelay()) {
            return false;
        }

        AutoPickupResult pickupResult = applyDeepNullAutoPickup(player, itemEntity.getItem(), false);
        if (!pickupResult.handled()) {
            return false;
        }

        if (pickupResult.remaining().isEmpty() || pickupResult.voidOverflow()) {
            itemEntity.discard();
            return true;
        }

        itemEntity.setItem(pickupResult.remaining());
        return false;
    }

    private static AutoPickupResult applyDeepNullAutoPickup(Player player, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return new AutoPickupResult(ItemStack.EMPTY, false, false);
        }

        ItemStack remaining = stack.copy();
        boolean insertedAny = false;
        boolean voidOverflow = false;

        for (ItemStack candidate : dev.deepdaddyttv.deepnullreforged.inventory.CarriedDeepNulls.all(player)) {
            if (remaining.isEmpty()) {
                break;
            }
            if (!(candidate.getItem() instanceof DeepNullItem deepNullItem)) {
                continue;
            }

            DeepNullInventory inventory = new DeepNullInventory(deepNullItem.tier(), candidate, player.getLevel().registryAccess(), null);
            if (!inventory.isAutoPickupEnabled()) {
                continue;
            }
            int before = remaining.getCount();
            remaining = inventory.supportsFiltering()
                    ? inventory.insertPickedUpIntoFirstAvailableSlot(remaining, simulate)
                    : inventory.insertPickedUpIntoMatchingSlots(remaining, simulate);
            insertedAny |= remaining.getCount() != before;
            if (DeepNullConfig.voidFullItemsOnPickup() && !remaining.isEmpty() && inventory.shouldVoidOverflowingPickup(remaining)) {
                voidOverflow = true;
            }
        }

        return new AutoPickupResult(remaining, insertedAny, voidOverflow);
    }

    private record AutoPickupResult(ItemStack remaining, boolean insertedAny, boolean voidOverflow) {
        boolean handled() {
            return insertedAny || voidOverflow;
        }
    }
}
