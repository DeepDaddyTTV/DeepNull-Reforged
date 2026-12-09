package dev.deepdaddyttv.deepnullreforged.integration.mekanism;

import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import mekanism.api.Action;
import mekanism.api.chemical.gas.GasStack;
import mekanism.api.chemical.gas.IGasHandler;
import net.minecraft.item.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Mekanism gas tanks over a DampNull (main line Chemical Upgrade, gases only here). A tank holds a fluid or a gas.
 * Taking gas in needs the Chemical Upgrade; stored gas can always be drawn out.
 */
final class DampNullGasHandler implements IGasHandler {
    private final Supplier<ItemStack> owner;
    private final Runnable onChange;

    DampNullGasHandler(Supplier<ItemStack> owner, Runnable onChange) {
        this.owner = owner;
        this.onChange = onChange;
    }

    @Nullable
    private DampNullFluidHandler storage() {
        ItemStack stack = owner.get();
        return stack.getItem() instanceof DampNullItem ? ((DampNullItem) stack.getItem()).createHandler(stack) : null;
    }

    private boolean acceptsGas() {
        return MekanismSupport.isEnabled() && DeepNullUpgrades.has(owner.get(), DeepNullUpgradeType.GAS);
    }

    @Override
    public int getTanks() {
        DampNullFluidHandler storage = storage();
        return storage == null ? 0 : storage.getTanks();
    }

    @Nonnull
    @Override
    public GasStack getChemicalInTank(int tank) {
        DampNullFluidHandler storage = storage();
        if (storage == null) return GasStack.EMPTY;
        return MekanismCompat.stack(storage.gasIn(tank), storage.gasAmount(tank));
    }

    @Override
    public void setChemicalInTank(int tank, @Nonnull GasStack stack) {
        DampNullFluidHandler storage = storage();
        if (storage == null) return;
        if (stack.isEmpty()) storage.setGas(tank, null, 0);
        else storage.setGas(tank, stack.getTypeRegistryName().toString(), stack.getAmount());
        onChange.run();
    }

    @Override
    public long getTankCapacity(int tank) {
        DampNullFluidHandler storage = storage();
        return storage == null || tank < 0 || tank >= storage.getTanks() ? 0L : storage.getTankCapacity(tank);
    }

    @Override
    public boolean isValid(int tank, @Nonnull GasStack stack) {
        DampNullFluidHandler storage = storage();
        if (storage == null || stack.isEmpty() || !acceptsGas()) return false;
        return storage.fillGas(tank, stack.getTypeRegistryName().toString(), 1, false) > 0;
    }

    @Nonnull
    @Override
    public GasStack insertChemical(int tank, @Nonnull GasStack stack, @Nonnull Action action) {
        DampNullFluidHandler storage = storage();
        if (storage == null || stack.isEmpty() || !acceptsGas()) return stack;
        long accepted = storage.fillGas(tank, stack.getTypeRegistryName().toString(), stack.getAmount(), action.execute());
        if (accepted <= 0) return stack;
        if (action.execute()) onChange.run();
        return accepted >= stack.getAmount() ? GasStack.EMPTY : new GasStack(stack, stack.getAmount() - accepted);
    }

    @Nonnull
    @Override
    public GasStack insertChemical(@Nonnull GasStack stack, @Nonnull Action action) {
        DampNullFluidHandler storage = storage();
        if (storage == null || stack.isEmpty() || !acceptsGas()) return stack;
        // Top up the tank already holding this gas, else start an empty one.
        int tank = storage.gasTankFor(stack.getTypeRegistryName().toString());
        return tank < 0 ? stack : insertChemical(tank, stack, action);
    }

    @Nonnull
    @Override
    public GasStack extractChemical(int tank, long amount, @Nonnull Action action) {
        DampNullFluidHandler storage = storage();
        if (storage == null || amount <= 0 || !MekanismSupport.isEnabled()) return GasStack.EMPTY;
        String id = storage.gasIn(tank);
        if (id == null) return GasStack.EMPTY;
        long drained = storage.drainGas(tank, amount, action.execute());
        if (drained <= 0) return GasStack.EMPTY;
        if (action.execute()) onChange.run();
        return MekanismCompat.stack(id, drained);
    }
}
