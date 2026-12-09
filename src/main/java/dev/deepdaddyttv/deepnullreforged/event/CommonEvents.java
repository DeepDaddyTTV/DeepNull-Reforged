package dev.deepdaddyttv.deepnullreforged.event;

import net.minecraft.ChatFormatting;

import net.minecraft.world.InteractionResult;

import net.minecraft.world.InteractionHand;

import dev.deepdaddyttv.deepnullreforged.inventory.UpgradeInstall;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;

import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.integration.jei.DeepNullCraftingTransferSupport;
import dev.deepdaddyttv.deepnullreforged.integration.jei.ServerDeepNullJeiSession;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.eventbus.api.Event;

public final class CommonEvents {
    private static final int THROWN_ITEM_PICKUP_DELAY_TICKS = 20 * 5;

    /**
     * Minecraft skips a block's use when the player sneaks with an item in hand, so a crouching
     * right-click on a filled dock would place the held item instead of taking the Null back.
     * Let the dock handle it; an empty dock keeps the normal behaviour.
     */
    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getPlayer();
        if (event.getHand() == InteractionHand.MAIN_HAND && installOffhandUpgrade(player)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        // An Ender Upgrade keeps its own crouch-click on a dock: it links the docked Null to a channel.
        if (!player.isSecondaryUseActive() || event.getItemStack().isEmpty()
                || event.getItemStack().getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem) {
            return;
        }
        if (event.getWorld().getBlockEntity(event.getPos()) instanceof DeepNullDockBlockEntity dock && dock.hasStoredDeepNull()) {
            event.setUseBlock(Event.Result.ALLOW);
        }
    }

    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() == InteractionHand.MAIN_HAND && installOffhandUpgrade(event.getPlayer())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /**
     * Right-clicking with a Null in the main hand and an upgrade in the off-hand installs the upgrade, if the
     * Upgrades screen would take it. An upgrade it can't take does nothing at all (Ryan: like Mekanism): the
     * click is used up, no screen opens and the upgrade stays in the off-hand.
     */
    private static boolean installOffhandUpgrade(Player player) {
        ItemStack nullStack = player.getMainHandItem();
        ItemStack upgrade = player.getOffhandItem();
        if (!(nullStack.getItem() instanceof DeepNullItem) || !UpgradeInstall.isUpgrade(upgrade)) {
            return false;
        }
        var registries = player.level.registryAccess();
        if (!UpgradeInstall.tryInstall(nullStack, upgrade, registries, true)) {
            return true;
        }
        if (!player.level.isClientSide()) {
            UpgradeInstall.tryInstall(nullStack, upgrade, registries, false);
            UpgradeInstall.tell(player, UpgradeInstall.installedMessage(upgrade).withStyle(ChatFormatting.GREEN));
            if (!player.getAbilities().instabuild) {
                upgrade.shrink(1);
            }
        }
        return true;
    }

    @SubscribeEvent
    public void onItemToss(ItemTossEvent event) {
        ItemEntity itemEntity = event.getEntityItem();
        Player player = event.getPlayer();
        if (!canDeepNullAutoPickup(player, itemEntity.getItem())) {
            return;
        }
        itemEntity.setThrower(player.getUUID());
        itemEntity.setPickUpDelay(THROWN_ITEM_PICKUP_DELAY_TICKS);
    }

    @SubscribeEvent
    public void onItemPickup(EntityItemPickupEvent event) {
        Player player = event.getPlayer();
        if (!DeepNullPlayerState.isGlobalAutoPickupEnabled(player)) {
            return;
        }
        ItemEntity itemEntity = event.getItem();
        if (itemEntity.hasPickUpDelay()) {
            return;
        }
        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty()) {
            return;
        }

        ItemStack remaining = stack.copy();
        boolean insertedAny = false;
        boolean voidOverflow = false;

        for (int slot = 0; slot < player.getInventory().getContainerSize() && !remaining.isEmpty(); slot++) {
            ItemStack candidate = player.getInventory().getItem(slot);
            if (!(candidate.getItem() instanceof DeepNullItem deepNullItem)) {
                continue;
            }

            DeepNullInventory inventory = new DeepNullInventory(deepNullItem.tier(), candidate, player.level.registryAccess(), null);
            if (!inventory.isAutoPickupEnabled()) {
                continue;
            }
            int before = remaining.getCount();
            remaining = inventory.supportsFiltering()
                    ? inventory.insertPickedUpIntoFirstAvailableSlot(remaining, false)
                    : inventory.insertPickedUpIntoMatchingSlots(remaining, false);
            insertedAny |= remaining.getCount() != before;
            if (DeepNullConfig.voidFullItemsOnPickup() && !remaining.isEmpty() && inventory.shouldVoidOverflowingPickup(remaining)) {
                voidOverflow = true;
            }
        }

        if (!insertedAny && !voidOverflow) {
            return;
        }

        if (remaining.isEmpty() || voidOverflow) {
            itemEntity.discard();
            event.setCanceled(true);
        } else {
            // Vanilla's playerTouch already holds this stack and adds it to the inventory after the event,
            // so shrink it in place. Replacing it with setItem would leave vanilla adding the full stack (dupe).
            stack.setCount(remaining.getCount());
        }
    }

    private static boolean canDeepNullAutoPickup(Player player, ItemStack stack) {
        if (stack.isEmpty() || !DeepNullPlayerState.isGlobalAutoPickupEnabled(player)) {
            return false;
        }

        ItemStack remaining = stack.copy();
        for (int slot = 0; slot < player.getInventory().getContainerSize() && !remaining.isEmpty(); slot++) {
            ItemStack candidate = player.getInventory().getItem(slot);
            if (!(candidate.getItem() instanceof DeepNullItem deepNullItem)) {
                continue;
            }

            DeepNullInventory inventory = new DeepNullInventory(deepNullItem.tier(), candidate, player.level.registryAccess(), null);
            if (!inventory.isAutoPickupEnabled()) {
                continue;
            }
            int before = remaining.getCount();
            remaining = inventory.supportsFiltering()
                    ? inventory.insertPickedUpIntoFirstAvailableSlot(remaining, true)
                    : inventory.insertPickedUpIntoMatchingSlots(remaining, true);
            if (remaining.getCount() != before) {
                return true;
            }
            if (DeepNullConfig.voidFullItemsOnPickup() && inventory.shouldVoidOverflowingPickup(remaining)) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public void onContainerClose(PlayerContainerEvent.Close event) {
        Player player = event.getPlayer();
        if (!ServerDeepNullJeiSession.shouldReturn(player, event.getContainer())) {
            return;
        }

        if (DeepNullCraftingTransferSupport.returnCurrentCraftingContents(event.getContainer(), player)) {
            ServerDeepNullJeiSession.clear(player);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        DeepNullPlayerState.copyForClone(event.getOriginal(), event.getPlayer());
    }
}
