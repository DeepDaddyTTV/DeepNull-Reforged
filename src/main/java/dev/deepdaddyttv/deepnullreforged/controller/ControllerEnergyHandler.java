package dev.deepdaddyttv.deepnullreforged.controller;

import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.List;
import java.util.function.Supplier;

/** Energy across the linked Nulls that hold an Energy upgrade: fills in member order, drains where allowed. */
final class ControllerEnergyHandler implements IEnergyStorage {
    record Part(IEnergyStorage handler, boolean mayExtract) {
    }

    private final Supplier<List<Part>> parts;

    ControllerEnergyHandler(Supplier<List<Part>> parts) {
        this.parts = parts;
    }

    @Override
    public int getEnergyStored() {
        long total = 0;
        for (Part part : parts.get()) {
            total += part.handler().getEnergyStored();
        }
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    @Override
    public int getMaxEnergyStored() {
        long total = 0;
        for (Part part : parts.get()) {
            total += part.handler().getMaxEnergyStored();
        }
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    @Override
    public int receiveEnergy(int amount, boolean simulate) {
        int moved = 0;
        for (Part part : parts.get()) {
            if (moved >= amount) {
                break;
            }
            moved += part.handler().receiveEnergy(amount - moved, simulate);
        }
        return moved;
    }

    @Override
    public int extractEnergy(int amount, boolean simulate) {
        int moved = 0;
        for (Part part : parts.get()) {
            if (moved >= amount) {
                break;
            }
            if (part.mayExtract()) {
                moved += part.handler().extractEnergy(amount - moved, simulate);
            }
        }
        return moved;
    }

    @Override
    public boolean canExtract() {
        for (Part part : parts.get()) {
            if (part.mayExtract() && part.handler().canExtract()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canReceive() {
        for (Part part : parts.get()) {
            if (part.handler().canReceive()) {
                return true;
            }
        }
        return false;
    }
}
