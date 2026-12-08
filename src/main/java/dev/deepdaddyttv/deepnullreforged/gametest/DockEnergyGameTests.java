package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.gametest.framework.GameTest;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Docking Station energy push with Auto-Export on. */
@GameTestHolder(DeepNullReforged.MODID)
@PrefixGameTestTemplate(false)
public final class DockEnergyGameTests {
    private DockEnergyGameTests() {
    }

    /** A plain energy receiver with a fixed capacity. */
    private static final class Receiver implements IEnergyStorage {
        private final int capacity;
        private int stored;

        Receiver(int capacity) {
            this.capacity = capacity;
        }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int accepted = Math.max(0, Math.min(amount, capacity - stored));
            if (!simulate) {
                stored += accepted;
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return stored;
        }

        @Override
        public int getMaxEnergyStored() {
            return capacity;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_energy_push_moves_energy_once_and_respects_the_rate(GameTestHelper helper) {
        var dock = energyDock(helper, new BlockPos(1, 1, 1), 0);
        int rate = dock.createInventory().getEnergyTransferRate();
        dock.createInventory().receiveEnergy(rate, false);
        dock.createInventory().receiveEnergy(rate, false);
        int start = dock.createInventory().getEnergyStored();
        helper.assertTrue(start > 0, "The docked Null starts charged");

        Receiver small = new Receiver(rate / 4);
        Receiver large = new Receiver(Integer.MAX_VALUE);
        int sent = DeepNullDockBlockEntity.pushEnergyInto(dock.createInventory(), List.of(small, large));
        helper.assertValueEqual(small.stored, rate / 4, "A small receiver takes only what fits");
        helper.assertTrue(large.stored <= rate, "Each receiver gets at most the transfer rate per tick");
        helper.assertValueEqual(sent, small.stored + large.stored, "Reported energy matches what arrived");
        helper.assertValueEqual(dock.createInventory().getEnergyStored(), start - sent, "Energy leaves the Null exactly once");

        Receiver full = new Receiver(0);
        int before = dock.createInventory().getEnergyStored();
        helper.assertValueEqual(DeepNullDockBlockEntity.pushEnergyInto(dock.createInventory(), List.of(full)), 0, "A full receiver takes nothing");
        helper.assertValueEqual(dock.createInventory().getEnergyStored(), before, "Nothing is lost when no one accepts");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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
}
