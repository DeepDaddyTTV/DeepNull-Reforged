package dev.deepdaddyttv.deepnullreforged.integration.mekanism;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import mekanism.api.Action;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One chemical handler over the DampNulls with a Chemical Upgrade on a Null Controller, tanks in member priority order.
 * What a member's filter discards is destroyed only when no member stores it.
 */
final class ControllerChemicalHandler implements IChemicalHandler {
    /** A member's own handler refuses what its filter discards. */
    private record Part(DeepNullDockBlockEntity dock, IChemicalHandler handler, boolean mayExtract) {
        private boolean discards(ChemicalStack stack) {
            DeepNullInventory inventory = stack.isEmpty() ? null : dock.createInventory();
            return inventory != null && inventory.discardsChemical(MekanismCompat.fromChemicalStack(stack));
        }
    }

    private record Located(Part part, int tank) {
    }

    private final NullControllerBlockEntity controller;

    ControllerChemicalHandler(NullControllerBlockEntity controller) {
        this.controller = controller;
    }

    private List<Part> parts() {
        List<Part> parts = new ArrayList<>();
        for (NullControllerBlockEntity.SharedDock shared : controller.getSharedDocks()) {
            DeepNullDockBlockEntity dock = shared.dock();
            DeepNullInventory inventory = dock.createInventory();
            if (inventory != null && inventory.supportsChemicalStorage()) {
                parts.add(new Part(dock, new DeepNullChemicalHandler(dock::createInventory), shared.mayExtract()));
            }
        }
        return parts;
    }

    private @Nullable Located locate(int tank) {
        int offset = tank;
        for (Part part : parts()) {
            int size = part.handler().getChemicalTanks();
            if (offset >= 0 && offset < size) {
                return new Located(part, offset);
            }
            offset -= size;
        }
        return null;
    }

    @Override
    public int getChemicalTanks() {
        return parts().stream().mapToInt(part -> part.handler().getChemicalTanks()).sum();
    }

    @Override
    public ChemicalStack getChemicalInTank(int tank) {
        Located at = locate(tank);
        return at == null ? ChemicalStack.EMPTY : at.part().handler().getChemicalInTank(at.tank());
    }

    @Override
    public void setChemicalInTank(int tank, ChemicalStack stack) {
        Located at = locate(tank);
        if (at != null) {
            at.part().handler().setChemicalInTank(at.tank(), stack);
        }
    }

    @Override
    public long getChemicalTankCapacity(int tank) {
        Located at = locate(tank);
        return at == null ? 0L : at.part().handler().getChemicalTankCapacity(at.tank());
    }

    @Override
    public boolean isValid(int tank, ChemicalStack stack) {
        Located at = locate(tank);
        return at != null && (at.part().handler().isValid(at.tank(), stack) || at.part().discards(stack));
    }

    /** Inserting into one tank goes to the members as a whole, as with items. */
    @Override
    public ChemicalStack insertChemical(int tank, ChemicalStack stack, Action action) {
        return locate(tank) == null ? stack : insertChemical(stack, action);
    }

    /**
     * Members already holding the chemical first, then the rest, each in priority order. What none of them stores is
     * destroyed if a member's filter discards it, and refused otherwise.
     */
    @Override
    public ChemicalStack insertChemical(ChemicalStack stack, Action action) {
        List<Part> members = parts();
        ChemicalStack remaining = stack;
        for (int pass = 0; pass < 2 && !remaining.isEmpty(); pass++) {
            for (Part part : members) {
                if (holds(part.handler(), stack) != (pass == 0)) {
                    continue;
                }
                remaining = part.handler().insertChemical(remaining, action);
                if (remaining.isEmpty()) {
                    break;
                }
            }
        }
        if (!remaining.isEmpty() && members.stream().anyMatch(part -> part.discards(stack))) {
            return ChemicalStack.EMPTY;
        }
        return remaining;
    }

    @Override
    public ChemicalStack extractChemical(int tank, long amount, Action action) {
        Located at = locate(tank);
        return at == null || !at.part().mayExtract() ? ChemicalStack.EMPTY : at.part().handler().extractChemical(at.tank(), amount, action);
    }

    private static boolean holds(IChemicalHandler handler, ChemicalStack stack) {
        for (int tank = 0; tank < handler.getChemicalTanks(); tank++) {
            ChemicalStack stored = handler.getChemicalInTank(tank);
            if (!stored.isEmpty() && ChemicalStack.isSameChemical(stored, stack)) {
                return true;
            }
        }
        return false;
    }
}
