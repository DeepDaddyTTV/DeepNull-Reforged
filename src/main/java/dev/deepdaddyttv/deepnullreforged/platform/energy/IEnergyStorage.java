package dev.deepdaddyttv.deepnullreforged.platform.energy;

/** FE-style energy storage used by the Energy Upgrades; bridged to Team Reborn Energy on Fabric. */
public interface IEnergyStorage {
    int receiveEnergy(int maxReceive, boolean simulate);

    int extractEnergy(int maxExtract, boolean simulate);

    int getEnergyStored();

    int getMaxEnergyStored();

    boolean canExtract();

    boolean canReceive();
}
