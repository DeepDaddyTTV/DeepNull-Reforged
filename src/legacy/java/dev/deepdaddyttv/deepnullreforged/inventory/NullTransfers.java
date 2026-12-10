package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUseContext;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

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
        CompoundNBT tag = stack.getTag();
        if (tag != null && tag.contains(MODE_TAG, Constants.NBT.TAG_ANY_NUMERIC)) return TransferOutputMode.byId(tag.getInt(MODE_TAG));
        if (tag != null && tag.getBoolean(LOCKED_TAG)) return TransferOutputMode.LOCKED;
        return DeepNullConfig.defaultTransferLocked() ? TransferOutputMode.LOCKED : TransferOutputMode.ALL;
    }

    public static void setOutputMode(ItemStack stack, TransferOutputMode mode) {
        CompoundNBT tag = stack.getOrCreateTag();
        tag.remove(LOCKED_TAG);
        tag.putInt(MODE_TAG, (mode == null ? TransferOutputMode.ALL : mode).ordinal());
    }

    public static TransferDirectionMode directionMode(ItemStack stack) {
        CompoundNBT tag = stack.getTag();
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
    public static ActionResultType tryShiftTransfer(ItemUseContext context) {
        ItemStack stack = context.getItemInHand();
        if (!isNull(stack) || outputMode(stack).isLocked()) return ActionResultType.PASS;
        TileEntity tile = context.getLevel().getBlockEntity(context.getClickedPos());
        if (tile == null) return ActionResultType.PASS;
        // AE2 and Refined Storage blocks only take part through their ME Chest, interfaces and the parts on a cable
        // bus. Their other blocks (drives, controllers, cells) are treated like plain blocks, so the Null places as usual.
        if (isStorageNetworkNonTarget(context.getLevel().getBlockState(context.getClickedPos()).getBlock().getRegistryName())) {
            return ActionResultType.PASS;
        }
        TransferDirectionMode direction = directionMode(stack);
        if (stack.getItem() instanceof DampNullItem) {
            IFluidHandler target = capability(tile, CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, context.getClickedFace());
            boolean hasGas = dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport.isEnabled()
                    && capability(tile, dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport.gasCapability(), context.getClickedFace()) != null;
            if (target == null && !hasGas) return ActionResultType.PASS;
            if (context.getLevel().isClientSide) return ActionResultType.SUCCESS;
            DampNullFluidHandler storage = ((DampNullItem) stack.getItem()).createHandler(stack);
            boolean moved = false;
            if (target != null) {
                moved = direction.allowsInsert() && fluidsToTarget(storage, target, outputMode(stack));
                if (!moved && direction.allowsExtract()) moved = fluidsFromTargetMatching(storage, target);
            }
            // Mekanism gases move the same way, with the same output and direction modes.
            if (!moved && hasGas) {
                moved = dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport.shiftTransfer(tile, context.getClickedFace(),
                        stack, storage, direction, outputMode(stack)) > 0;
            }
            return moved ? ActionResultType.CONSUME : ActionResultType.FAIL;
        }
        IItemHandler target = capability(tile, CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, context.getClickedFace());
        if (target == null) return ActionResultType.PASS;
        if (context.getLevel().isClientSide) return ActionResultType.SUCCESS;
        DeepNullItemHandler storage = ((DeepNullItem) stack.getItem()).createHandler(stack);
        boolean moved = direction.allowsInsert() && itemsToTarget(storage, target, outputMode(stack));
        if (!moved && direction.allowsExtract()) moved = itemsFromTargetMatching(storage, target);
        return moved ? ActionResultType.CONSUME : ActionResultType.FAIL;
    }

    /** True for an AE2 or Refined Storage block that Shift+right-click must not use as a transfer target. */
    public static boolean isStorageNetworkNonTarget(@Nullable ResourceLocation block) {
        if (block == null) return false;
        String path = block.getPath();
        switch (block.getNamespace()) {
            case "appliedenergistics2":
                return !(path.equals("chest") || path.equals("interface") || path.equals("fluid_interface") || path.equals("cable_bus"));
            case "refinedstorage":
                return !(path.equals("interface") || path.equals("fluid_interface"));
            default:
                return false;
        }
    }

    @Nullable
    private static <T> T capability(TileEntity tile, net.minecraftforge.common.capabilities.Capability<T> capability, @Nullable Direction side) {
        T found = tile.getCapability(capability, side).orElse(null);
        return found != null ? found : tile.getCapability(capability, null).orElse(null);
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
