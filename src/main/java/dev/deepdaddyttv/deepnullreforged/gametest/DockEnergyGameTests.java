package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import team.reborn.energy.api.EnergyStorage;

import java.util.List;

/** Docking Station energy push with Auto-Export on. */
public final class DockEnergyGameTests implements ChunkLoadedGameTest {
    public DockEnergyGameTests() {
    }

    /** A plain energy receiver with a fixed capacity, honouring transactions. */
    private static class Receiver extends SnapshotParticipant<Integer> implements EnergyStorage {
        private final int capacity;
        int stored;

        Receiver(int capacity) {
            this.capacity = capacity;
        }

        @Override
        public long getAmount() {
            return stored;
        }

        @Override
        public long getCapacity() {
            return capacity;
        }

        @Override
        public long insert(long amount, TransactionContext tx) {
            int accepted = (int) Math.min(amount, (long) capacity - stored);
            if (accepted > 0) {
                updateSnapshots(tx);
                stored += accepted;
            }
            return accepted;
        }

        @Override
        public long extract(long amount, TransactionContext tx) {
            return 0;
        }

        @Override
        protected Integer createSnapshot() {
            return stored;
        }

        @Override
        protected void readSnapshot(Integer snapshot) {
            stored = snapshot;
        }
    }

    private static DeepNullDockBlockEntity energyDock(GameTestHelper helper, BlockPos pos, int energy) {
        helper.setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.DIAMOND));
        DeepNullInventory inventory = dock.createInventory();
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENERGY.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENERGY));
        dock.createInventory().receiveEnergy(energy, false);
        return dock;
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void docked_energy_push_moves_energy_once_and_respects_the_rate(GameTestHelper helper) {
        var dock = energyDock(helper, new BlockPos(1, 1, 1), 0);
        int rate = dock.createInventory().getEnergyTransferRate();
        dock.createInventory().receiveEnergy(rate, false);
        dock.createInventory().receiveEnergy(rate, false);
        int start = dock.createInventory().getEnergyStored();
        helper.assertTrue(start > 0, "The docked Null starts charged");

        Receiver small = new Receiver(rate / 4);
        Receiver large = new Receiver(Integer.MAX_VALUE);
        int sent = dock.pushEnergyTo(List.of(small, large));
        helper.assertValueEqual(small.stored, rate / 4, "A small receiver takes only what fits");
        helper.assertTrue(large.stored <= rate, "Each receiver gets at most the transfer rate per tick");
        helper.assertValueEqual(sent, small.stored + large.stored, "Reported energy matches what arrived");
        helper.assertValueEqual(dock.createInventory().getEnergyStored(), start - sent, "Energy leaves the Null exactly once");

        Receiver full = new Receiver(0);
        int before = dock.createInventory().getEnergyStored();
        helper.assertValueEqual(dock.pushEnergyTo(List.of(full)), 0, "A full receiver takes nothing");
        helper.assertValueEqual(dock.createInventory().getEnergyStored(), before, "Nothing is lost when no one accepts");
        helper.succeed();
    }

    /** A battery that sends its energy to its neighbours, like a Powah cell, keeps what an Auto-Export dock sends. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void auto_export_dock_takes_no_energy_back_from_a_battery(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        var dock = energyDock(helper, pos, 0);
        int rate = dock.createInventory().getEnergyTransferRate();
        dock.createInventory().receiveEnergy(rate, false);
        dock.setAutoExportEnabled(true);
        EnergyStorage dockEnergy = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), null);
        helper.assertTrue(dockEnergy != null, "The dock exposes energy");
        int start = dock.createInventory().getEnergyStored();

        Receiver battery = new Receiver(Integer.MAX_VALUE) {
            @Override
            public long insert(long amount, TransactionContext tx) {
                long accepted = super.insert(amount, tx);
                // Like a Powah cell's tick: offer everything it holds to the neighbouring dock.
                stored -= (int) dockEnergy.insert(stored, tx);
                return accepted;
            }
        };
        int sent = dock.pushEnergyTo(List.of(battery));
        helper.assertTrue(sent > 0, "The dock sends energy");
        helper.assertValueEqual(battery.stored, sent, "The battery keeps what it was sent");
        helper.assertValueEqual(dock.createInventory().getEnergyStored(), start - sent, "Nothing comes back into the Null");

        dock.setAutoExportEnabled(false);
        try (var tx = Transaction.openOuter()) {
            helper.assertTrue(dockEnergy.insert(10, tx) > 0, "With Auto-Export off the dock takes energy in again");
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void machines_draw_energy_from_a_dock_with_auto_export_off(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        var dock = energyDock(helper, pos, 0);
        int rate = dock.createInventory().getEnergyTransferRate();
        dock.createInventory().receiveEnergy(rate, false);
        helper.assertFalse(dock.isAutoExportEnabled(), "Auto-Export is off");
        EnergyStorage energy = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), null);
        helper.assertTrue(energy != null, "The dock exposes energy");
        helper.assertTrue(energy.supportsExtraction(), "Machines may draw energy");
        int before = dock.createInventory().getEnergyStored();
        try (var tx = Transaction.openOuter()) {
            helper.assertTrue(energy.extract(rate, tx) > 0, "A machine draws energy");
            tx.commit();
        }
        helper.assertTrue(dock.createInventory().getEnergyStored() < before, "The energy left the Null");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void docked_energy_push_skips_other_docks(GameTestHelper helper) {
        var source = energyDock(helper, new BlockPos(1, 1, 1), 0);
        source.createInventory().receiveEnergy(source.createInventory().getEnergyTransferRate(), false);
        var neighbor = energyDock(helper, new BlockPos(2, 1, 1), 0);
        source.setAutoExportEnabled(true);
        int before = source.createInventory().getEnergyStored();
        helper.assertValueEqual(source.pushEnergy(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1))), 0, "Docks never push into other docks");
        helper.assertValueEqual(source.createInventory().getEnergyStored(), before, "The source keeps its energy");
        helper.assertValueEqual(neighbor.createInventory().getEnergyStored(), 0, "The neighbouring dock gets nothing");
        helper.succeed();
    }

    /**
     * Cost check for the per-tick energy push on a full Emerald DeepNull whose every slot holds a named stack.
     * One tick is 50 ms; the push must stay far below that. The measured cost is logged for comparison runs.
     */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void docked_energy_push_stays_cheap_per_tick(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        DeepNullInventory inventory = dock.createInventory();
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.DEEP_ENERGY.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.DEEP_ENERGY));
        fillWithNamedStacks(dock.createInventory());
        Receiver sink = new Receiver(Integer.MAX_VALUE);
        int rate = DeepNullInventory.peekEnergyTransferRate(dock.getStoredDeepNull());
        int iterations = Math.min(2_000, Integer.MAX_VALUE / Math.max(rate, 1));
        long total = 0;
        DeepNullInventory.writeStoredEnergy(dock.getStoredDeepNull(), rate * iterations);
        for (int i = 0; i < iterations; i++) {
            long start = System.nanoTime();
            dock.pushEnergyTo(List.of(sink));
            total += System.nanoTime() - start;
        }
        helper.assertValueEqual(dock.createInventory().getEnergyStored(), 0, "The Null's saved energy matches what left it");
        double micros = total / 1000.0 / iterations;
        dev.deepdaddyttv.deepnullreforged.DeepNullReforged.LOGGER.info("Dock energy push: {} us per tick on a full Emerald DeepNull", String.format(java.util.Locale.ROOT, "%.1f", micros));
        helper.assertValueEqual((long) sink.stored, (long) rate * iterations, "Every push delivered the full rate");
        helper.assertTrue(micros < 1_000, "Energy push must cost well under a millisecond per tick, was " + micros + " us");
        helper.succeed();
    }

    /**
     * Cost check for what an external storage (AE2 storage bus or Refined Storage External Storage) does when it
     * polls a docked DeepNull: read every slot's resource and amount. Logged for comparison runs.
     */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void docked_storage_scan_stays_cheap(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        fillWithNamedStacks(dock.createInventory());
        var storage = (net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>) dock.getTransferStorages().items();
        int iterations = 2_000;
        long checksum = 0;
        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            for (int slot = 0; slot < storage.getSlotCount(); slot++) {
                var view = storage.getSlot(slot);
                if (!view.getResource().isBlank()) {
                    checksum += view.getAmount();
                }
            }
        }
        double micros = (System.nanoTime() - start) / 1000.0 / iterations;
        dev.deepdaddyttv.deepnullreforged.DeepNullReforged.LOGGER.info("Docked storage scan: {} us per full scan of {} slots", String.format(java.util.Locale.ROOT, "%.1f", micros), storage.getSlotCount());
        helper.assertTrue(checksum > 0, "The scan saw the stored items");
        helper.assertTrue(micros < 1_000, "A full external-storage scan must cost well under a millisecond, was " + micros + " us");
        helper.succeed();
    }

    private static void fillWithNamedStacks(DeepNullInventory inventory) {
        var items = net.minecraft.core.registries.BuiltInRegistries.ITEM.stream()
                .filter(item -> item != net.minecraft.world.item.Items.AIR && !(item instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullItem))
                .limit(inventory.getSlots())
                .toList();
        for (int slot = 0; slot < inventory.getSlots() && slot < items.size(); slot++) {
            net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(items.get(slot), 1_000);
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Benchmark stack " + slot));
            inventory.setStackInSlot(slot, stack);
        }
    }
}
