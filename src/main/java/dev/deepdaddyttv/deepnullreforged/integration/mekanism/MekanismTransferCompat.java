package dev.deepdaddyttv.deepnullreforged.integration.mekanism;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import mekanism.api.Action;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class MekanismTransferCompat {
    private MekanismTransferCompat() {
    }

    public static @Nullable InteractionResult tryShiftChemicalTransfer(UseOnContext context, DeepNullInventory inventory) {
        if (!inventory.supportsChemicalStorage()) {
            return null;
        }
        java.util.List<IChemicalHandler> targets = MekanismCompat.getBlockChemicalHandlers(context);
        if (targets.isEmpty()) {
            return null;
        }

        if (context.getLevel().isClientSide) {
            return InteractionResult.sidedSuccess(true);
        }

        // Mekanism side configs decide which faces take or give chemicals (a tank's unconfigured faces and its
        // side-less handler are read-only), so try the clicked face first and then the block's other faces.
        boolean moved = false;
        if (inventory.getTransferDirectionMode().allowsInsert()) {
            for (IChemicalHandler target : targets) {
                if (moveChemicalsToTarget(inventory, target)) {
                    moved = true;
                    break;
                }
            }
        }
        if (!moved && inventory.getTransferDirectionMode().allowsExtract()) {
            for (IChemicalHandler target : targets) {
                if (moveChemicalsFromTarget(inventory, target)) {
                    moved = true;
                    break;
                }
            }
        }
        return moved ? InteractionResult.sidedSuccess(false) : InteractionResult.FAIL;
    }

    public static boolean moveChemicalsToTarget(DeepNullInventory inventory, IChemicalHandler target) {
        if (inventory.getTransferOutputMode().isLocked()) {
            return false;
        }
        boolean movedAny = false;
        boolean progressed;
        do {
            progressed = false;
            for (int slot = 0; slot < inventory.getFluidSlotCount(); slot++) {
                StoredChemical stored = inventory.getChemicalInSlot(slot);
                if (stored.isEmpty()) {
                    continue;
                }

                ChemicalStack chemical = MekanismCompat.toChemicalStack(inventory, stored);
                if (chemical.isEmpty()) {
                    continue;
                }
                if (inventory.getTransferOutputMode().matchingOnly() && !targetContainsMatchingChemical(target, chemical)) {
                    continue;
                }

                ChemicalStack remainder = target.insertChemical(chemical.copy(), Action.SIMULATE);
                long inserted = chemical.getAmount() - remainder.getAmount();
                if (inserted <= 0L) {
                    continue;
                }

                StoredChemical drained = inventory.drainChemical(slot, inserted, false);
                if (drained.isEmpty()) {
                    continue;
                }

                ChemicalStack acceptedRemainder = target.insertChemical(MekanismCompat.toChemicalStack(inventory, drained), Action.EXECUTE);
                long accepted = drained.amount() - acceptedRemainder.getAmount();
                if (accepted <= 0L) {
                    inventory.restoreChemical(slot, drained, false);
                    continue;
                }

                if (accepted < drained.amount()) {
                    inventory.restoreChemical(slot, drained.copyWithAmount(drained.amount() - accepted), false);
                }
                movedAny = true;
                progressed = true;
            }
        } while (progressed);
        return movedAny;
    }

    private static boolean targetContainsMatchingChemical(IChemicalHandler target, ChemicalStack candidate) {
        for (int tank = 0; tank < target.getChemicalTanks(); tank++) {
            ChemicalStack targetStack = target.getChemicalInTank(tank);
            if (!targetStack.isEmpty() && ChemicalStack.isSameChemical(targetStack, candidate)) {
                return true;
            }
        }
        return false;
    }

    public static boolean moveChemicalsFromTarget(DeepNullInventory inventory, IChemicalHandler target) {
        boolean movedAny = false;
        boolean progressed;
        do {
            progressed = false;
            for (int tank = 0; tank < target.getChemicalTanks(); tank++) {
                ChemicalStack available = target.getChemicalInTank(tank);
                if (available.isEmpty()) {
                    continue;
                }

                StoredChemical stored = MekanismCompat.fromChemicalStack(available);
                // The tank that holds this chemical; a new chemical goes into the selected tank when it is empty,
                // or else the first empty tank, so a second gas can be taken in once the first tank is full.
                int targetSlot = inventory.findChemicalInsertSlot(stored);
                if (targetSlot < 0) {
                    continue;
                }
                int accepted = inventory.fillChemical(targetSlot, stored, true);
                if (accepted <= 0) {
                    continue;
                }

                ChemicalStack drained = target.extractChemical(tank, accepted, Action.EXECUTE);
                if (drained.isEmpty()) {
                    continue;
                }

                int inserted = inventory.fillChemical(targetSlot, MekanismCompat.fromChemicalStack(drained), false);
                if (inserted <= 0) {
                    target.insertChemical(drained, Action.EXECUTE);
                    continue;
                }

                if (inserted < drained.getAmount()) {
                    target.insertChemical(drained.copyWithAmount(drained.getAmount() - inserted), Action.EXECUTE);
                }
                if (inventory.getSelectedChemical().isEmpty()) {
                    inventory.setSelectedSlot(targetSlot);
                }
                movedAny = true;
                progressed = true;
            }
        } while (progressed);
        return movedAny;
    }

    /**
     * Takes chemicals from the block at {@code source} into the docked DampNull, up to {@code limit} millibuckets. What
     * the filter discards is destroyed; what it blocks and what has no room stays in the block.
     *
     * @return the millibuckets taken
     */
    public static long pullIntoDock(DeepNullDockBlockEntity dock, Level level, BlockPos source, Direction side, long limit) {
        IChemicalHandler other = level.getCapability(Capabilities.CHEMICAL.block(), source, side);
        if (other == null) {
            return 0L;
        }
        IChemicalHandler own = DeepNullChemicalHandler.docked(dock::createInventory);
        long budget = limit;
        for (int tank = 0; tank < other.getChemicalTanks() && budget > 0L; tank++) {
            ChemicalStack available = other.extractChemical(tank, budget, Action.SIMULATE);
            if (available.isEmpty()) {
                continue;
            }
            long accepted = available.getAmount() - own.insertChemical(available.copy(), Action.SIMULATE).getAmount();
            if (accepted <= 0L) {
                continue;
            }
            ChemicalStack taken = other.extractChemical(tank, accepted, Action.EXECUTE);
            if (taken.isEmpty()) {
                continue;
            }
            ChemicalStack refused = own.insertChemical(taken.copy(), Action.EXECUTE);
            if (!refused.isEmpty()) {
                other.insertChemical(refused, Action.EXECUTE);
            }
            budget -= taken.getAmount() - refused.getAmount();
        }
        return limit - budget;
    }
}
