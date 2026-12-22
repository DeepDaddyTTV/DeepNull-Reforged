package dev.deepdaddyttv.deepnullreforged.capability;

import dev.deepdaddyttv.deepnullreforged.dennull.DenNullAutomation;
import dev.deepdaddyttv.deepnullreforged.dennull.DenNullData;
import dev.deepdaddyttv.deepnullreforged.dennull.DenNullUpgradeData;
import dev.deepdaddyttv.deepnullreforged.item.DenNullItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;

public final class DenNullEnergyStorage implements IEnergyStorage {
    private final ItemStack stack;

    public DenNullEnergyStorage(ItemStack stack) {
        this.stack = stack;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        State state = state();
        if (state.capacity <= 0 || state.transferRate <= 0 || maxReceive <= 0) {
            return 0;
        }
        int accepted = Math.max(0, Math.min(maxReceive, Math.min(state.transferRate, state.capacity - state.upgrades.energyStored())));
        if (!simulate && accepted > 0) {
            DenNullData.set(stack, state.data.withUpgrades(state.upgrades.withEnergyStored(state.upgrades.energyStored() + accepted)));
        }
        return accepted;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        State state = state();
        if (state.capacity <= 0 || state.transferRate <= 0 || maxExtract <= 0) {
            return 0;
        }
        int extracted = Math.max(0, Math.min(maxExtract, Math.min(state.transferRate, state.upgrades.energyStored())));
        if (!simulate && extracted > 0) {
            DenNullData.set(stack, state.data.withUpgrades(state.upgrades.withEnergyStored(state.upgrades.energyStored() - extracted)));
        }
        return extracted;
    }

    @Override
    public int getEnergyStored() {
        return state().upgrades.energyStored();
    }

    @Override
    public int getMaxEnergyStored() {
        return state().capacity;
    }

    @Override
    public boolean canExtract() {
        State state = state();
        return state.capacity > 0 && state.transferRate > 0;
    }

    @Override
    public boolean canReceive() {
        State state = state();
        return state.capacity > 0 && state.transferRate > 0;
    }

    private State state() {
        if (!(stack.getItem() instanceof DenNullItem denNullItem)) {
            return State.EMPTY;
        }
        DenNullData data = DenNullData.get(stack);
        DenNullUpgradeData upgrades = data.upgrades();
        return new State(data, upgrades, DenNullAutomation.denEnergyCapacity(denNullItem, upgrades), DenNullAutomation.denEnergyTransfer(denNullItem, upgrades));
    }

    private record State(DenNullData data, DenNullUpgradeData upgrades, int capacity, int transferRate) {
        private static final State EMPTY = new State(DenNullData.EMPTY, DenNullUpgradeData.EMPTY, 0, 0);
    }
}
