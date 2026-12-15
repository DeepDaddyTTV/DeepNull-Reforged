package dev.deepdaddyttv.deepnullreforged.controller;

import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import team.reborn.energy.api.EnergyStorage;

import java.util.List;
import java.util.function.Supplier;

/** Energy across the linked Nulls that hold an Energy upgrade: fills in member order, drains where allowed. */
final class ControllerEnergyHandler implements EnergyStorage {
    record Part(EnergyStorage handler, boolean mayExtract) {
    }

    private final Supplier<List<Part>> parts;

    ControllerEnergyHandler(Supplier<List<Part>> parts) {
        this.parts = parts;
    }

    @Override
    public long getAmount() {
        long total = 0;
        for (Part part : parts.get()) {
            total += part.handler().getAmount();
        }
        return total;
    }

    @Override
    public long getCapacity() {
        long total = 0;
        for (Part part : parts.get()) {
            total += part.handler().getCapacity();
        }
        return total;
    }

    @Override
    public long insert(long amount, TransactionContext transaction) {
        long moved = 0;
        for (Part part : parts.get()) {
            if (moved >= amount) {
                break;
            }
            moved += part.handler().insert(amount - moved, transaction);
        }
        return moved;
    }

    @Override
    public long extract(long amount, TransactionContext transaction) {
        long moved = 0;
        for (Part part : parts.get()) {
            if (moved >= amount) {
                break;
            }
            if (part.mayExtract()) {
                moved += part.handler().extract(amount - moved, transaction);
            }
        }
        return moved;
    }
}
