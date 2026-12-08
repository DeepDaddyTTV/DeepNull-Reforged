package dev.deepdaddyttv.deepnullreforged.capability;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import net.minecraft.world.item.ItemStack;
import dev.deepdaddyttv.deepnullreforged.platform.energy.IEnergyStorage;

public class DeepNullEnergyStorage implements IEnergyStorage {
    public static final String ENERGY_TAG = "DeepNullEnergy";
    private static final String ENERGY = ENERGY_TAG;
    private final ItemStack owner;
    private final DeepNullTier tier;

    public DeepNullEnergyStorage(ItemStack owner, DeepNullTier tier) {
        this.owner = owner;
        this.tier = tier;
    }

    private boolean deep() {
        return DeepNullData.hasUpgrade(owner, "deep_energy_upgrade");
    }

    private int capacity() {
        if (tier.creative()) return Integer.MAX_VALUE;
        return deep() ? DeepNullConfig.getDeepEnergyCapacity(tier) : DeepNullConfig.getEnergyCapacity(tier);
    }

    private int transfer() {
        if (tier.creative()) return Integer.MAX_VALUE;
        return deep() ? DeepNullConfig.getDeepEnergyTransfer(tier) : DeepNullConfig.getEnergyTransfer(tier);
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        if (!dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.hasEnergy(owner)) return 0;
        if (tier.creative()) return maxReceive;
        int received = Math.min(transfer(), Math.min(maxReceive, capacity() - getEnergyStored()));
        if (!simulate && received > 0) owner.getOrCreateTag().putInt(ENERGY, getEnergyStored() + received);
        return received;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        if (!dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.hasEnergy(owner)) return 0;
        if (tier.creative()) return maxExtract;
        int extracted = Math.min(transfer(), Math.min(maxExtract, getEnergyStored()));
        if (!simulate && extracted > 0) owner.getOrCreateTag().putInt(ENERGY, getEnergyStored() - extracted);
        return extracted;
    }

    @Override
    public int getEnergyStored() {
        if (tier.creative() && dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.hasEnergy(owner)) return Integer.MAX_VALUE;
        return Math.min(owner.getOrCreateTag().getInt(ENERGY), capacity());
    }

    @Override
    public int getMaxEnergyStored() {
        return dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.hasEnergy(owner) ? capacity() : 0;
    }

    @Override
    public boolean canExtract() { return true; }

    @Override
    public boolean canReceive() { return true; }
}
