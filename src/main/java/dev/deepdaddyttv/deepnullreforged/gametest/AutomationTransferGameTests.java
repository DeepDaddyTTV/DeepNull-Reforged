package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import team.reborn.energy.api.EnergyStorage;

/** Fluid and item transfers into and out of held and docked Nulls through the Fabric Transfer API. */
public final class AutomationTransferGameTests implements ChunkLoadedGameTest {
    private static final BlockPos DOCK = new BlockPos(1, 1, 1);
    private static final int BUCKET = FluidType.BUCKET_VOLUME;
    private static final long DROPLETS = FluidConstants.BUCKET;
    private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);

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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void held_dampnull_fluid_storage_writes_through_its_item_context(GameTestHelper helper) {
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON);
        new DeepNullInventory(DeepNullTier.IRON, dampNull, helper.getLevel().registryAccess(), null)
                .fillFluid(new FluidStack(Fluids.WATER, BUCKET * 4), false);
        SimpleContainer container = new SimpleContainer(1);
        container.setItem(0, dampNull);
        ContainerItemContext context = ContainerItemContext.ofSingleSlot(InventoryStorage.of(container, null).getSlot(0));
        Storage<FluidVariant> fluids = context.find(FluidStorage.ITEM);
        helper.assertTrue(fluids != null, "A held DampNull exposes fluid storage");

        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(fluids.extract(WATER, DROPLETS, tx), DROPLETS, "Draining takes one bucket");
        }
        helper.assertValueEqual(water(helper, container.getItem(0)), BUCKET * 4, "An aborted drain leaves the DampNull full");

        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(fluids.extract(WATER, DROPLETS, tx), DROPLETS, "Draining takes one bucket");
            tx.commit();
        }
        helper.assertValueEqual(water(helper, container.getItem(0)), BUCKET * 3, "A committed drain reaches the DampNull in its slot");

        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(fluids.insert(WATER, DROPLETS * 2, tx), DROPLETS * 2, "Filling adds two buckets");
            tx.commit();
        }
        helper.assertValueEqual(water(helper, container.getItem(0)), BUCKET * 5, "A committed fill reaches the DampNull in its slot");
        helper.succeed();
    }

    private static ContainerItemContext heldContext(SimpleContainer container) {
        return ContainerItemContext.ofSingleSlot(InventoryStorage.of(container, null).getSlot(0));
    }

    private static DeepNullInventory emerald(GameTestHelper helper, SimpleContainer container) {
        return new DeepNullInventory(DeepNullTier.EMERALD, container.getItem(0), helper.getLevel().registryAccess(), null);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void two_accessors_on_a_held_dampnull_keep_each_others_fluid(GameTestHelper helper) {
        SimpleContainer container = new SimpleContainer(DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD));
        emerald(helper, container).setSelectedSlot(0);
        Storage<FluidVariant> first = heldContext(container).find(FluidStorage.ITEM);
        Storage<FluidVariant> second = heldContext(container).find(FluidStorage.ITEM);
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(first.insert(WATER, DROPLETS, tx), DROPLETS, "First fill");
            tx.commit();
        }
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(second.insert(WATER, DROPLETS * 2, tx), DROPLETS * 2, "Second fill");
            tx.commit();
        }
        helper.assertValueEqual(emerald(helper, container).getFluidInSlot(0).getAmount(), BUCKET * 3, "Both fills are kept");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(first.extract(WATER, DROPLETS * 3, tx), DROPLETS * 3, "First accessor drains both fills");
            helper.assertValueEqual(second.extract(WATER, DROPLETS * 3, tx), 0L, "Drained fluid cannot be drained again");
            tx.commit();
        }
        emerald(helper, container).setSelectedSlot(2);
        try (var tx = Transaction.openOuter()) {
            first.insert(WATER, DROPLETS, tx);
            tx.commit();
        }
        helper.assertValueEqual(emerald(helper, container).getFluidInSlot(2).getAmount(), BUCKET, "A kept accessor follows the selected tank");
        helper.assertTrue(emerald(helper, container).getFluidInSlot(0).isEmpty(), "The old tank stays empty");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void accessors_on_a_held_null_keep_newer_items_and_energy(GameTestHelper helper) {
        SimpleContainer container = new SimpleContainer(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        emerald(helper, container).getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENERGY.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENERGY));
        EnergyStorage energy = heldContext(container).find(EnergyStorage.ITEM);
        EnergyStorage otherEnergy = heldContext(container).find(EnergyStorage.ITEM);
        Storage<ItemVariant> items = heldContext(container).find(ItemStorage.ITEM);
        Storage<ItemVariant> otherItems = heldContext(container).find(ItemStorage.ITEM);
        // Contents that arrive after the accessors were made, as from a menu or a pickup.
        emerald(helper, container).setStackInSlot(1, new ItemStack(Items.DIAMOND, 500_000));
        long charged = 0;
        try (var tx = Transaction.openOuter()) {
            charged += energy.insert(500, tx);
            tx.commit();
        }
        try (var tx = Transaction.openOuter()) {
            charged += otherEnergy.insert(500, tx);
            tx.commit();
        }
        helper.assertValueEqual(charged, 1_000L, "Both charges are accepted");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(items.insert(ItemVariant.of(Items.DIRT), 8, tx), 8L, "First item insert");
            tx.commit();
        }
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(otherItems.insert(ItemVariant.of(Items.DIRT), 8, tx), 8L, "Second item insert");
            tx.commit();
        }
        DeepNullInventory result = emerald(helper, container);
        int dirt = 0;
        for (int slot = 0; slot < result.getSlots(); slot++) {
            if (result.getStackInSlot(slot).is(Items.DIRT)) {
                dirt += result.getStackInSlot(slot).getCount();
            }
        }
        helper.assertValueEqual(dirt, 16, "Both item inserts are kept");
        helper.assertValueEqual(result.getStackInSlot(1).getCount(), 500_000, "Newer items are kept");
        helper.assertValueEqual(result.getEnergyStored(), 1_000, "Both charges are kept");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void docked_linked_dampnull_rolls_back_aborted_fluid_transfers(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        helper.assertTrue(DeepNullInventory.linkDockedNull(dock, card, null) != null, "Linking starts a channel");
        helper.assertTrue(dock.createInventory().isOnEnderChannel(), "The docked DampNull is on the channel");
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 2, "The channel holds the water");

        Storage<FluidVariant> fluids = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), null);
        dock.setAutoExportEnabled(true);
        try (var tx = Transaction.openOuter()) {
            helper.assertTrue(fluids.insert(WATER, DROPLETS, tx) > 0, "A test fill is accepted");
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 2, "An aborted fill adds nothing to the channel");
        try (var tx = Transaction.openOuter()) {
            helper.assertTrue(fluids.extract(WATER, DROPLETS, tx) > 0, "A test drain is accepted");
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 2, "An aborted drain takes nothing from the channel");
        try (var tx = Transaction.openOuter()) {
            fluids.insert(WATER, DROPLETS, tx);
            tx.commit();
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 3, "A committed fill reaches the channel");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void dock_item_inserts_fill_the_matching_slot_before_an_empty_one(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(3, new ItemStack(Items.COBBLESTONE, 5));
        var items = (SlottedStorage<ItemVariant>) ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), null);

        try (var tx = Transaction.openOuter()) {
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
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

        @SuppressWarnings("unchecked")
        var items = (SlottedStorage<ItemVariant>) ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), null);
        helper.assertTrue(items != null, "The dock exposes items");
        helper.assertValueEqual(items.getSlot(0).getAmount(), 63L, "64 cobblestone on Keep 1 shows as 63");
        helper.assertValueEqual(items.getSlot(1).getAmount(), 48L, "64 dirt on Keep 16 shows as 48");
        helper.assertTrue(items.getSlot(2).isResourceBlank() || items.getSlot(2).getAmount() == 0, "Keep All shows nothing to take");
        helper.assertTrue(items.getSlot(3).isResourceBlank() || items.getSlot(3).getAmount() == 0, "A single kept gravel shows nothing to take");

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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void networked_storage_compatibility_off_shows_the_full_stored_amount(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory docked = dock.createInventory();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        docked.setStackInSlot(1, new ItemStack(Items.GRAVEL, 1));
        @SuppressWarnings("unchecked")
        var items = (SlottedStorage<ItemVariant>) ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), null);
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void pipes_drain_a_docked_dampnull_with_auto_export_off(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        helper.assertFalse(dock.isAutoExportEnabled(), "Auto-Export is off");
        Storage<FluidVariant> fluids = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), null);
        helper.assertTrue(fluids != null, "The dock exposes fluids");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(fluids.extract(WATER, DROPLETS, tx), DROPLETS, "A pipe drains a bucket");
            tx.commit();
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET, "One bucket is left");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void dock_fluid_inserts_fill_the_matching_tank_before_an_empty_one(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(2, new FluidStack(Fluids.WATER, BUCKET), false);
        var fluids = (SlottedStorage<FluidVariant>) FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), null);

        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(fluids.getSlot(0).insert(WATER, DROPLETS, tx), 0L, "An empty tank refuses water while tank 2 has room");
            helper.assertValueEqual(fluids.insert(WATER, DROPLETS, tx), DROPLETS, "Unaimed fill accepts the water");
            helper.assertValueEqual(fluids.getSlot(0).insert(FluidVariant.of(Fluids.LAVA), DROPLETS, tx), DROPLETS, "An empty tank still takes a new fluid");
            tx.commit();
        }
        DeepNullInventory after = dock.createInventory();
        helper.assertValueEqual(after.getFluidInSlot(2).getAmount(), BUCKET * 2, "Water joins its existing tank");
        helper.assertTrue(after.getFluidInSlot(0).getFluid() == Fluids.LAVA, "Tank 0 holds the lava");
        helper.assertValueEqual(water(after), BUCKET * 2, "No second water tank was started");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void a_dock_only_reports_changes_from_committed_transfers(GameTestHelper helper) {
        DeepNullInventory contents = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        contents.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        var dock = dock(helper, contents.backingStack());
        BlockPos pos = helper.absolutePos(DOCK);
        var chunk = helper.getLevel().getChunkAt(pos);
        ItemVariant cobblestone = ItemVariant.of(Items.COBBLESTONE);
        for (net.minecraft.core.Direction side : new net.minecraft.core.Direction[] {null, net.minecraft.core.Direction.NORTH}) {
            Storage<ItemVariant> items = dock.getTransferItemHandler(side);
            // Marking the chunk unsaved, telling neighbours and telling clients all happen in the same step.
            chunk.setUnsaved(false);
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
            chunk.setUnsaved(false);
            try (var tx = Transaction.openOuter()) {
                items.extract(cobblestone, 8, tx);
                tx.commit();
            }
            helper.assertTrue(chunk.isUnsaved(), "A committed extract is reported");
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void an_open_dock_screen_keeps_its_null_after_a_tried_out_transfer(GameTestHelper helper) {
        DeepNullInventory contents = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        contents.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        contents.setExtractionMode(0, ItemExtractionMode.KEEP_NONE);
        var dock = dock(helper, contents.backingStack());
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        var menu = dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu.forDock(1, player.getInventory(), dock);
        player.containerMenu = menu;
        Storage<ItemVariant> items = dock.getTransferItemHandler(null);
        ItemVariant cobblestone = ItemVariant.of(Items.COBBLESTONE);
        try (var tx = Transaction.openOuter()) {
            items.insert(cobblestone, 10, tx);
            items.extract(cobblestone, 5, tx);
        }
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, player);
        int taken = player.getInventory().countItem(Items.COBBLESTONE);
        helper.assertTrue(taken > 0, "Shift-clicking takes cobblestone out of the docked Null");
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount() + taken, 64, "What the screen gives out leaves the dock");
        helper.assertTrue(menu.hasCurrentSourceIdentity(), "The open screen still shows the docked Null");

        try (var tx = Transaction.openOuter()) {
            items.insert(cobblestone, 10, tx);
            tx.commit();
        }
        menu.broadcastChanges();
        helper.assertValueEqual(menu.getSlot(0).getItem().getCount(), 74 - taken, "The open screen shows a committed insert");
        player.containerMenu = player.inventoryMenu;
        helper.succeed();
    }
}
