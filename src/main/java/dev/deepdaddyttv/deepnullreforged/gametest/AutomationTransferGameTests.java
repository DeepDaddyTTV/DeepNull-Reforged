package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidType;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;

/** Fluid and item transfers into and out of held and docked Nulls through the Fabric Transfer API. */
public final class AutomationTransferGameTests implements ChunkLoadedGameTests {
    private static final BlockPos DOCK = new BlockPos(1, 1, 1);
    private static final int BUCKET = FluidType.BUCKET_VOLUME;
    private static final long BUCKET_DROPLETS = FluidConstants.BUCKET;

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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void two_storages_on_one_held_null_never_overwrite_each_other(GameTestHelper helper) {
        // Two mods can hold storages for the same held Null at once. Each change must build on the Null as it is now,
        // not on the copy a storage saw when it was looked up.
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.DIAMOND);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENERGY.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENERGY));
        SimpleContainer container = new SimpleContainer(1);
        container.setItem(0, inventory.backingStack());
        ContainerItemContext context = ContainerItemContext.ofSingleSlot(ContainerStorage.of(container, null).getSlot(0));
        Storage<ItemVariant> first = context.find(ItemStorage.ITEM);
        Storage<ItemVariant> second = context.find(ItemStorage.ITEM);
        team.reborn.energy.api.EnergyStorage energy = context.find(team.reborn.energy.api.EnergyStorage.ITEM);
        helper.assertTrue(first != null && second != null && energy != null, "A held Null exposes item and energy storage");

        insertItems(first, 10);
        insertItems(second, 10);
        helper.assertValueEqual(storedCobble(helper, container.getItem(0)), 20, "Both item storages' inserts are kept");

        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(energy.insert(500, tx), 500L, "The Null takes energy");
            tx.commit();
        }
        insertItems(first, 5);
        helper.assertValueEqual(storedCobble(helper, container.getItem(0)), 25, "Items inserted after charging are kept");
        helper.assertValueEqual(energy.getAmount(), 500L, "Inserting items keeps the charge");
        try (Transaction tx = Transaction.openOuter()) {
            energy.insert(500, tx);
            tx.commit();
        }
        helper.assertValueEqual(storedCobble(helper, container.getItem(0)), 25, "Charging again keeps the stored items");
        helper.assertValueEqual(energy.getAmount(), 1_000L, "Both charges are kept");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void two_fluid_storages_on_one_held_dampnull_never_overwrite_each_other(GameTestHelper helper) {
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON);
        SimpleContainer container = new SimpleContainer(1);
        container.setItem(0, dampNull);
        ContainerItemContext context = ContainerItemContext.ofSingleSlot(ContainerStorage.of(container, null).getSlot(0));
        Storage<FluidVariant> first = context.find(FluidStorage.ITEM);
        Storage<FluidVariant> second = context.find(FluidStorage.ITEM);
        for (Storage<FluidVariant> storage : java.util.List.of(first, second, first)) {
            try (Transaction tx = Transaction.openOuter()) {
                helper.assertValueEqual(storage.insert(FluidVariant.of(Fluids.WATER), BUCKET_DROPLETS, tx), BUCKET_DROPLETS, "The DampNull takes a bucket");
                tx.commit();
            }
        }
        helper.assertValueEqual(water(helper, container.getItem(0)), BUCKET * 3, "Every fluid storage's fill is kept");
        helper.succeed();
    }

    private static void insertItems(Storage<ItemVariant> storage, int count) {
        try (Transaction tx = Transaction.openOuter()) {
            storage.insert(ItemVariant.of(Items.COBBLESTONE), count, tx);
            tx.commit();
        }
    }

    private static int storedCobble(GameTestHelper helper, ItemStack stack) {
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.DIAMOND, stack, helper.getLevel().registryAccess(), null);
        int total = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (inventory.getStackInSlot(slot).is(Items.COBBLESTONE)) {
                total += inventory.getStackInSlot(slot).getCount();
            }
        }
        return total;
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void held_dampnull_fluid_storage_writes_through_its_item_context(GameTestHelper helper) {
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON);
        new DeepNullInventory(DeepNullTier.IRON, dampNull, helper.getLevel().registryAccess(), null)
                .fillFluid(new FluidStack(Fluids.WATER, BUCKET * 4), false);
        SimpleContainer container = new SimpleContainer(1);
        container.setItem(0, dampNull);
        ContainerItemContext context = ContainerItemContext.ofSingleSlot(ContainerStorage.of(container, null).getSlot(0));
        Storage<FluidVariant> fluids = context.find(FluidStorage.ITEM);
        helper.assertTrue(fluids != null, "A held DampNull exposes fluid storage");

        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(fluids.extract(FluidVariant.of(Fluids.WATER), BUCKET_DROPLETS, tx), BUCKET_DROPLETS, "Draining takes one bucket");
        }
        helper.assertValueEqual(water(helper, container.getItem(0)), BUCKET * 4, "An aborted drain leaves the DampNull full");

        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(fluids.extract(FluidVariant.of(Fluids.WATER), BUCKET_DROPLETS, tx), BUCKET_DROPLETS, "Draining takes one bucket");
            tx.commit();
        }
        helper.assertValueEqual(water(helper, container.getItem(0)), BUCKET * 3, "A committed drain reaches the DampNull in its slot");

        Storage<FluidVariant> again = ContainerItemContext.ofSingleSlot(ContainerStorage.of(container, null).getSlot(0)).find(FluidStorage.ITEM);
        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(again.insert(FluidVariant.of(Fluids.WATER), BUCKET_DROPLETS * 2, tx), BUCKET_DROPLETS * 2, "Filling adds two buckets");
            tx.commit();
        }
        helper.assertValueEqual(water(helper, container.getItem(0)), BUCKET * 5, "A committed fill reaches the DampNull in its slot");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void docked_linked_dampnull_rolls_back_aborted_fluid_transfers(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        helper.assertTrue(DeepNullInventory.linkDockedNull(dock, card, null) != null, "Linking starts a channel");
        helper.assertTrue(dock.createInventory().isOnEnderChannel(), "The docked DampNull is on the channel");
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 2, "The channel holds the water");

        Storage<FluidVariant> fluids = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), Direction.UP);
        dock.setAutoExportEnabled(true);
        try (Transaction tx = Transaction.openOuter()) {
            helper.assertTrue(fluids.insert(FluidVariant.of(Fluids.WATER), BUCKET_DROPLETS, tx) > 0, "A test fill is accepted");
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 2, "An aborted fill adds nothing to the channel");
        try (Transaction tx = Transaction.openOuter()) {
            helper.assertTrue(fluids.extract(FluidVariant.of(Fluids.WATER), BUCKET_DROPLETS, tx) > 0, "A test drain is accepted");
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 2, "An aborted drain takes nothing from the channel");
        try (Transaction tx = Transaction.openOuter()) {
            fluids.insert(FluidVariant.of(Fluids.WATER), BUCKET_DROPLETS, tx);
            tx.commit();
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 3, "A committed fill reaches the channel");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void dock_item_inserts_fill_the_matching_slot_before_an_empty_one(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(3, new ItemStack(Items.COBBLESTONE, 5));
        var items = (SlottedStorage<ItemVariant>) ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), Direction.UP);

        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(items.getSlot(0).insert(ItemVariant.of(Items.COBBLESTONE), 4, tx), 0L, "An empty slot refuses cobblestone while slot 3 has room");
            helper.assertValueEqual(items.insert(ItemVariant.of(Items.COBBLESTONE), 10, tx), 10L, "Unaimed insert accepts the cobblestone");
            helper.assertValueEqual(items.getSlot(0).insert(ItemVariant.of(Items.DIRT), 2, tx), 2L, "An empty slot still takes a new item");
            tx.commit();
        }
        DeepNullInventory after = dock.createInventory();
        helper.assertValueEqual(after.getStackInSlot(3).getCount(), 15, "Cobblestone joins its existing slot");
        helper.assertTrue(after.getStackInSlot(0).is(Items.DIRT), "Slot 0 holds the dirt, not a second cobblestone stack");
        helper.assertTrue(after.getStackInSlot(1).isEmpty(), "No other slot was used");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void storage_grids_see_the_dock_stored_amount_minus_keep_and_can_pull_with_auto_export_off(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory docked = dock.createInventory();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        docked.setStackInSlot(1, new ItemStack(Items.DIRT, 64));
        docked.setExtractionMode(1, ItemExtractionMode.KEEP_16);
        docked.setStackInSlot(2, new ItemStack(Items.SAND, 64));
        docked.setExtractionMode(2, ItemExtractionMode.KEEP_ALL);
        docked.setStackInSlot(3, new ItemStack(Items.GRAVEL, 1));
        helper.assertFalse(dock.isAutoExportEnabled(), "Auto-Export is off");

        @SuppressWarnings("unchecked")
        var items = (SlottedStorage<ItemVariant>) ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), Direction.UP);
        helper.assertValueEqual(items.getSlot(0).getAmount(), 63L, "64 cobblestone on Keep 1 shows as 63");
        helper.assertValueEqual(items.getSlot(1).getAmount(), 48L, "64 dirt on Keep 16 shows as 48");
        helper.assertTrue(items.getSlot(2).isResourceBlank(), "Keep All shows nothing to take");
        helper.assertTrue(items.getSlot(3).isResourceBlank(), "A single kept gravel shows nothing to take");
        helper.assertTrue(items.getSlot(3).getCapacity() > 0, "A slot with only kept items still reports its capacity");

        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(items.extract(ItemVariant.of(Items.COBBLESTONE), 100, tx), 63L, "A storage bus pulls everything it was shown");
            helper.assertValueEqual(items.extract(ItemVariant.of(Items.SAND), 10, tx), 0L, "Keep All gives nothing");
            tx.commit();
        }
        DeepNullInventory after = dock.createInventory();
        helper.assertValueEqual(after.getStackInSlot(0).getCount(), 1, "Keep 1 leaves one cobblestone");
        helper.assertValueEqual(after.getStackInSlot(2).getCount(), 64, "The sand stays");

        // Inserting through the reduced view still adds to the real stack.
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(items.insert(ItemVariant.of(Items.COBBLESTONE), 5, tx), 5L, "Cobblestone goes back in");
            tx.commit();
        }
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 6, "The kept cobblestone is still there");
        helper.assertValueEqual(items.getSlot(0).getAmount(), 5L, "Six stored on Keep 1 shows as five");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void networked_storage_compatibility_off_shows_the_full_stored_amount(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory docked = dock.createInventory();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        docked.setStackInSlot(1, new ItemStack(Items.GRAVEL, 1));
        @SuppressWarnings("unchecked")
        var items = (SlottedStorage<ItemVariant>) ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), Direction.UP);
        helper.assertTrue(DeepNullConfig.networkedStorageCompatibility(), "The option is on by default");
        DeepNullConfig.setNetworkedStorageCompatibilityForTests(false);
        try {
            helper.assertValueEqual(items.getSlot(0).getAmount(), 64L, "With the option off, 64 cobblestone on Keep 1 shows as 64");
            helper.assertValueEqual(items.getSlot(1).getAmount(), 1L, "With the option off, the kept gravel is listed");
            try (var tx = Transaction.openOuter()) {
                helper.assertValueEqual(items.extract(ItemVariant.of(Items.COBBLESTONE), 100, tx), 63L, "Keep 1 still holds one back");
                helper.assertValueEqual(items.extract(ItemVariant.of(Items.GRAVEL), 1, tx), 0L, "The kept gravel stays");
                tx.commit();
            }
        } finally {
            DeepNullConfig.setNetworkedStorageCompatibilityForTests(true);
        }
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 1, "One cobblestone is left");
        helper.assertTrue(items.getSlot(0).isResourceBlank(), "With the option back on, the kept cobblestone is hidden");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void pipes_drain_a_docked_dampnull_with_auto_export_off(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        helper.assertFalse(dock.isAutoExportEnabled(), "Auto-Export is off");
        Storage<FluidVariant> fluids = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), Direction.UP);
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(fluids.extract(FluidVariant.of(Fluids.WATER), BUCKET_DROPLETS, tx), BUCKET_DROPLETS, "A pipe drains a bucket");
            tx.commit();
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET, "One bucket is left");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void hopper_into_a_dock_fills_the_matching_slot(GameTestHelper helper) {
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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void dock_fluid_inserts_fill_the_matching_tank_before_an_empty_one(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(2, new FluidStack(Fluids.WATER, BUCKET), false);
        var fluids = (SlottedStorage<FluidVariant>) FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), Direction.UP);

        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(fluids.getSlot(0).insert(FluidVariant.of(Fluids.WATER), BUCKET_DROPLETS, tx), 0L, "An empty tank refuses water while tank 2 has room");
            helper.assertValueEqual(fluids.insert(FluidVariant.of(Fluids.WATER), BUCKET_DROPLETS, tx), BUCKET_DROPLETS, "Unaimed fill accepts the water");
            helper.assertValueEqual(fluids.getSlot(0).insert(FluidVariant.of(Fluids.LAVA), BUCKET_DROPLETS, tx), BUCKET_DROPLETS, "An empty tank still takes a new fluid");
            tx.commit();
        }
        DeepNullInventory after = dock.createInventory();
        helper.assertValueEqual(after.getFluidInSlot(2).getAmount(), BUCKET * 2, "Water joins its existing tank");
        helper.assertTrue(after.getFluidInSlot(0).getFluid() == Fluids.LAVA, "Tank 0 holds the lava");
        helper.assertValueEqual(water(after), BUCKET * 2, "No second water tank was started");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void auto_export_pushes_stored_items_into_neighbours_within_keep_rules(GameTestHelper helper) {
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
    private static int count(net.minecraft.world.Container container, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            if (container.getItem(slot).is(item)) {
                total += container.getItem(slot).getCount();
            }
        }
        return total;
    }
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void dock_faces_are_named_from_the_dock(GameTestHelper helper) {
        // Floor dock, placed facing north.
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.block.DockFace.FRONT.toDirection(net.minecraft.core.Direction.UP, net.minecraft.core.Direction.NORTH), net.minecraft.core.Direction.UP, "Floor Front is up");
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.block.DockFace.BACK.toDirection(net.minecraft.core.Direction.UP, net.minecraft.core.Direction.NORTH), net.minecraft.core.Direction.DOWN, "Floor Back is down");
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.block.DockFace.TOP.toDirection(net.minecraft.core.Direction.UP, net.minecraft.core.Direction.NORTH), net.minecraft.core.Direction.NORTH, "Floor Top is the placer's facing");
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.block.DockFace.LEFT.toDirection(net.minecraft.core.Direction.UP, net.minecraft.core.Direction.NORTH), net.minecraft.core.Direction.WEST, "Floor Left");
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.block.DockFace.RIGHT.toDirection(net.minecraft.core.Direction.UP, net.minecraft.core.Direction.NORTH), net.minecraft.core.Direction.EAST, "Floor Right");
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.block.DockFace.BOTTOM.toDirection(net.minecraft.core.Direction.UP, net.minecraft.core.Direction.NORTH), net.minecraft.core.Direction.SOUTH, "Floor Bottom");
        // Wall dock whose front faces south (player looking north at it).
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.block.DockFace.TOP.toDirection(net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.NORTH), net.minecraft.core.Direction.UP, "Wall Top is up");
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.block.DockFace.LEFT.toDirection(net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.NORTH), net.minecraft.core.Direction.WEST, "Wall Left");
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.block.DockFace.RIGHT.toDirection(net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.NORTH), net.minecraft.core.Direction.EAST, "Wall Right");
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.block.DockFace.BACK.toDirection(net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.NORTH), net.minecraft.core.Direction.NORTH, "Wall Back is the wall");
        // Ceiling dock, viewed from below, is mirrored.
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.block.DockFace.LEFT.toDirection(net.minecraft.core.Direction.DOWN, net.minecraft.core.Direction.NORTH), net.minecraft.core.Direction.EAST, "Ceiling Left");
        for (net.minecraft.core.Direction facing : net.minecraft.core.Direction.values()) {
            java.util.Set<net.minecraft.core.Direction> seen = java.util.EnumSet.noneOf(net.minecraft.core.Direction.class);
            for (var face : dev.deepdaddyttv.deepnullreforged.block.DockFace.values()) {
                seen.add(face.toDirection(facing, net.minecraft.core.Direction.NORTH));
            }
            helper.assertValueEqual(seen.size(), 6, "Six faces map to six directions for facing " + facing);
        }
        helper.succeed();
    }
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void dock_faces_let_neighbours_in_and_out_unless_blocked(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 20));
        dock.setSideMode(net.minecraft.core.Direction.NORTH, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.BLOCKED);
        dock.setSideMode(net.minecraft.core.Direction.EAST, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH);
        dock.setSideMode(net.minecraft.core.Direction.WEST, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PULL);
        BlockPos pos = helper.absolutePos(DOCK);
        var level = helper.getLevel();
        helper.assertTrue(ItemStorage.SIDED.find(level, pos, net.minecraft.core.Direction.NORTH) == null, "A Blocked face exposes nothing");
        for (net.minecraft.core.Direction side : new net.minecraft.core.Direction[]{net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.SOUTH}) {
            Storage<ItemVariant> handler = ItemStorage.SIDED.find(level, pos, side);
            try (var tx = Transaction.openOuter()) {
                helper.assertValueEqual(handler.extract(ItemVariant.of(Items.COBBLESTONE), 4, tx), 4L, "Items can be taken through the " + side + " face");
                helper.assertValueEqual(handler.insert(ItemVariant.of(Items.COBBLESTONE), 5, tx), 5L, "Items can be put in through the " + side + " face");
            }
        }
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 20, "The test transactions changed nothing");
        dock.setSideMode(net.minecraft.core.Direction.NORTH, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.NEUTRAL);
        helper.assertTrue(ItemStorage.SIDED.find(level, pos, net.minecraft.core.Direction.NORTH) != null, "Unblocking a face exposes it again");
        helper.succeed();
    }
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void dock_pushes_and_pulls_items_through_its_faces(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        helper.setBlock(DOCK.east(), Blocks.CHEST);
        helper.setBlock(DOCK.west(), Blocks.CHEST);
        helper.setBlock(DOCK.south(), Blocks.CHEST);
        var east = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.east()));
        var west = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.west()));
        var south = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.south()));
        west.setItem(0, new ItemStack(Items.DIRT, 30));
        south.setItem(0, new ItemStack(Items.SAND, 10));
        dock.setSideMode(net.minecraft.core.Direction.EAST, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH);
        dock.setSideMode(net.minecraft.core.Direction.WEST, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PULL);
        helper.runAfterDelay(DeepNullDockBlockEntity.ITEM_PUSH_INTERVAL * 3, () -> {
            helper.assertValueEqual(count(east, Items.COBBLESTONE), 39, "The Push face gets everything above Keep 1");
            helper.assertTrue(west.isEmpty(), "The Pull face's chest is emptied into the Null");
            helper.assertValueEqual(count(south, Items.SAND), 10, "A Neutral face's chest is left alone");
            helper.assertValueEqual(count(east, Items.DIRT), 29, "Pulled dirt carries on out of the Push face, down to Keep 1");
            helper.succeed();
        });
    }
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void dock_takes_energy_in_only_through_neutral_and_pull_faces(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.DIAMOND));
        dock.createInventory().getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENERGY.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENERGY));
        dock.markStoredDeepNullChanged();
        dock.setSideMode(net.minecraft.core.Direction.EAST, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH);
        dock.setSideMode(net.minecraft.core.Direction.SOUTH, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH_PULL);
        dock.setSideMode(net.minecraft.core.Direction.WEST, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.BLOCKED);
        dock.setSideMode(net.minecraft.core.Direction.NORTH, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PULL);
        BlockPos pos = helper.absolutePos(DOCK);
        var level = helper.getLevel();
        helper.assertTrue(team.reborn.energy.api.EnergyStorage.SIDED.find(level, pos, net.minecraft.core.Direction.WEST) == null, "No energy through a Blocked face");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(team.reborn.energy.api.EnergyStorage.SIDED.find(level, pos, net.minecraft.core.Direction.EAST).insert(1000, tx), 0L, "A Push face takes no energy in");
            helper.assertValueEqual(team.reborn.energy.api.EnergyStorage.SIDED.find(level, pos, net.minecraft.core.Direction.SOUTH).insert(1000, tx), 0L, "A Push/Pull face takes no energy in");
            helper.assertTrue(team.reborn.energy.api.EnergyStorage.SIDED.find(level, pos, net.minecraft.core.Direction.NORTH).insert(1000, tx) > 0, "A Pull face takes energy in");
            helper.assertTrue(team.reborn.energy.api.EnergyStorage.SIDED.find(level, pos, net.minecraft.core.Direction.UP).insert(1000, tx) > 0, "A Neutral face takes energy in");
        }
        helper.succeed();
    }
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void dock_transfer_limit_caps_each_face_per_tick(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        helper.setBlock(DOCK.east(), Blocks.CHEST);
        var east = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.east()));
        dock.setTransferLimit(5);
        dock.setSideMode(net.minecraft.core.Direction.EAST, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH);
        helper.assertValueEqual(dock.pushItems(helper.getLevel(), helper.absolutePos(DOCK)), 5, "One move sends the limit, not more");
        helper.assertValueEqual(count(east, Items.COBBLESTONE) <= 10, true, "At most two moves have run");
        dock.setTransferLimit(0);
        helper.assertValueEqual(dock.getTransferLimit(), 1, "The limit stops at 1");
        dock.setTransferLimit(100);
        helper.assertValueEqual(dock.getTransferLimit(), 64, "The limit stops at 64");
        helper.assertValueEqual(dock.fluidTransferLimit(), 1000, "The fluid Transfer Rate is separate and starts at 1,000 mB");
        dock.setFluidTransferLimit(5000);
        helper.assertValueEqual(dock.fluidTransferLimit(), 1000, "The fluid Transfer Rate stops at 1,000 mB");
        dock.setFluidTransferLimit(250);
        dock.setTransferLimit(12);
        var registries = helper.getLevel().registryAccess();
        var saved = dock.saveCustomOnly(registries);
        dock.setTransferLimit(64);
        dock.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, registries, saved));
        helper.assertValueEqual(dock.getTransferLimit(), 12, "The limit survives a save");
        helper.assertValueEqual(dock.fluidTransferLimit(), 250, "The fluid Transfer Rate survives a save");
        helper.succeed();
    }
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void docks_saved_with_auto_export_load_as_push_and_settings_survive_a_save(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        var registries = helper.getLevel().registryAccess();
        net.minecraft.nbt.CompoundTag old = new net.minecraft.nbt.CompoundTag();
        old.putBoolean("AutoExport", true);
        dock.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, registries, old));
        for (var face : dev.deepdaddyttv.deepnullreforged.block.DockFace.values()) {
            helper.assertValueEqual(dock.getSideMode(face), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH, "Auto-Export on becomes Push on " + face);
        }
        old.putBoolean("AutoExport", false);
        dock.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, registries, old));
        for (var face : dev.deepdaddyttv.deepnullreforged.block.DockFace.values()) {
            helper.assertValueEqual(dock.getSideMode(face), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.NEUTRAL, "Auto-Export off becomes Neutral on " + face);
        }
        dock.setSideMode(dev.deepdaddyttv.deepnullreforged.block.DockFace.BACK, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.BLOCKED);
        dock.setTopDirection(net.minecraft.core.Direction.EAST);
        net.minecraft.nbt.CompoundTag saved = dock.saveCustomOnly(registries);
        dock.setAllSideModes(dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH);
        dock.setTopDirection(net.minecraft.core.Direction.NORTH);
        dock.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, registries, saved));
        helper.assertValueEqual(dock.getSideMode(dev.deepdaddyttv.deepnullreforged.block.DockFace.BACK), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.BLOCKED, "Face modes survive a save");
        helper.assertValueEqual(dock.getSideMode(dev.deepdaddyttv.deepnullreforged.block.DockFace.TOP), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.NEUTRAL, "Other faces survive a save");
        helper.assertValueEqual(dock.getTopDirection(), net.minecraft.core.Direction.EAST, "The Top direction survives a save");
        helper.succeed();
    }
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void synchronizer_copies_and_pastes_dock_sides(GameTestHelper helper) {
        var source = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        BlockPos otherPos = DOCK.east(2);
        helper.setBlock(otherPos, ModBlocks.DEEP_NULL_DOCK.get());
        var target = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(otherPos));
        source.setSideMode(dev.deepdaddyttv.deepnullreforged.block.DockFace.LEFT, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PULL);
        source.setSideMode(dev.deepdaddyttv.deepnullreforged.block.DockFace.BACK, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.BLOCKED);
        source.setTransferLimit(20);
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack sync = new ItemStack(dev.deepdaddyttv.deepnullreforged.registry.ModItems.SYNCHRONIZER.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sync);
        player.setShiftKeyDown(true);
        BlockPos abs = helper.absolutePos(DOCK);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(abs), net.minecraft.core.Direction.UP, abs, false));
        player.setShiftKeyDown(false);
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem.hasDockSides(held), "Crouch right-click copies the dock's sides");
        helper.assertTrue(held.hasFoil(), "A Synchronizer holding dock sides glows");
        helper.assertTrue(source.hasStoredDeepNull(), "Copying doesn't take the Null out");
        BlockPos tAbs = helper.absolutePos(otherPos);
        player.gameMode.useItemOn(player, helper.getLevel(), held, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(tAbs), net.minecraft.core.Direction.UP, tAbs, false));
        helper.assertValueEqual(target.getSideMode(dev.deepdaddyttv.deepnullreforged.block.DockFace.LEFT), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PULL, "Right-click pastes Left");
        helper.assertValueEqual(target.getSideMode(dev.deepdaddyttv.deepnullreforged.block.DockFace.BACK), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.BLOCKED, "Right-click pastes Back");
        helper.assertValueEqual(target.getSideMode(dev.deepdaddyttv.deepnullreforged.block.DockFace.FRONT), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.NEUTRAL, "Right-click pastes Front");
        helper.assertValueEqual(target.getTransferLimit(), 20, "Right-click pastes the transfer limit");
        player.setShiftKeyDown(true);
        held.use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        helper.assertFalse(dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem.hasDockSides(player.getMainHandItem()), "Crouch right-click in the air clears it");
        helper.assertFalse(player.getMainHandItem().hasFoil(), "A cleared Synchronizer stops glowing");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void a_dock_only_reports_changes_from_committed_transfers(GameTestHelper helper) {
        DeepNullInventory contents = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        contents.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        var dock = dock(helper, contents.backingStack());
        BlockPos pos = helper.absolutePos(DOCK);
        var chunk = helper.getLevel().getChunkAt(pos);
        ItemVariant cobblestone = ItemVariant.of(Items.COBBLESTONE);
        for (net.minecraft.core.Direction side : new net.minecraft.core.Direction[] {null, net.minecraft.core.Direction.NORTH}) {
            Storage<ItemVariant> items = dock.getTransferItemHandler(side);
            // Marking the chunk unsaved, telling neighbours and telling clients all happen in the same step.
            chunk.tryMarkSaved();
            try (var tx = Transaction.openOuter()) {
                helper.assertValueEqual(items.insert(cobblestone, 8, tx), 8L, "The dock takes the tried insert");
                helper.assertFalse(chunk.isUnsaved(), "A dock reports nothing while a transfer is open");
            }
            helper.assertFalse(chunk.isUnsaved(), "A dock reports nothing after an insert was only tried out");
            try (var tx = Transaction.openOuter()) {
                try (var nested = tx.openNested()) {
                    items.extract(cobblestone, 8, nested);
                }
            }
            helper.assertFalse(chunk.isUnsaved(), "A dock reports nothing after a nested transfer was only tried out");
            helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 64, "Trying transfers out changes nothing");
            try (var tx = Transaction.openOuter()) {
                items.insert(cobblestone, 8, tx);
                tx.commit();
            }
            helper.assertTrue(chunk.isUnsaved(), "A committed insert is reported");
            chunk.tryMarkSaved();
            try (var tx = Transaction.openOuter()) {
                items.extract(cobblestone, 8, tx);
                tx.commit();
            }
            helper.assertTrue(chunk.isUnsaved(), "A committed extract is reported");
        }
        helper.succeed();
    }
}
