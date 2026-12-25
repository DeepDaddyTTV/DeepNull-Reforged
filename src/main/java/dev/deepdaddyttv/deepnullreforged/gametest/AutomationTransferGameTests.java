package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import dev.deepdaddyttv.deepnullreforged.compat.transfer.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

/** Fluid and item transfers into and out of held and docked Nulls through the Fabric Transfer API. */
public final class AutomationTransferGameTests {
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_linked_dampnull_rolls_back_aborted_fluid_transfers(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        helper.assertTrue(DeepNullInventory.linkDockedNull(dock, card) != null, "Linking starts a channel");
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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

    /** Auto-Export pushes a docked Null's stored items into a touching chest, leaving what each slot keeps. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 100)
    public static void auto_export_pushes_stored_items_into_a_touching_chest(GameTestHelper helper) {
        BlockPos chestPos = DOCK.east();
        helper.setBlock(chestPos, Blocks.CHEST);
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 19));
        dock.setAutoExportEnabled(true);
        helper.succeedWhen(() -> {
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(chestPos));
            int inDock = dock.createInventory().getStackInSlot(0).getCount();
            helper.assertValueEqual(chest.countItem(Items.COBBLESTONE) + inDock, 19, "No cobblestone is lost");
            helper.assertValueEqual(chest.countItem(Items.COBBLESTONE), 18, "Auto-Export moves everything but the kept 1");
            helper.assertValueEqual(inDock, 1, "The dock keeps 1");
        });
    }

    /** With Auto-Export off, a dock never pushes its stored items. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_dock_without_auto_export_pushes_no_items(GameTestHelper helper) {
        BlockPos chestPos = DOCK.east();
        helper.setBlock(chestPos, Blocks.CHEST);
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 19));
        helper.runAfterDelay(40, () -> {
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(chestPos));
            helper.assertValueEqual(chest.countItem(Items.COBBLESTONE), 0, "Nothing is pushed with Auto-Export off");
            helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 19, "The dock keeps everything");
            helper.succeed();
        });
    }

    /** Two touching Auto-Export docks don't pass items back and forth. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void auto_export_skips_other_docks(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 19));
        dock.setAutoExportEnabled(true);
        BlockPos otherPos = DOCK.east();
        helper.setBlock(otherPos, ModBlocks.DEEP_NULL_DOCK.get());
        var other = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(otherPos));
        other.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        other.setAutoExportEnabled(true);
        helper.runAfterDelay(40, () -> {
            helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 19, "Nothing moves into the other dock");
            helper.assertTrue(other.createInventory().getStackInSlot(0).isEmpty(), "The other dock receives nothing");
            helper.succeed();
        });
    }

    /** Auto-Export on a docked DampNull pours its stored fluid into a touching cauldron. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 100)
    public static void auto_export_pours_a_damp_nulls_fluid_into_a_touching_cauldron(GameTestHelper helper) {
        BlockPos cauldronPos = DOCK.east();
        helper.setBlock(cauldronPos, Blocks.CAULDRON);
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        dock.setAutoExportEnabled(true);
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.WATER_CAULDRON, cauldronPos);
            helper.assertValueEqual(water(dock.createInventory()), BUCKET, "One bucket leaves the DampNull");
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void auto_export_into_a_small_tank_keeps_the_overflow(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        var tank = new net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage<FluidVariant>() {
            @Override
            protected FluidVariant getBlankVariant() {
                return FluidVariant.blank();
            }

            @Override
            protected long getCapacity(FluidVariant variant) {
                return FluidConstants.BUCKET * 3 / 2;
            }
        };
        var fluids = dock.getTransferStorages().fluids();
        for (int i = 0; i < 3; i++) {
            net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil.move(fluids, tank, variant -> true, FluidConstants.BUCKET, null);
        }
        helper.assertValueEqual(tank.amount, FluidConstants.BUCKET * 3 / 2, "The tank fills to its capacity");
        helper.assertValueEqual(water(dock.createInventory()), BUCKET / 2, "What the tank can't take stays in the DampNull");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_dock_only_reports_changes_from_committed_transfers(GameTestHelper helper) {
        var dock = dock(helper, stockedNull(helper));
        var chunk = helper.getLevel().getChunkAt(helper.absolutePos(DOCK));
        Storage<ItemVariant> items = dock.getTransferStorages().items();
        ItemVariant cobblestone = ItemVariant.of(Items.COBBLESTONE);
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
        helper.succeed();
    }

    /** A hopper below the dock with no room for the stored item tries to take it and rolls that back. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void items_taken_through_an_open_dock_screen_leave_the_null_after_a_blocked_hopper(GameTestHelper helper) {
        var dock = dock(helper, stockedNull(helper));
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        var menu = DeepNullMenu.forDock(1, player.getInventory(), dock);
        player.containerMenu = menu;
        blockedHopperPull(helper);

        menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
        int taken = player.getInventory().countItem(Items.COBBLESTONE);
        helper.assertTrue(taken > 0, "Shift-clicking takes cobblestone out of the docked Null");
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount() + taken, 64, "Cobblestone in the dock and the player's inventory");
        helper.assertTrue(menu.hasCurrentSourceIdentity(), "The open screen still belongs to the docked Null");

        try (var tx = Transaction.openOuter()) {
            dock.getTransferStorages().items().insert(ItemVariant.of(Items.COBBLESTONE), 10, tx);
            tx.commit();
        }
        menu.broadcastChanges();
        helper.assertValueEqual(menu.getSlot(0).getItem().getCount(), 74 - taken, "The open screen shows a committed insert");
        player.containerMenu = player.inventoryMenu;
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void items_put_in_through_an_open_dock_screen_are_stored_after_a_blocked_hopper(GameTestHelper helper) {
        var dock = dock(helper, stockedNull(helper));
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        var menu = DeepNullMenu.forDock(1, player.getInventory(), dock);
        player.containerMenu = menu;
        blockedHopperPull(helper);

        menu.setCarried(new ItemStack(Items.COBBLESTONE, 16));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().isEmpty(), "The screen takes the held cobblestone");
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 80, "Cobblestone in the dock");
        player.containerMenu = player.inventoryMenu;
        helper.succeed();
    }

    private static ItemStack stockedNull(GameTestHelper helper) {
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        var contents = new DeepNullInventory(DeepNullTier.EMERALD, nullStack, helper.getLevel().registryAccess(), null);
        contents.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        contents.setExtractionMode(0, ItemExtractionMode.KEEP_NONE);
        return nullStack;
    }

    private static void blockedHopperPull(GameTestHelper helper) {
        BlockPos below = DOCK.below();
        helper.setBlock(below, Blocks.HOPPER);
        var hopper = (HopperBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(below));
        for (int slot = 0; slot < hopper.getContainerSize(); slot++) {
            hopper.setItem(slot, new ItemStack(Items.DIRT));
        }
        HopperBlockEntity.suckInItems(helper.getLevel(), hopper);
        helper.assertValueEqual(hopper.countItem(Items.COBBLESTONE), 0, "Cobblestone in the blocked hopper");
        helper.setBlock(below, Blocks.AIR);
    }
}
