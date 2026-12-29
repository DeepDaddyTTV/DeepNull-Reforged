package dev.deepdaddyttv.deepnullreforged.event;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import org.jetbrains.annotations.Nullable;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import dev.deepdaddyttv.deepnullreforged.inventory.UpgradeInstall;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionResultHolder;
import dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements;

public final class CommonEvents {
    private static final int THROWN_ITEM_PICKUP_DELAY_TICKS = 20 * 5;

    private CommonEvents() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(CommonEvents::onUseBlock);
        UseItemCallback.EVENT.register(CommonEvents::onUseItem);
        AttackBlockCallback.EVENT.register(CommonEvents::onAttackBlock);
        PlayerBlockBreakEvents.BEFORE.register(CommonEvents::beforeBlockBreak);
    }

    /**
     * Minecraft skips a block's use when the player sneaks with an item in hand, so a crouching
     * right-click on a filled dock would place or use the held item instead of taking the Null back.
     * Let the dock handle it; an empty dock keeps the normal behaviour.
     */
    private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (hand == InteractionHand.MAIN_HAND && installOffhandUpgrade(player)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive() || stack.isEmpty()) {
            return InteractionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        if (!(level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) || !dock.hasDockedNull()) {
            return InteractionResult.PASS;
        }
        // An Ender Upgrade keeps its own crouch-click on a docked DeepNull: it links it to a channel. An add-on's Null gets the click.
        if (dock.hasStoredDeepNull() && stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem) {
            return InteractionResult.PASS;
        }
        BlockState state = level.getBlockState(pos);
        ItemInteractionResult result = state.useItemOn(stack, level, player, hand, hit);
        if (!result.consumesAction()) {
            return InteractionResult.PASS;
        }
        // Fabric only sends the click to the server when the client's answer is SUCCESS.
        return level.isClientSide ? InteractionResult.SUCCESS : result.result();
    }

    /** Dock Access also covers breaking the dock, which drops its Null. This catches Creative and mining tools that skip the dig time. */
    private static boolean beforeBlockBreak(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        return !refuseBreaking(player, level, pos);
    }

    /**
     * Says why a dock doesn't crack when a player it refuses starts to mine it. Only Creative needs the cancel: in
     * Survival the dig makes no progress, and a cancel would start it again every tick. CONSUME still sends the click
     * to the server, without the hand swing and particles.
     */
    private static InteractionResult onAttackBlock(Player player, Level level, InteractionHand hand, BlockPos pos, Direction direction) {
        if (player.isSpectator() || !player.canInteractWithBlock(pos, 1.0D) || !refuseBreaking(player, level, pos)) {
            return InteractionResult.PASS;
        }
        return player.getAbilities().instabuild ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    /**
     * Whether a dock at {@code pos} refuses to be broken by this player, who is then told why. Also called at the end of
     * a dig: a client that can't tell it is refused has broken the dock by then, and needs its contents again.
     */
    public static boolean refuseBreaking(Player player, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) || DeepNullDockBlock.mayBreak(player, dock)) {
            return false;
        }
        dock.refuse(player);
        return true;
    }

    private static InteractionResultHolder<ItemStack> onUseItem(Player player, Level level, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!player.isSpectator() && hand == InteractionHand.MAIN_HAND && installOffhandUpgrade(player)) {
            return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
        }
        return InteractionResultHolder.pass(held);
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
        boolean handled() {
            return insertedAny || voidOverflow;
        }
    }
}
