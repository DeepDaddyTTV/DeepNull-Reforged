package dev.deepdaddyttv.deepnullreforged.integration.mekanism;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import mekanism.api.Action;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public final class DeepNullChemicalHandler implements IChemicalHandler {
    private final Supplier<@Nullable DeepNullInventory> inventorySupplier;
    private final int fixedTank;
    private final boolean swallowsDiscarded;

    public DeepNullChemicalHandler(DeepNullInventory inventory, ItemStack container) {
        this(inventory, container, -1);
    }

    public DeepNullChemicalHandler(DeepNullInventory inventory, ItemStack container, int fixedTank) {
        this(() -> inventory, fixedTank, false);
    }

    public DeepNullChemicalHandler(Supplier<@Nullable DeepNullInventory> inventorySupplier) {
        this(inventorySupplier, -1, false);
    }

    private DeepNullChemicalHandler(Supplier<@Nullable DeepNullInventory> inventorySupplier, int fixedTank, boolean swallowsDiscarded) {
        this.inventorySupplier = inventorySupplier;
        this.fixedTank = fixedTank;
        this.swallowsDiscarded = swallowsDiscarded;
    }

    /** For tubes aimed at a docked DampNull and the dock's own Pull faces: destroys what its filter discards. Every other handler only refuses it. */
    static DeepNullChemicalHandler docked(Supplier<@Nullable DeepNullInventory> inventorySupplier) {
        return new DeepNullChemicalHandler(inventorySupplier, -1, true);
    }

    private boolean swallows(DeepNullInventory inventory, ChemicalStack stack) {
        return swallowsDiscarded && inventory.discardsChemical(MekanismCompat.fromChemicalStack(stack));
    }

    @Override
    public int getChemicalTanks() {
        DeepNullInventory inventory = currentInventory();
        return inventory == null ? 0 : fixedTank >= 0 ? 1 : inventory.getFluidSlotCount();
    }

    @Override
    public ChemicalStack getChemicalInTank(int tank) {
        DeepNullInventory inventory = currentInventory();
        int actualTank = actualTank(inventory, tank);
        if (actualTank < 0) {
            return ChemicalStack.EMPTY;
        }
        return MekanismCompat.toChemicalStack(inventory, inventory.getChemicalInSlot(actualTank));
    }

    @Override
    public void setChemicalInTank(int tank, ChemicalStack stack) {
        DeepNullInventory inventory = currentInventory();
        int actualTank = actualTank(inventory, tank);
        if (actualTank < 0) {
            return;
        }
        if (stack.isEmpty()) {
            inventory.clearFluidSlot(actualTank);
            return;
        }
        inventory.setChemicalInSlot(actualTank, MekanismCompat.fromChemicalStack(stack));
    }

    @Override
    public long getChemicalTankCapacity(int tank) {
        DeepNullInventory inventory = currentInventory();
        int actualTank = actualTank(inventory, tank);
        return actualTank < 0 ? 0L : inventory.getFluidCapacity();
    }

    @Override
    public boolean isValid(int tank, ChemicalStack stack) {
        DeepNullInventory inventory = currentInventory();
        int actualTank = actualTank(inventory, tank);
        if (actualTank < 0 || stack.isEmpty()) {
            return false;
        }
        return swallows(inventory, stack)
                || !inventory.hasFluidInSlot(actualTank) && inventory.passesFilter(MekanismCompat.fromChemicalStack(stack));
    }

    @Override
    public ChemicalStack insertChemical(int tank, ChemicalStack stack, Action action) {
        DeepNullInventory inventory = currentInventory();
        int actualTank = actualTank(inventory, tank);
        if (actualTank < 0 || stack.isEmpty()) {
            return stack;
        }
        if (swallows(inventory, stack)) {
            return ChemicalStack.EMPTY;
        }

        int inserted = inventory.fillChemical(actualTank, MekanismCompat.fromChemicalStack(stack), action.simulate());
        if (inserted <= 0) {
            return stack;
        }
        return stack.copyWithAmount(stack.getAmount() - inserted);
    }

    @Override
    public ChemicalStack insertChemical(ChemicalStack stack, Action action) {
        DeepNullInventory inventory = currentInventory();
        if (inventory == null || stack.isEmpty()) {
            return stack;
        }
        if (swallows(inventory, stack)) {
            return ChemicalStack.EMPTY;
        }

        int actualTank = fixedTank >= 0
                ? fixedTank
                : inventory.findChemicalInsertSlot(MekanismCompat.fromChemicalStack(stack));
        if (actualTank < 0) {
            return stack;
        }

        return insertChemical(fixedTank >= 0 ? 0 : actualTank, stack, action);
    }

    @Override
    public ChemicalStack extractChemical(int tank, long amount, Action action) {
        DeepNullInventory inventory = currentInventory();
        int actualTank = actualTank(inventory, tank);
        if (actualTank < 0 || amount <= 0L) {
            return ChemicalStack.EMPTY;
        }
        StoredChemical drained = inventory.drainChemical(actualTank, amount, action.simulate());
        return MekanismCompat.toChemicalStack(inventory, drained);
    }

    private @Nullable DeepNullInventory currentInventory() {
        DeepNullInventory inventory = inventorySupplier.get();
        return inventory != null && inventory.supportsChemicalStorage() ? inventory : null;
    }

    private int actualTank(@Nullable DeepNullInventory inventory, int tank) {
        if (inventory == null) {
            return -1;
        }
        if (fixedTank >= 0) {
            return tank == 0 && fixedTank < inventory.getFluidSlotCount() ? fixedTank : -1;
        }
        return tank >= 0 && tank < inventory.getFluidSlotCount() ? tank : -1;
    }
}
