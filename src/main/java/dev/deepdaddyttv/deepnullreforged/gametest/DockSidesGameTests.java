package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.items.IItemHandler;

/** Dock faces (Push, Pull, Push/Pull, Neutral, Blocked), Transfer Rate and the Synchronizer copy of dock sides. */
public final class DockSidesGameTests implements ChunkLoadedGameTest {
    private static final BlockPos DOCK = new BlockPos(1, 1, 1);

    public DockSidesGameTests() {
    }

    private static DeepNullDockBlockEntity dock(GameTestHelper helper, ItemStack nullStack) {
        helper.setBlock(DOCK, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK));
        dock.setStoredDeepNull(nullStack);
        return dock;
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void dock_faces_let_neighbours_in_and_out_unless_blocked(GameTestHelper helper) {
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void dock_takes_energy_in_only_through_neutral_and_pull_faces(GameTestHelper helper) {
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void dock_pushes_and_pulls_items_through_its_faces(GameTestHelper helper) {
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void docks_saved_with_auto_export_load_as_push_and_settings_survive_a_save(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        var registries = helper.getLevel().registryAccess();
        net.minecraft.nbt.CompoundTag old = new net.minecraft.nbt.CompoundTag();
        old.putBoolean("AutoExport", true);
        dock.loadCustomOnly(old, registries);
        for (var face : dev.deepdaddyttv.deepnullreforged.block.DockFace.values()) {
            helper.assertValueEqual(dock.getSideMode(face), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH, "Auto-Export on becomes Push on " + face);
        }
        old.putBoolean("AutoExport", false);
        dock.loadCustomOnly(old, registries);
        for (var face : dev.deepdaddyttv.deepnullreforged.block.DockFace.values()) {
            helper.assertValueEqual(dock.getSideMode(face), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.NEUTRAL, "Auto-Export off becomes Neutral on " + face);
        }
        dock.setSideMode(dev.deepdaddyttv.deepnullreforged.block.DockFace.BACK, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.BLOCKED);
        dock.setTopDirection(net.minecraft.core.Direction.EAST);
        net.minecraft.nbt.CompoundTag saved = dock.saveCustomOnly(registries);
        dock.setAllSideModes(dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PUSH);
        dock.setTopDirection(net.minecraft.core.Direction.NORTH);
        dock.loadCustomOnly(saved, registries);
        helper.assertValueEqual(dock.getSideMode(dev.deepdaddyttv.deepnullreforged.block.DockFace.BACK), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.BLOCKED, "Face modes survive a save");
        helper.assertValueEqual(dock.getSideMode(dev.deepdaddyttv.deepnullreforged.block.DockFace.TOP), dev.deepdaddyttv.deepnullreforged.block.DockSideMode.NEUTRAL, "Other faces survive a save");
        helper.assertValueEqual(dock.getTopDirection(), net.minecraft.core.Direction.EAST, "The Top direction survives a save");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void dock_faces_are_named_from_the_dock(GameTestHelper helper) {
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void synchronizer_copies_and_pastes_dock_sides(GameTestHelper helper) {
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void dock_transfer_limit_caps_each_face_per_tick(GameTestHelper helper) {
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
        dock.loadCustomOnly(saved, registries);
        helper.assertValueEqual(dock.getTransferLimit(), 12, "The limit survives a save");
        helper.assertValueEqual(dock.fluidTransferLimit(), 250, "The fluid Transfer Rate survives a save");
        helper.succeed();
    }
}
