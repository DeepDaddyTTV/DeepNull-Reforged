package dev.deepdaddyttv.deepnullreforged.event;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.UpgradeInstall;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements;

public final class CommonEvents {
    private static final int THROWN_ITEM_PICKUP_DELAY_TICKS = 20 * 5;

    private CommonEvents() {
    }

    public static void register() {
        // Before the recipes, which Fabric API sends in a later phase, so recipe viewers know what to leave out.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) ->
                DeepNullPayloads.sendDisabledItems(player));
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register(CommonEvents::onUseBlock);
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) ->
                hand == net.minecraft.world.InteractionHand.MAIN_HAND && !player.isSpectator() && installOffhandUpgrade(player)
                        ? net.minecraft.world.InteractionResult.SUCCESS
                        : net.minecraft.world.InteractionResult.PASS);
        net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register(CommonEvents::onAttackBlock);
        // This catches Creative and mining tools that skip the dig time.
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
                !refusesBreak(player, level, pos));
    }

    /** Dock Access also covers breaking the dock, which drops its Null. Tells the player if it refuses them. */
    public static boolean refusesBreak(Player player, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity dock
                && !dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.mayBreak(player, dock)) {
            dock.refuse(player);
            return true;
        }
        return false;
    }

    /**
     * Says why a dock doesn't crack when a player it refuses starts mining it. Only Creative needs the click stopped: in
     * Survival the dig makes no progress. On the client, SUCCESS sends the click to the server without breaking the dock.
     */
    static net.minecraft.world.InteractionResult onAttackBlock(Player player, net.minecraft.world.level.Level level,
            net.minecraft.world.InteractionHand hand, net.minecraft.core.BlockPos pos, net.minecraft.core.Direction direction) {
        if (player.isSpectator() || !refusesBreak(player, level, pos) || !player.getAbilities().instabuild) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        return level.isClientSide() ? net.minecraft.world.InteractionResult.SUCCESS : net.minecraft.world.InteractionResult.FAIL;
    }

    /**
     * Right-clicking with a Null in the main hand and an upgrade in the off-hand installs the upgrade, if the
     * Upgrades screen would take it. An upgrade it can't take does nothing at all (like Mekanism): the
     * click is used up, no screen opens and the upgrade stays in the off-hand.
     */
    static boolean installOffhandUpgrade(Player player) {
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
            UpgradeInstall.tell(player, UpgradeInstall.installedMessage(upgrade).withStyle(net.minecraft.ChatFormatting.GREEN));
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                NullAdvancements.auditCarried(serverPlayer, nullStack);
            }
            if (!player.getAbilities().instabuild) {
                upgrade.shrink(1);
            }
        }
        return true;
    }

    /**
     * Minecraft skips a block's use when the player sneaks with an item in hand, so a crouching
     * right-click on a filled dock would place or use the held item instead of taking the Null back.
     * Let the dock handle it; an empty dock keeps the normal behaviour.
     */
    static net.minecraft.world.InteractionResult onUseBlock(Player player, net.minecraft.world.level.Level level,
            net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        if (player.isSpectator()) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && installOffhandUpgrade(player)) {
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        if (!player.isSecondaryUseActive()) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        net.minecraft.core.BlockPos pos = hit.getBlockPos();
        if (!(level.getBlockEntity(pos) instanceof dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity dock)
                || !dock.hasDockedNull()) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        // An Ender Upgrade keeps its own crouch-click on a docked DeepNull: it links it to a channel. An add-on's Null gets the click.
        if (dock.hasStoredDeepNull() && stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        return level.getBlockState(pos).useItemOn(stack, level, player, hand, hit);
    }

    public static void markPlayerTossedItem(Player player, ItemEntity itemEntity) {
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

        ItemStack stack = itemEntity.getItem();
        ItemStack picked = stack.copy();
        AutoPickupResult[] holder = new AutoPickupResult[1];
        // The player is the actor while Auto-Smelting or Compression turns the pickup into something else.
        NullAdvancements.runAs(player, () -> holder[0] = applyDeepNullAutoPickup(player, stack, false));
        AutoPickupResult pickupResult = holder[0];
        if (!pickupResult.handled()) {
            return false;
        }
        if (pickupResult.insertedAny()) {
            NullAdvancements.fire(player, NullAdvancements.PICKUP, picked);
        }

        if (pickupResult.remaining().isEmpty() || pickupResult.voidOverflow()) {
            itemEntity.discard();
            return true;
        }

        // Shrink the entity's own stack in place, as on NeoForge, so anything that already holds this stack
        // (vanilla's playerTouch included) only hands the leftover to the inventory.
        itemEntity.getItem().setCount(pickupResult.remaining().getCount());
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
