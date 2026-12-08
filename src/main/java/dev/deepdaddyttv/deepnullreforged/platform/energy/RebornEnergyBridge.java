package dev.deepdaddyttv.deepnullreforged.platform.energy;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import net.minecraft.world.item.ItemStack;
import team.reborn.energy.Energy;
import team.reborn.energy.EnergySide;
import team.reborn.energy.EnergyStorage;
import team.reborn.energy.EnergyTier;

/**
 * Exposes Energy Upgrade storage through Team Reborn Energy, the shared energy API on Fabric 1.16.5.
 * One Team Reborn energy unit counts as one FE, so configured capacities and rates read the same as on Forge.
 */
public final class RebornEnergyBridge implements EnergyStorage {
    private final IEnergyStorage storage;
    private final boolean canExtract;

    private RebornEnergyBridge(IEnergyStorage storage, boolean canExtract) {
        this.storage = storage;
        this.canExtract = canExtract;
    }

    private static boolean registered;

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        // A dock gives energy only with Auto-Export on; it always accepts it.
        Energy.registerHolder(holder -> find(holder) != null, holder -> new RebornEnergyBridge(find(holder),
                !(holder instanceof DeepNullDockBlockEntity) || ((DeepNullDockBlockEntity) holder).isAutoExportEnabled()));
    }

    private static IEnergyStorage find(Object holder) {
        if (holder instanceof DeepNullDockBlockEntity) holder = ((DeepNullDockBlockEntity) holder).getNull();
        if (!(holder instanceof ItemStack)) return null;
        ItemStack stack = (ItemStack) holder;
        if (!(stack.getItem() instanceof DeepNullItem) || !dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.hasEnergy(stack)) return null;
        return ((DeepNullItem) stack.getItem()).createEnergyStorage(stack);
    }

    @Override
    public double getStored(EnergySide side) {
        return storage.getEnergyStored();
    }

    @Override
    public void setStored(double amount) {
        long change = (long) amount - storage.getEnergyStored();
        if (change > 0) storage.receiveEnergy((int) Math.min(Integer.MAX_VALUE, change), false);
        else if (change < 0 && canExtract) storage.extractEnergy((int) Math.min(Integer.MAX_VALUE, -change), false);
    }

    @Override
    public double getMaxStoredPower() {
        return storage.getMaxEnergyStored();
    }

    @Override
    public EnergyTier getTier() {
        return EnergyTier.INFINITE;
    }

    @Override
    public double getMaxInput(EnergySide side) {
        return storage.receiveEnergy(Integer.MAX_VALUE, true);
    }

    @Override
    public double getMaxOutput(EnergySide side) {
        return canExtract ? storage.extractEnergy(Integer.MAX_VALUE, true) : 0;
    }
}
