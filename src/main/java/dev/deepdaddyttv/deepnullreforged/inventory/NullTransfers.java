package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.Direction;
import dev.deepdaddyttv.deepnullreforged.platform.Constants;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidUtil;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler;
import dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandler;
import dev.deepdaddyttv.deepnullreforged.platform.transfer.StorageItemHandler;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;

import javax.annotation.Nullable;

/**
 * Main-line Shift+right-click transfers between a carried Null and a block's inventory or tanks. The output mode
 * (All, Matching, Locked) decides what leaves the Null and the direction mode (Omnidirectional, Insert, Extract)
 * decides which ways items move. Both live on the Null's stack tag, like the other per-Null settings on 1.16.5.
 */
public final class NullTransfers {
    public static final String MODE_TAG = "TransferMode";
    public static final String DIRECTION_TAG = "TransferDirection";
    /** Older saves stored only a lock flag. */
    public static final String LOCKED_TAG = "TransferLocked";
    // Guards the "keep going while something moved" loops against handlers that never run dry.
    private static final int MAX_PASSES = 64;

    private NullTransfers() {
    }

    public static boolean isNull(ItemStack stack) {
        return stack.getItem() instanceof DeepNullItem || stack.getItem() instanceof DampNullItem;
    }

    public static TransferOutputMode outputMode(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(MODE_TAG, Constants.NBT.TAG_ANY_NUMERIC)) return TransferOutputMode.byId(tag.getInt(MODE_TAG));
        if (tag != null && tag.getBoolean(LOCKED_TAG)) return TransferOutputMode.LOCKED;
        return DeepNullConfig.defaultTransferLocked() ? TransferOutputMode.LOCKED : TransferOutputMode.ALL;
    }

    public static void setOutputMode(ItemStack stack, TransferOutputMode mode) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.remove(LOCKED_TAG);
        tag.putInt(MODE_TAG, (mode == null ? TransferOutputMode.ALL : mode).ordinal());
    }

    public static TransferDirectionMode directionMode(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(DIRECTION_TAG, Constants.NBT.TAG_ANY_NUMERIC)
                ? TransferDirectionMode.byId(tag.getInt(DIRECTION_TAG)) : TransferDirectionMode.OMNIDIRECTIONAL;
    }

    public static void setDirectionMode(ItemStack stack, TransferDirectionMode mode) {
        stack.getOrCreateTag().putInt(DIRECTION_TAG, (mode == null ? TransferDirectionMode.OMNIDIRECTIONAL : mode).ordinal());
    }

    /**
     * Shift+right-click on a block with a carried Null. PASS when the Null is locked or the block has no matching
     * storage, so the click falls through to the Null's normal use.
     */
    public static InteractionResult tryShiftTransfer(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (!isNull(stack) || outputMode(stack).isLocked()) return InteractionResult.PASS;
        TransferDirectionMode direction = directionMode(stack);
        if (stack.getItem() instanceof DampNullItem) {
            IFluidHandler target = FluidUtil.getFluidHandler(context.getLevel(), context.getClickedPos(), context.getClickedFace());
            if (target == null) return InteractionResult.PASS;
            if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
            DampNullFluidHandler storage = ((DampNullItem) stack.getItem()).createHandler(stack);
            boolean moved = direction.allowsInsert() && fluidsToTarget(storage, target, outputMode(stack));
            if (!moved && direction.allowsExtract()) moved = fluidsFromTargetMatching(storage, target);
            return moved ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }
        Storage<ItemVariant> found = FluidUtil.clientSafe(context.getLevel(),
                () -> ItemStorage.SIDED.find(context.getLevel(), context.getClickedPos(), context.getClickedFace()));
        IItemHandler target = found == null ? null : new StorageItemHandler(found);
        if (target == null) return InteractionResult.PASS;
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        DeepNullItemHandler storage = ((DeepNullItem) stack.getItem()).createHandler(stack);
        boolean moved = direction.allowsInsert() && itemsToTarget(storage, target, outputMode(stack));
        if (!moved && direction.allowsExtract()) moved = itemsFromTargetMatching(storage, target);
        return moved ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }


    /** Moves what each slot can give (above its keep amount) into the target. Matching only fills stacks the target already has. */
    public static boolean itemsToTarget(DeepNullItemHandler storage, IItemHandler target, TransferOutputMode mode) {
        if (mode.isLocked()) return false;
        boolean movedAny = false;
        boolean progressed = true;
        for (int pass = 0; pass < MAX_PASSES && progressed; pass++) {
            progressed = false;
            for (int slot = 0; slot < storage.getSlots(); slot++) {
                ItemStack extractable = storage.getExtractableStackInSlot(slot);
                if (extractable.isEmpty()) continue;
                if (mode.matchingOnly() && !targetHolds(target, extractable)) continue;
                ItemStack remaining = extractable.copy();
                for (int targetSlot = 0; targetSlot < target.getSlots() && !remaining.isEmpty(); targetSlot++) {
                    ItemStack present = target.getStackInSlot(targetSlot);
                    if (mode.matchingOnly() && !present.isEmpty() && !ItemStack.isSame(present, extractable)) continue;
                    remaining = target.insertItem(targetSlot, remaining, false);
                }
                int moved = extractable.getCount() - remaining.getCount();
                if (moved <= 0) continue;
                storage.extractItem(slot, moved, false);
                movedAny = true;
                progressed = true;
            }
        }
        return movedAny;
    }

    /** Pulls from the target only what fits into slots that already hold the same item. */
    public static boolean itemsFromTargetMatching(DeepNullItemHandler storage, IItemHandler target) {
        boolean movedAny = false;
        for (int targetSlot = 0; targetSlot < target.getSlots(); targetSlot++) {
            ItemStack preview = target.getStackInSlot(targetSlot);
            if (preview.isEmpty()) continue;
            int accepted = preview.getCount() - insertExisting(storage, preview.copy(), true).getCount();
            if (accepted <= 0) continue;
            ItemStack extracted = target.extractItem(targetSlot, accepted, false);
            if (extracted.isEmpty()) continue;
            ItemStack leftover = insertExisting(storage, extracted, false);
            if (!leftover.isEmpty()) giveBack(target, targetSlot, leftover);
            if (leftover.getCount() < extracted.getCount()) movedAny = true;
        }
        return movedAny;
    }

    public static boolean fluidsToTarget(DampNullFluidHandler storage, IFluidHandler target, TransferOutputMode mode) {
        if (mode.isLocked()) return false;
        boolean movedAny = false;
        for (int tank = 0; tank < storage.getTanks(); tank++) {
            FluidStack stored = storage.getFluidInTank(tank);
            if (stored.isEmpty()) continue;
            if (mode.matchingOnly() && !targetHolds(target, stored)) continue;
            int accepted = target.fill(stored.copy(), IFluidHandler.FluidAction.SIMULATE);
            if (accepted <= 0) continue;
            FluidStack request = stored.copy();
            request.setAmount(accepted);
            FluidStack drained = storage.drain(request, IFluidHandler.FluidAction.EXECUTE);
            if (drained.isEmpty()) continue;
            int filled = target.fill(drained, IFluidHandler.FluidAction.EXECUTE);
            if (filled < drained.getAmount()) {
                FluidStack back = drained.copy();
                back.setAmount(drained.getAmount() - filled);
                storage.fill(back, IFluidHandler.FluidAction.EXECUTE);
            }
            if (filled > 0) movedAny = true;
        }
        return movedAny;
    }

    public static boolean fluidsFromTargetMatching(DampNullFluidHandler storage, IFluidHandler target) {
        boolean movedAny = false;
        for (int tank = 0; tank < target.getTanks(); tank++) {
            FluidStack available = target.getFluidInTank(tank);
            if (available.isEmpty()) continue;
            int accepted = storage.fillExisting(available.copy(), IFluidHandler.FluidAction.SIMULATE);
            if (accepted <= 0) continue;
            FluidStack request = available.copy();
            request.setAmount(accepted);
            FluidStack drained = target.drain(request, IFluidHandler.FluidAction.EXECUTE);
            if (drained.isEmpty()) continue;
            int inserted = storage.fillExisting(drained, IFluidHandler.FluidAction.EXECUTE);
            if (inserted < drained.getAmount()) {
                FluidStack back = drained.copy();
                back.setAmount(drained.getAmount() - inserted);
                target.fill(back, IFluidHandler.FluidAction.EXECUTE);
            }
            if (inserted > 0) movedAny = true;
        }
        return movedAny;
    }

    private static ItemStack insertExisting(DeepNullItemHandler storage, ItemStack stack, boolean simulate) {
        ItemStack remaining = stack;
        for (int slot = 0; slot < storage.getSlots() && !remaining.isEmpty(); slot++) {
            ItemStack existing = storage.getStackInSlot(slot);
            if (existing.isEmpty() || !ItemStack.isSame(existing, remaining) || !ItemStack.tagMatches(existing, remaining)) continue;
            remaining = storage.insertItem(slot, remaining, simulate);
        }
        return remaining;
    }

    private static void giveBack(IItemHandler target, int preferredSlot, ItemStack stack) {
        ItemStack remaining = target.insertItem(preferredSlot, stack, false);
        for (int slot = 0; slot < target.getSlots() && !remaining.isEmpty(); slot++) {
            if (slot != preferredSlot) remaining = target.insertItem(slot, remaining, false);
        }
    }

    private static boolean targetHolds(IItemHandler target, ItemStack stack) {
        for (int slot = 0; slot < target.getSlots(); slot++) {
            if (ItemStack.isSame(target.getStackInSlot(slot), stack)) return true;
        }
        return false;
    }

    private static boolean targetHolds(IFluidHandler target, FluidStack stack) {
        for (int tank = 0; tank < target.getTanks(); tank++) {
            if (target.getFluidInTank(tank).isFluidEqual(stack)) return true;
        }
        return false;
    }
}
