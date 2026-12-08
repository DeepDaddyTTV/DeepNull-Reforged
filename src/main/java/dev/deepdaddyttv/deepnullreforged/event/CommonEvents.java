package dev.deepdaddyttv.deepnullreforged.event;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class CommonEvents {
    private static final int THROWN_ITEM_PICKUP_DELAY_TICKS = 20 * 10;

    private CommonEvents() {
    }

    public static void register() {
    }

    /** The anvil result for a card copy (see {@link EnderUpgradeItem#anvilCopy}), or empty when it is not one. */
    public static ItemStack enderCardAnvilCopy(ItemStack left, ItemStack right) {
        return EnderUpgradeItem.anvilCopy(left, right);
    }

    // The anvil uses up the left input, so hand the original card back after a copy.
    public static void returnCopiedEnderCard(Player player, ItemStack left, ItemStack right, ItemStack output) {
        if (player.level().isClientSide()
                || EnderUpgradeItem.anvilCopy(left, right).isEmpty()
                || !EnderUpgradeItem.sameChannel(left, output)) {
            return;
        }
        ItemStack original = left.copyWithCount(1);
        if (!player.getInventory().add(original)) {
            player.drop(original, false);
        }
    }

    public static void markPlayerTossedItem(Player player, ItemEntity itemEntity) {
        // Only delay items a DeepNull would immediately reabsorb; unrelated tosses keep vanilla timing.
        if (!DeepNullPlayerState.isGlobalAutoPickupEnabled(player)) {
            return;
        }
        if (!applyDeepNullAutoPickup(player, itemEntity.getItem(), true).handled()) {
            return;
        }
        itemEntity.setThrower(player);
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

        for (int slot = 0; slot < player.getInventory().getContainerSize() && !remaining.isEmpty(); slot++) {
            ItemStack candidate = player.getInventory().getItem(slot);
            if (!(candidate.getItem() instanceof DeepNullItem deepNullItem)) {
                continue;
            }

            DeepNullInventory inventory = new DeepNullInventory(deepNullItem.tier(), candidate, player.level().registryAccess(), null);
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
