package dev.deepdaddyttv.deepnullreforged.integration.mekanism;


import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import mekanism.api.Action;
import mekanism.api.chemical.gas.GasStack;
import mekanism.api.chemical.gas.IGasHandler;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public final class DeepNullChemicalHandler implements IGasHandler {
    private final Supplier<@Nullable DeepNullInventory> inventorySupplier;
    private final int fixedTank;

    public DeepNullChemicalHandler(DeepNullInventory inventory, ItemStack container) {
        this(inventory, container, -1);
    }

    public DeepNullChemicalHandler(DeepNullInventory inventory, ItemStack container, int fixedTank) {
        this(() -> inventory, fixedTank);
    }

    public DeepNullChemicalHandler(Supplier<@Nullable DeepNullInventory> inventorySupplier) {
        this(inventorySupplier, -1);
    }

    private DeepNullChemicalHandler(Supplier<@Nullable DeepNullInventory> inventorySupplier, int fixedTank) {
        this.inventorySupplier = inventorySupplier;
        this.fixedTank = fixedTank;
    }

    @Override
    public GasStack getEmptyStack() {
        return GasStack.EMPTY;
    }

    @Override
    public int getTanks() {
        DeepNullInventory inventory = currentInventory();
        return inventory == null ? 0 : fixedTank >= 0 ? 1 : inventory.getFluidSlotCount();
    }

    @Override
    public GasStack getChemicalInTank(int tank) {
        DeepNullInventory inventory = currentInventory();
        int actualTank = actualTank(inventory, tank);
        if (actualTank < 0) {
            return GasStack.EMPTY;
        }
        return MekanismCompat.toChemicalStack(inventory, inventory.getChemicalInSlot(actualTank));
    }

    @Override
    public void setChemicalInTank(int tank, GasStack stack) {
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
    public long getTankCapacity(int tank) {
        DeepNullInventory inventory = currentInventory();
        int actualTank = actualTank(inventory, tank);
        return actualTank < 0 ? 0L : inventory.getFluidCapacity();
    }

    @Override
    public boolean isValid(int tank, GasStack stack) {
        DeepNullInventory inventory = currentInventory();
        int actualTank = actualTank(inventory, tank);
        if (actualTank < 0 || stack.isEmpty()) {
            return false;
        }
        return !inventory.hasFluidInSlot(actualTank);
    }

    @Override
    public GasStack insertChemical(int tank, GasStack stack, Action action) {
        DeepNullInventory inventory = currentInventory();
        int actualTank = actualTank(inventory, tank);
        if (actualTank < 0 || stack.isEmpty()) {
            return stack;
        }

        int inserted = inventory.fillChemical(actualTank, MekanismCompat.fromChemicalStack(stack), action.simulate());
        if (inserted <= 0) {
            return stack;
        }
        return MekanismCompat.copyWithAmount(stack, stack.getAmount() - inserted);
    }

    @Override
    public GasStack insertChemical(GasStack stack, Action action) {
        DeepNullInventory inventory = currentInventory();
        if (inventory == null || stack.isEmpty()) {
            return stack;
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
    public GasStack extractChemical(int tank, long amount, Action action) {
        DeepNullInventory inventory = currentInventory();
        int actualTank = actualTank(inventory, tank);
        if (actualTank < 0 || amount <= 0L) {
            return GasStack.EMPTY;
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
