package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Fluid and item transfers into and out of held and docked Nulls through NeoForge's transfer API. */
public final class AutomationTransferGameTests {
    private static final BlockPos DOCK = new BlockPos(1, 1, 1);
    private static final int BUCKET = FluidType.BUCKET_VOLUME;

    private AutomationTransferGameTests() {
    }

    private static DeepNullDockBlockEntity dock(GameTestHelper helper, ItemStack nullStack) {
        helper.setBlock(DOCK, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK));
        dock.setStoredDeepNull(nullStack);
        return dock;
    }

    private static int water(DeepNullInventory inventory) {
        int total = 0;
        for (int tank = 0; tank < inventory.getFluidSlotCount(); tank++) {
            FluidStack stack = inventory.getFluidInSlot(tank);
            if (stack.getFluid() == Fluids.WATER) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    private static int water(GameTestHelper helper, ItemStack dampNull) {
        return water(new DeepNullInventory(DeepNullTier.IRON, dampNull, helper.getLevel().registryAccess(), null));
    }

    public static void held_dampnull_fluid_capability_writes_through_its_item_access(GameTestHelper helper) {
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON);
        new DeepNullInventory(DeepNullTier.IRON, dampNull, helper.getLevel().registryAccess(), null)
                .fillFluid(new FluidStack(Fluids.WATER, BUCKET * 4), false);
        SimpleContainer container = new SimpleContainer(1);
        container.setItem(0, dampNull);
        ItemAccess access = ItemAccess.forHandlerIndex(VanillaContainerWrapper.of(container), 0);
        ResourceHandler<FluidResource> fluids = access.getCapability(Capabilities.Fluid.ITEM);
        helper.assertTrue(fluids != null, "A held DampNull exposes a fluid handler");

        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(fluids.extract(0, FluidResource.of(Fluids.WATER), BUCKET, tx), BUCKET, "Draining takes one bucket");
        }
        helper.assertValueEqual(water(helper, container.getItem(0)), BUCKET * 4, "An aborted drain leaves the DampNull full");

        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(fluids.extract(0, FluidResource.of(Fluids.WATER), BUCKET, tx), BUCKET, "Draining takes one bucket");
            tx.commit();
        }
        helper.assertValueEqual(water(helper, container.getItem(0)), BUCKET * 3, "A committed drain reaches the DampNull in its slot");

        ResourceHandler<FluidResource> again = ItemAccess.forHandlerIndex(VanillaContainerWrapper.of(container), 0).getCapability(Capabilities.Fluid.ITEM);
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(again.insert(0, FluidResource.of(Fluids.WATER), BUCKET * 2, tx), BUCKET * 2, "Filling adds two buckets");
            tx.commit();
        }
        helper.assertValueEqual(water(helper, container.getItem(0)), BUCKET * 5, "A committed fill reaches the DampNull in its slot");
        helper.succeed();
    }

    public static void docked_linked_dampnull_rolls_back_aborted_fluid_transfers(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        helper.assertTrue(DeepNullInventory.linkDockedNull(dock, card) != null, "Linking starts a channel");
        helper.assertTrue(dock.createInventory().isOnEnderChannel(), "The docked DampNull is on the channel");
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 2, "The channel holds the water");

        ResourceHandler<FluidResource> fluids = helper.getLevel().getCapability(Capabilities.Fluid.BLOCK, helper.absolutePos(DOCK), null);
        dock.setAutoExportEnabled(true);
        try (var tx = Transaction.openRoot()) {
            helper.assertTrue(fluids.insert(FluidResource.of(Fluids.WATER), BUCKET, tx) > 0, "A test fill is accepted");
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 2, "An aborted fill adds nothing to the channel");
        try (var tx = Transaction.openRoot()) {
            helper.assertTrue(fluids.extract(FluidResource.of(Fluids.WATER), BUCKET, tx) > 0, "A test drain is accepted");
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 2, "An aborted drain takes nothing from the channel");
        try (var tx = Transaction.openRoot()) {
            fluids.insert(FluidResource.of(Fluids.WATER), BUCKET, tx);
            tx.commit();
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 3, "A committed fill reaches the channel");
        helper.succeed();
    }

    public static void dock_item_inserts_fill_the_matching_slot_before_an_empty_one(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(3, new ItemStack(Items.COBBLESTONE, 5));
        ResourceHandler<ItemResource> items = helper.getLevel().getCapability(Capabilities.Item.BLOCK, helper.absolutePos(DOCK), null);

        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(items.insert(0, ItemResource.of(Items.COBBLESTONE), 4, tx), 0, "An empty slot refuses cobblestone while slot 3 has room");
            helper.assertValueEqual(items.insert(ItemResource.of(Items.COBBLESTONE), 10, tx), 10, "Unaimed insert accepts the cobblestone");
            helper.assertValueEqual(items.insert(0, ItemResource.of(Items.DIRT), 2, tx), 2, "An empty slot still takes a new item");
            tx.commit();
        }
        DeepNullInventory after = dock.createInventory();
        helper.assertValueEqual(after.getStackInSlot(3).getCount(), 15, "Cobblestone joins its existing slot");
        helper.assertTrue(after.getStackInSlot(0).is(Items.DIRT), "Slot 0 holds the dirt, not a second cobblestone stack");
        helper.assertTrue(after.getStackInSlot(1).isEmpty(), "No other slot was used");
        helper.succeed();
    }

    public static void storage_grids_see_the_dock_stored_amount_minus_keep_and_can_pull_with_auto_export_off(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory docked = dock.createInventory();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        docked.setStackInSlot(1, new ItemStack(Items.DIRT, 64));
        docked.setExtractionMode(1, ItemExtractionMode.KEEP_16);
        docked.setStackInSlot(2, new ItemStack(Items.SAND, 64));
        docked.setExtractionMode(2, ItemExtractionMode.KEEP_ALL);
        docked.setStackInSlot(3, new ItemStack(Items.GRAVEL, 1));
        helper.assertFalse(dock.isAutoExportEnabled(), "Auto-Export is off");

        ResourceHandler<ItemResource> items = helper.getLevel().getCapability(Capabilities.Item.BLOCK, helper.absolutePos(DOCK), null);
        helper.assertValueEqual(items.getAmountAsLong(0), 63L, "64 cobblestone on Keep 1 shows as 63");
        helper.assertValueEqual(items.getAmountAsLong(1), 48L, "64 dirt on Keep 16 shows as 48");
        helper.assertTrue(items.getResource(2).isEmpty(), "Keep All shows nothing to take");
        helper.assertTrue(items.getResource(3).isEmpty(), "A single kept gravel shows nothing to take");

        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(items.extract(ItemResource.of(Items.COBBLESTONE), 100, tx), 63, "A storage bus pulls everything it was shown");
            helper.assertValueEqual(items.extract(ItemResource.of(Items.SAND), 10, tx), 0, "Keep All gives nothing");
            tx.commit();
        }
        DeepNullInventory after = dock.createInventory();
        helper.assertValueEqual(after.getStackInSlot(0).getCount(), 1, "Keep 1 leaves one cobblestone");
        helper.assertValueEqual(after.getStackInSlot(2).getCount(), 64, "The sand stays");

        // Inserting through the reduced view still adds to the real stack.
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(items.insert(ItemResource.of(Items.COBBLESTONE), 5, tx), 5, "Cobblestone goes back in");
            tx.commit();
        }
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 6, "The kept cobblestone is still there");
        helper.assertValueEqual(items.getAmountAsLong(0), 5L, "Six stored on Keep 1 shows as five");
        helper.succeed();
    }

    public static void networked_storage_compatibility_off_shows_the_full_stored_amount(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory docked = dock.createInventory();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        docked.setStackInSlot(1, new ItemStack(Items.GRAVEL, 1));
        ResourceHandler<ItemResource> items = helper.getLevel().getCapability(Capabilities.Item.BLOCK, helper.absolutePos(DOCK), null);
        helper.assertTrue(DeepNullConfig.networkedStorageCompatibility(), "The option is on by default");
        DeepNullConfig.setNetworkedStorageCompatibilityForTests(false);
        try {
            helper.assertValueEqual(items.getAmountAsLong(0), 64L, "With the option off, 64 cobblestone on Keep 1 shows as 64");
            helper.assertValueEqual(items.getAmountAsLong(1), 1L, "With the option off, the kept gravel is listed");
            try (var tx = Transaction.openRoot()) {
                helper.assertValueEqual(items.extract(ItemResource.of(Items.COBBLESTONE), 100, tx), 63, "Keep 1 still holds one back");
                helper.assertValueEqual(items.extract(ItemResource.of(Items.GRAVEL), 1, tx), 0, "The kept gravel stays");
                tx.commit();
            }
        } finally {
            DeepNullConfig.setNetworkedStorageCompatibilityForTests(true);
        }
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 1, "One cobblestone is left");
        helper.assertTrue(items.getResource(0).isEmpty(), "With the option back on, the kept cobblestone is hidden");
        helper.succeed();
    }

    public static void pipes_drain_a_docked_dampnull_with_auto_export_off(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        helper.assertFalse(dock.isAutoExportEnabled(), "Auto-Export is off");
        ResourceHandler<FluidResource> fluids = helper.getLevel().getCapability(Capabilities.Fluid.BLOCK, helper.absolutePos(DOCK), null);
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(fluids.extract(FluidResource.of(Fluids.WATER), BUCKET, tx), BUCKET, "A pipe drains a bucket");
            tx.commit();
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET, "One bucket is left");
        helper.succeed();
    }

    public static void hopper_into_a_dock_fills_the_matching_slot(GameTestHelper helper) {
        BlockPos hopperPos = new BlockPos(1, 2, 1);
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(5, new ItemStack(Items.COBBLESTONE, 1));
        helper.setBlock(hopperPos, Blocks.HOPPER);
        var hopper = (HopperBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(hopperPos));
        hopper.setItem(0, new ItemStack(Items.COBBLESTONE, 3));

        helper.runAfterDelay(60, () -> {
            DeepNullInventory after = dock.createInventory();
            helper.assertValueEqual(after.getStackInSlot(5).getCount(), 4, "The hopper fills the slot that holds cobblestone");
            helper.assertTrue(after.getStackInSlot(0).isEmpty(), "Slot 0 stays empty");
            helper.succeed();
        });
    }

    public static void dock_fluid_inserts_fill_the_matching_tank_before_an_empty_one(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(2, new FluidStack(Fluids.WATER, BUCKET), false);
        ResourceHandler<FluidResource> fluids = helper.getLevel().getCapability(Capabilities.Fluid.BLOCK, helper.absolutePos(DOCK), null);

        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(fluids.insert(0, FluidResource.of(Fluids.WATER), BUCKET, tx), 0, "An empty tank refuses water while tank 2 has room");
            helper.assertValueEqual(fluids.insert(FluidResource.of(Fluids.WATER), BUCKET, tx), BUCKET, "Unaimed fill accepts the water");
            helper.assertValueEqual(fluids.insert(0, FluidResource.of(Fluids.LAVA), BUCKET, tx), BUCKET, "An empty tank still takes a new fluid");
            tx.commit();
        }
        DeepNullInventory after = dock.createInventory();
        helper.assertValueEqual(after.getFluidInSlot(2).getAmount(), BUCKET * 2, "Water joins its existing tank");
        helper.assertTrue(after.getFluidInSlot(0).getFluid() == Fluids.LAVA, "Tank 0 holds the lava");
        helper.assertValueEqual(water(after), BUCKET * 2, "No second water tank was started");
        helper.succeed();
    }

    private static int count(net.minecraft.world.Container container, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            if (container.getItem(slot).is(item)) {
                total += container.getItem(slot).getCount();
            }
        }
        return total;
    }

    public static void auto_export_pushes_stored_items_into_neighbours_within_keep_rules(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory docked = dock.createInventory();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 100));
        docked.setStackInSlot(1, new ItemStack(Items.DIRT, 40));
        docked.setExtractionMode(1, ItemExtractionMode.KEEP_16);
        docked.setStackInSlot(2, new ItemStack(Items.SAND, 30));
        docked.setExtractionMode(2, ItemExtractionMode.KEEP_ALL);
        BlockPos chestPos = DOCK.east();
        helper.setBlock(chestPos, net.minecraft.world.level.block.Blocks.CHEST);
        var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(chestPos));
        BlockPos otherDock = DOCK.west();
        helper.setBlock(otherDock, ModBlocks.DEEP_NULL_DOCK.get());
        var neighbour = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(otherDock));
        neighbour.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));

        // Auto-Export off: neighbours can pull, but the dock pushes nothing itself.
        helper.runAfterDelay(DeepNullDockBlockEntity.ITEM_PUSH_INTERVAL * 2 + 1, () -> {
            helper.assertTrue(chest.isEmpty(), "With Auto-Export off the dock pushes no items");
            dock.setAutoExportEnabled(true);
        });
        helper.runAfterDelay(DeepNullDockBlockEntity.ITEM_PUSH_INTERVAL * 6, () -> {
            helper.assertValueEqual(count(chest, Items.COBBLESTONE), 99, "Cobblestone is pushed down to Keep 1");
            helper.assertValueEqual(count(chest, Items.DIRT), 24, "Dirt is pushed down to Keep 16");
            helper.assertValueEqual(count(chest, Items.SAND), 0, "Keep All pushes nothing");
            DeepNullInventory after = dock.createInventory();
            helper.assertValueEqual(after.getStackInSlot(0).getCount(), 1, "One cobblestone stays in the Null");
            helper.assertValueEqual(after.getStackInSlot(1).getCount(), 16, "Sixteen dirt stay in the Null");
            helper.assertValueEqual(after.getStackInSlot(2).getCount(), 30, "All the sand stays in the Null");
            DeepNullInventory other = neighbour.createInventory();
            for (int slot = 0; slot < other.getSlots(); slot++) {
                helper.assertTrue(other.getStackInSlot(slot).isEmpty(), "Nothing is pushed into a neighbouring dock");
            }
            helper.succeed();
        });
    }

    public static void dock_side_modes_gate_what_each_side_lets_through(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 20));
        dock.setSideMode(net.minecraft.core.Direction.NORTH, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.DISABLED);
        dock.setSideMode(net.minecraft.core.Direction.EAST, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH);
        dock.setSideMode(net.minecraft.core.Direction.WEST, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH_PULL);
        BlockPos pos = helper.absolutePos(DOCK);
        var level = helper.getLevel();
        helper.assertTrue(level.getCapability(Capabilities.Item.BLOCK, pos, net.minecraft.core.Direction.NORTH) == null, "A Disabled side exposes nothing");
        ResourceHandler<ItemResource> push = level.getCapability(Capabilities.Item.BLOCK, pos, net.minecraft.core.Direction.EAST);
        ResourceHandler<ItemResource> pull = level.getCapability(Capabilities.Item.BLOCK, pos, net.minecraft.core.Direction.SOUTH);
        ResourceHandler<ItemResource> both = level.getCapability(Capabilities.Item.BLOCK, pos, net.minecraft.core.Direction.WEST);
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(push.extract(ItemResource.of(Items.COBBLESTONE), 64, tx), 0, "Nothing can be taken through a Push side");
            helper.assertValueEqual(push.insert(ItemResource.of(Items.COBBLESTONE), 5, tx), 5, "A Push side still accepts items put in");
            helper.assertValueEqual(pull.extract(ItemResource.of(Items.COBBLESTONE), 4, tx), 4, "A Pull side lets items be taken");
            helper.assertValueEqual(both.extract(ItemResource.of(Items.COBBLESTONE), 4, tx), 4, "A Push/Pull side lets items be taken");
        }
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 20, "The test transaction changed nothing");
        dock.setSideMode(net.minecraft.core.Direction.NORTH, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PULL);
        helper.assertTrue(level.getCapability(Capabilities.Item.BLOCK, pos, net.minecraft.core.Direction.NORTH) != null, "Turning a side back on exposes it again");
        helper.assertTrue(dock.isAutoExportEnabled(), "A dock with a pushing side counts as exporting");
        helper.succeed();
    }

    public static void dock_takes_energy_in_only_through_pull_sides(GameTestHelper helper) {
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.DIAMOND);
        var dock = dock(helper, nullStack);
        dock.createInventory().getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENERGY.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENERGY));
        dock.markStoredDeepNullChanged();
        dock.setSideMode(net.minecraft.core.Direction.EAST, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH);
        dock.setSideMode(net.minecraft.core.Direction.WEST, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.DISABLED);
        BlockPos pos = helper.absolutePos(DOCK);
        var level = helper.getLevel();
        var push = level.getCapability(Capabilities.Energy.BLOCK, pos, net.minecraft.core.Direction.EAST);
        var pull = level.getCapability(Capabilities.Energy.BLOCK, pos, net.minecraft.core.Direction.SOUTH);
        helper.assertTrue(push != null && pull != null, "Energy is exposed on Push and Pull sides");
        helper.assertTrue(level.getCapability(Capabilities.Energy.BLOCK, pos, net.minecraft.core.Direction.WEST) == null, "No energy through a Disabled side");
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(push.insert(1000, tx), 0, "A Push side takes no energy in, so a battery can't bounce it back");
            helper.assertTrue(pull.insert(1000, tx) > 0, "A Pull side takes energy in");
        }
        helper.succeed();
    }

    public static void dock_pushes_items_only_out_of_push_sides(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        helper.setBlock(DOCK.east(), Blocks.CHEST);
        helper.setBlock(DOCK.west(), Blocks.CHEST);
        var east = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.east()));
        var west = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.west()));
        dock.setSideMode(net.minecraft.core.Direction.EAST, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH);
        helper.runAfterDelay(DeepNullDockBlockEntity.ITEM_PUSH_INTERVAL * 3, () -> {
            helper.assertValueEqual(count(east, Items.COBBLESTONE), 39, "The Push side gets everything above Keep 1");
            helper.assertTrue(west.isEmpty(), "A Pull side gets nothing pushed into it");
            helper.succeed();
        });
    }

    public static void docks_saved_with_auto_export_load_with_every_side_push_pull(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        var registries = helper.getLevel().registryAccess();
        net.minecraft.nbt.CompoundTag old = new net.minecraft.nbt.CompoundTag();
        old.putBoolean("AutoExport", true);
        dock.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, registries, old));
        for (var side : net.minecraft.core.Direction.values()) {
            helper.assertValueEqual(dock.getSideMode(side), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH_PULL, "Auto-Export on becomes Push/Pull on " + side);
        }
        old.putBoolean("AutoExport", false);
        dock.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, registries, old));
        for (var side : net.minecraft.core.Direction.values()) {
            helper.assertValueEqual(dock.getSideMode(side), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PULL, "Auto-Export off becomes Pull on " + side);
        }
        dock.setSideMode(net.minecraft.core.Direction.UP, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.DISABLED);
        net.minecraft.nbt.CompoundTag saved = dock.saveCustomOnly(registries);
        dock.setAllSideModes(dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH);
        dock.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, registries, saved));
        helper.assertValueEqual(dock.getSideMode(net.minecraft.core.Direction.UP), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.DISABLED, "Side modes survive a save");
        helper.assertValueEqual(dock.getSideMode(net.minecraft.core.Direction.DOWN), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PULL, "Other sides survive a save");
        helper.succeed();
    }
}
