package dev.deepdaddyttv.deepnullreforged.event;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.integration.jei.DeepNullCraftingTransferSupport;
import dev.deepdaddyttv.deepnullreforged.integration.jei.ServerDeepNullJeiSession;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import dev.deepdaddyttv.deepnullreforged.registry.ModRecipeSerializers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.TriState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.UpgradeInstall;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.ChatFormatting;

public final class CommonEvents {
    private static final int THROWN_ITEM_PICKUP_DELAY_TICKS = 20 * 5;

    /** Clients aren't sent recipes by default; recipe viewers need the Null Workbench's. */
    @SubscribeEvent
    public void onDatapackSync(OnDatapackSyncEvent event) {
        event.sendRecipes(ModRecipeSerializers.NULL_WORKBENCH_TYPE.get());
    }

    /**
     * Minecraft skips a block's use when the player sneaks with an item in hand, so a crouching
     * right-click on a filled dock would place the held item instead of taking the Null back.
     * Let the dock handle it; an empty dock keeps the normal behaviour.
     */
    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() == InteractionHand.MAIN_HAND && installOffhandUpgrade(player)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        if (!player.isSecondaryUseActive() || event.getItemStack().isEmpty()) {
            return;
        }
        // An Ender Upgrade keeps its own crouch-click on a docked DeepNull: it links it to a channel. An add-on's Null gets the click.
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof DeepNullDockBlockEntity dock && dock.hasDockedNull()
                && !(dock.hasStoredDeepNull() && event.getItemStack().getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem)) {
            event.setUseBlock(TriState.TRUE);
        }
    }

    /** Dock Access also covers breaking the dock, which drops its Null. This catches Creative and mining tools that skip the dig time. */
    @SubscribeEvent
    public void onBreakBlock(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof DeepNullDockBlockEntity dock
                && !dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.mayBreak(event.getPlayer(), dock)) {
            event.setCanceled(true);
            dock.refuse(event.getPlayer());
        }
    }

    /**
     * Says why a dock doesn't crack when a player it refuses mines it, at the start and again at the end: a client that
     * can't tell it is refused has broken the dock by then. Only Creative needs the start cancelled: in Survival the dig
     * makes no progress, and a cancel would start it again every tick.
     */
    @SubscribeEvent
    public void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if ((event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START || event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.STOP)
                && event.getLevel().getBlockEntity(event.getPos()) instanceof DeepNullDockBlockEntity dock
                && !dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.mayBreak(event.getEntity(), dock)) {
            dock.refuse(event.getEntity());
            if (event.getEntity().getAbilities().instabuild) {
                event.setCanceled(true);
            } else if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.STOP
                    && event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                // Minecraft would keep this dig waiting and finish it by itself once the dock is shared, so drop it.
                event.setCanceled(true);
                player.gameMode.handleBlockBreakAction(event.getPos(),
                        net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK,
                        net.minecraft.core.Direction.UP, player.level().getMaxY(), 0);
            }
        }
    }

    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() == InteractionHand.MAIN_HAND && installOffhandUpgrade(event.getEntity())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /**
     * Right-clicking with a Null in the main hand and an upgrade in the off-hand installs the upgrade, if the
     * Upgrades screen would take it. An upgrade it can't take does nothing at all (like Mekanism): the
     * click is used up, no screen opens and the upgrade stays in the off-hand.
     */
    private static boolean installOffhandUpgrade(Player player) {
        ItemStack nullStack = player.getMainHandItem();
        ItemStack upgrade = player.getOffhandItem();
        if (!(nullStack.getItem() instanceof DeepNullItem) || !UpgradeInstall.isUpgrade(upgrade)) {
            return false;
        }
        var registries = player.level().registryAccess();
        if (!UpgradeInstall.tryInstall(nullStack, upgrade, registries, true)) {
            return true;
        }
        if (!player.level().isClientSide()) {
            UpgradeInstall.tryInstall(nullStack, upgrade, registries, false);
            UpgradeInstall.tell(player, UpgradeInstall.installedMessage(upgrade).withStyle(ChatFormatting.GREEN));
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                NullAdvancements.auditCarried(serverPlayer, nullStack);
            }
            if (!player.getAbilities().instabuild) {
                upgrade.shrink(1);
            }
        }
        return true;
    }

    @SubscribeEvent
    public void onItemToss(ItemTossEvent event) {
        Player player = event.getPlayer();
        ItemEntity itemEntity = event.getEntity();
        if (!DeepNullPlayerState.isGlobalAutoPickupEnabled(player)) {
            return;
        }
        AutoPickupResult pickupResult = applyDeepNullAutoPickup(player, itemEntity.getItem(), true);
        if (!pickupResult.handled()) {
            return;
        }
        itemEntity.setThrower(player);
        itemEntity.setPickUpDelay(THROWN_ITEM_PICKUP_DELAY_TICKS);
    }

    @SubscribeEvent
    public void onItemPickup(ItemEntityPickupEvent.Pre event) {
        Player player = event.getPlayer();
        if (!DeepNullPlayerState.isGlobalAutoPickupEnabled(player)) {
            return;
        }
        ItemEntity itemEntity = event.getItemEntity();
        if (itemEntity.hasPickUpDelay()) {
            return;
        }
        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty()) {
            return;
        }

        ItemStack picked = stack.copy();
        AutoPickupResult[] holder = new AutoPickupResult[1];
        // The player is the actor while Auto-Smelting or Compression turns the pickup into something else.
        NullAdvancements.runAs(player, () -> holder[0] = applyDeepNullAutoPickup(player, stack, false));
        AutoPickupResult pickupResult = holder[0];
        if (!pickupResult.handled()) {
            return;
        }
        if (pickupResult.insertedAny()) {
            NullAdvancements.fire(player, NullAdvancements.PICKUP, picked);
        }

        if (pickupResult.remaining().isEmpty() || pickupResult.voidOverflow()) {
            itemEntity.discard();
            event.setCanPickup(TriState.FALSE);
        } else {
            // Vanilla's playerTouch already holds this stack and adds it to the inventory after the event,
            // so shrink it in place. Replacing it with setItem would leave vanilla adding the full stack (dupe).
            stack.setCount(pickupResult.remaining().getCount());
        }
    }

    @SubscribeEvent
    public void onContainerClose(PlayerContainerEvent.Close event) {
        Player player = event.getEntity();
        if (!ServerDeepNullJeiSession.shouldReturn(player, event.getContainer())) {
            return;
        }

        if (DeepNullCraftingTransferSupport.returnCurrentCraftingContents(event.getContainer(), player)) {
            ServerDeepNullJeiSession.clear(player);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        DeepNullPlayerState.copyForClone(event.getOriginal(), event.getEntity());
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
            // A slot's own void limit was set on purpose, so it counts whatever the server option says.
            voidOverflow |= inventory.voidsAboveLimit(remaining);
        }

        // Only what no carried Null stored is discarded: a Null that wants the item goes before one that destroys it.
        for (int slot = 0; slot < player.getInventory().getContainerSize() && !remaining.isEmpty() && !voidOverflow; slot++) {
            ItemStack candidate = player.getInventory().getItem(slot);
            if (candidate.getItem() instanceof DeepNullItem deepNullItem) {
                DeepNullInventory inventory = new DeepNullInventory(deepNullItem.tier(), candidate, player.level().registryAccess(), null);
                voidOverflow = inventory.isAutoPickupEnabled() && inventory.discardsItem(remaining);
            }
        }

        return new AutoPickupResult(remaining, insertedAny, voidOverflow);
    }

    private record AutoPickupResult(ItemStack remaining, boolean insertedAny, boolean voidOverflow) {
        private boolean handled() {
            return insertedAny || voidOverflow;
        }
    }
}
