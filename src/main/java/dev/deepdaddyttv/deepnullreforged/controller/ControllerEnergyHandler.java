package dev.deepdaddyttv.deepnullreforged.controller;

import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.List;
import java.util.function.Supplier;

/** Energy across the linked Nulls that hold an Energy upgrade: fills in member order, drains where allowed. */
final class ControllerEnergyHandler implements EnergyHandler {
    record Part(EnergyHandler handler, boolean mayExtract) {
    }

    private final Supplier<List<Part>> parts;

    ControllerEnergyHandler(Supplier<List<Part>> parts) {
        this.parts = parts;
    }

    @Override
    public long getAmountAsLong() {
        long total = 0;
        for (Part part : parts.get()) {
            total += part.handler().getAmountAsLong();
        }
        return total;
    }

    @Override
    public long getCapacityAsLong() {
        long total = 0;
        for (Part part : parts.get()) {
            total += part.handler().getCapacityAsLong();
        }
        return total;
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        int moved = 0;
        for (Part part : parts.get()) {
            if (moved >= amount) {
                break;
            }
            moved += part.handler().insert(amount - moved, transaction);
        }
        return moved;
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        int moved = 0;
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
