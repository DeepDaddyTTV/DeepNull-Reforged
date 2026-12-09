package dev.deepdaddyttv.deepnullreforged.event;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import dev.deepdaddyttv.deepnullreforged.compat.ItemInteractionResult;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import dev.deepdaddyttv.deepnullreforged.inventory.UpgradeInstall;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionResultHolder;

public final class CommonEvents {
    private static final int THROWN_ITEM_PICKUP_DELAY_TICKS = 20 * 5;

    private CommonEvents() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(CommonEvents::onUseBlock);
        UseItemCallback.EVENT.register(CommonEvents::onUseItem);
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
        // An Ender Upgrade keeps its own crouch-click on a dock: it links the docked Null to a channel.
        if (!player.isSecondaryUseActive() || stack.isEmpty()
                || stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem) {
            return InteractionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        if (!(level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) || !dock.hasStoredDeepNull()) {
            return InteractionResult.PASS;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DeepNullDockBlock dockBlock)) {
            return InteractionResult.PASS;
        }
        ItemInteractionResult result = dockBlock.useItemOn(stack, state, level, pos, player, hand, hit);
        return result.consumesAction() ? result.result() : InteractionResult.PASS;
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
     * Upgrades screen would take it. An upgrade it can't take does nothing at all (Ryan: like Mekanism): the
     * click is used up, no screen opens and the upgrade stays in the off-hand.
     */
    private static boolean installOffhandUpgrade(Player player) {
        ItemStack nullStack = player.getMainHandItem();
        ItemStack upgrade = player.getOffhandItem();
        if (!(nullStack.getItem() instanceof DeepNullItem) || !UpgradeInstall.isUpgrade(upgrade)) {
            return false;
        }
        var registries = player.getLevel().registryAccess();
        if (!UpgradeInstall.tryInstall(nullStack, upgrade, registries, true)) {
            return true;
        }
        if (!player.getLevel().isClientSide()) {
            UpgradeInstall.tryInstall(nullStack, upgrade, registries, false);
            UpgradeInstall.tell(player, UpgradeInstall.installedMessage(upgrade).withStyle(ChatFormatting.GREEN));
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

        // Shrink the entity's own stack in place, so vanilla's playerTouch adds only what is left, however it
        // reads the stack. Replacing it with setItem duped on lines where vanilla had already read the original.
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
