package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.DockSideMode;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterEntry;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterList;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** The per-slot void limit: keep this many, destroy the rest. */
public final class VoidLimitGameTests implements ChunkLoadedGameTest {
    private static final DeepNullTier TIER = DeepNullTier.EMERALD;
    private static final BlockPos DOCK = new BlockPos(1, 1, 1);

    public VoidLimitGameTests() {
    }

    // ---- helpers ----

    private static DeepNullInventory open(GameTestHelper helper, ItemStack stack) {
        return new DeepNullInventory(TIER, stack, helper.getLevel().registryAccess(), null);
    }

    /** A Null with a Filter Upgrade, which lets it pick up new items, holding cobblestone in slot 0 limited to 64. */
    private static ItemStack limited(GameTestHelper helper, int cobblestone, Consumer<DeepNullInventory> setup) {
        ItemStack stack = DeepNullGameTestSupport.deepNullStack(TIER);
        DeepNullInventory inventory = open(helper, stack);
        inventory.getUpgradeHandler().insertItem(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER), false);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, cobblestone));
        inventory.setVoidLimit(0, 64);
        setup.accept(inventory);
        return stack;
    }

    private static ItemStack limited(GameTestHelper helper, int cobblestone) {
        return limited(helper, cobblestone, unused -> { });
    }

    private static ServerPlayer player(GameTestHelper helper, ItemStack... carried) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        player.setGameMode(GameType.SURVIVAL);
        for (int slot = 0; slot < carried.length; slot++) {
            player.getInventory().setItem(slot, carried[slot]);
        }
        return player;
    }

    private static void pickUp(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
        Vec3 pos = helper.absoluteVec(new Vec3(1.5D, 1.5D, 1.5D));
        ItemEntity entity = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack);
        entity.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(entity);
        entity.playerTouch(player);
        helper.assertTrue(entity.isRemoved() || entity.getItem().isEmpty(), "Nothing is left on the ground");
    }

    private static int carried(ServerPlayer player, Item item) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            total += stack.is(item) ? stack.getCount() : 0;
        }
        return total;
    }

    private static int stored(DeepNullInventory inventory, Item item) {
        return DeepNullGameTestSupport.storedItemCount(inventory, item);
    }

    private static DeepNullDockBlockEntity dock(GameTestHelper helper, ItemStack stack) {
        helper.setBlock(DOCK, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK));
        dock.setStoredDeepNull(stack);
        return dock;
    }

    /** Pushes into one slot, or anywhere for slot -1. Returns how many were taken. */
    private static int push(GameTestHelper helper, BlockPos pos, int slot, Item item, int count, boolean commit) {
        var storage = (SlottedStorage<ItemVariant>) ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), null);
        try (var tx = Transaction.openOuter()) {
            long taken = slot < 0 ? storage.insert(ItemVariant.of(item), count, tx) : storage.getSlot(slot).insert(ItemVariant.of(item), count, tx);
            if (commit) {
                tx.commit();
            }
            return (int) taken;
        }
    }

    // ---- pickups ----

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void a_pickup_fills_to_the_limit_and_the_rest_is_destroyed(GameTestHelper helper) {
        ItemStack stack = limited(helper, 60);
        ServerPlayer player = player(helper, stack);
        boolean before = DeepNullConfig.voidFullItemsOnPickup();
        try {
            for (boolean option : new boolean[] {true, false}) {
                DeepNullConfig.setVoidFullItemsOnPickupForTests(option);
                pickUp(helper, player, new ItemStack(Items.COBBLESTONE, 20));
                helper.assertValueEqual(stored(open(helper, stack), Items.COBBLESTONE), 64, "The Null keeps 64");
                helper.assertValueEqual(carried(player, Items.COBBLESTONE), 0, "and the rest is gone, whatever the server option says");
            }
        } finally {
            DeepNullConfig.setVoidFullItemsOnPickupForTests(before);
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void other_slots_keep_filling_past_the_limit(GameTestHelper helper) {
        ItemStack stack = limited(helper, 64, inventory -> inventory.setStackInSlot(1, new ItemStack(Items.DIRT, 64)));
        ServerPlayer player = player(helper, stack);
        pickUp(helper, player, new ItemStack(Items.DIRT, 64));
        helper.assertValueEqual(stored(open(helper, stack), Items.DIRT), 128, "Dirt has no limit");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void a_second_slot_of_the_same_item_without_a_limit_takes_the_rest(GameTestHelper helper) {
        ItemStack stack = limited(helper, 64, inventory -> inventory.setStackInSlot(3, new ItemStack(Items.COBBLESTONE, 1)));
        ServerPlayer player = player(helper, stack);
        pickUp(helper, player, new ItemStack(Items.COBBLESTONE, 20));
        helper.assertValueEqual(open(helper, stack).getStackInSlot(0).getCount(), 64, "The limited slot stays at 64");
        helper.assertValueEqual(open(helper, stack).getStackInSlot(3).getCount(), 21, "The other one stores the rest");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void lowering_the_limit_destroys_nothing_stored(GameTestHelper helper) {
        ItemStack stack = limited(helper, 200);
        DeepNullInventory inventory = open(helper, stack);
        helper.assertValueEqual(stored(inventory, Items.COBBLESTONE), 200, "What was stored stays");
        ServerPlayer player = player(helper, stack);
        pickUp(helper, player, new ItemStack(Items.COBBLESTONE, 20));
        helper.assertValueEqual(stored(open(helper, stack), Items.COBBLESTONE), 200, "The slot takes no more");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void locked_paused_and_blocking_nulls_destroy_nothing(GameTestHelper helper) {
        for (Consumer<DeepNullInventory> pause : java.util.List.<Consumer<DeepNullInventory>>of(
                inventory -> inventory.setTransferLocked(true),
                inventory -> inventory.setAutoPickupEnabled(false),
                inventory -> inventory.setFilterEntry(FilterList.BLOCKED, 0, FilterEntry.of(new ItemStack(Items.COBBLESTONE))))) {
            ItemStack stack = limited(helper, 64, pause);
            ServerPlayer player = player(helper, stack);
            pickUp(helper, player, new ItemStack(Items.COBBLESTONE, 5));
            helper.assertValueEqual(carried(player, Items.COBBLESTONE), 5, "The cobblestone goes to the player");
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void another_null_that_stores_the_item_goes_first(GameTestHelper helper) {
        ItemStack stores = DeepNullGameTestSupport.deepNullStack(TIER);
        open(helper, stores).setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 1));
        ServerPlayer player = player(helper, limited(helper, 64), stores);
        pickUp(helper, player, new ItemStack(Items.COBBLESTONE, 5));
        helper.assertValueEqual(stored(open(helper, stores), Items.COBBLESTONE), 6, "The other Null stores all of it");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void compression_never_pushes_its_blocks_past_the_limit(GameTestHelper helper) {
        ItemStack stack = DeepNullGameTestSupport.deepNullStack(TIER);
        DeepNullInventory inventory = open(helper, stack);
        inventory.getUpgradeHandler().insertItem(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER), false);
        inventory.getUpgradeHandler().insertItem(DeepNullUpgradeType.ADVANCED_COMPRESSION.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ADVANCED_COMPRESSION), false);
        inventory.setStackInSlot(0, new ItemStack(Items.IRON_BLOCK, 9));
        inventory.setVoidLimit(0, 10);
        ServerPlayer player = player(helper, stack);
        pickUp(helper, player, new ItemStack(Items.IRON_INGOT, 27));
        DeepNullInventory after = open(helper, stack);
        helper.assertValueEqual(stored(after, Items.IRON_BLOCK), 10, "Blocks stop at 10");
        helper.assertValueEqual(stored(after, Items.IRON_INGOT) + carried(player, Items.IRON_INGOT), 18, "The other ingots are kept as they are");
        helper.succeed();
    }

    // ---- by hand ----

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void items_put_in_by_hand_are_never_destroyed(GameTestHelper helper) {
        ServerPlayer player = player(helper, limited(helper, 60));
        player.getInventory().setItem(1, new ItemStack(Items.COBBLESTONE, 20));
        DeepNullMenu menu = DeepNullMenu.forItem(1, player.getInventory(), 0, TIER);
        int source = -1;
        for (int i = menu.getPlayerInventorySlotStartIndex(); i < menu.slots.size(); i++) {
            if (menu.slots.get(i).getItem().is(Items.COBBLESTONE)) {
                source = i;
            }
        }
        menu.quickMoveStack(player, source);
        helper.assertValueEqual(menu.getDankInventory().getStackInSlot(0).getCount(), 64, "Shift-click fills to 64");
        helper.assertTrue(menu.getDankInventory().getStackInSlot(1).isEmpty(), "and starts no second slot");
        helper.assertValueEqual(carried(player, Items.COBBLESTONE), 16, "The rest stays with the player");

        menu.setCarried(new ItemStack(Items.COBBLESTONE, 10));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertValueEqual(menu.getDankInventory().getStackInSlot(0).getCount() + menu.getCarried().getCount(), 74, "A click loses nothing");
        helper.assertValueEqual(menu.getDankInventory().getStackInSlot(0).getCount(), 64, "and doesn't pass the limit");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void the_dialog_sets_the_limit_on_the_slots_it_covers(GameTestHelper helper) {
        ItemStack stack = limited(helper, 10, inventory -> {
            inventory.setVoidLimit(0, 0);
            inventory.setStackInSlot(1, new ItemStack(Items.DIRT, 10));
        });
        ServerPlayer player = player(helper, stack);
        DeepNullMenu menu = DeepNullMenu.forItem(1, player.getInventory(), 0, TIER);
        helper.assertTrue(menu.beginExtractionEdit(1L, 0, false) && menu.setVoidLimitEdit(1L, 64), "Set one slot");
        helper.assertValueEqual(menu.getDankInventory().getVoidLimit(0), 64, "The slot is limited");
        helper.assertValueEqual(menu.getDankInventory().getVoidLimit(1), 0, "The other isn't");
        helper.assertTrue(menu.beginExtractionEdit(2L, 0, true) && menu.setVoidLimitEdit(2L, 100), "Set all of them");
        helper.assertValueEqual(menu.getDankInventory().getVoidLimit(1), 100, "Now both are limited");
        helper.assertValueEqual(menu.getDankInventory().getVoidLimit(2), 0, "Empty slots aren't");
        helper.assertFalse(menu.setVoidLimitEdit(1L, 5), "A closed edit changes nothing");
        helper.assertTrue(menu.setVoidLimitEdit(2L, 0), "Turn it off");
        helper.assertValueEqual(menu.getDankInventory().getVoidLimit(0), 0, "0 is off");
        helper.succeed();
    }

    // ---- saving ----

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void the_limit_is_saved_moves_with_its_slot_and_stays_when_it_empties(GameTestHelper helper) {
        ItemStack stack = limited(helper, 10);
        DeepNullInventory inventory = open(helper, stack);
        helper.assertValueEqual(inventory.getVoidLimit(0), 64, "Saved");
        inventory.moveSlot(0, 5);
        helper.assertValueEqual(inventory.getVoidLimit(5), 64, "It moves with the item");
        helper.assertValueEqual(inventory.getVoidLimit(0), 0, "and leaves the old slot");
        inventory.consumeStoredItem(5, 10);
        helper.assertTrue(inventory.getStackInSlot(5).isEmpty(), "The slot is empty");
        helper.assertValueEqual(open(helper, stack).getVoidLimit(5), 64, "An emptied slot remembers it");

        ItemStack copy = DeepNullGameTestSupport.deepNullStack(TIER);
        helper.assertTrue(open(helper, copy).importConfiguration(open(helper, stack).exportConfiguration()), "Copy the settings");
        helper.assertValueEqual(open(helper, copy).getVoidLimit(5), 64, "The Synchronizer copies it");
        inventory.setVoidLimit(5, Integer.MAX_VALUE);
        helper.assertValueEqual(inventory.getFillLimit(5), inventory.getSlotLimit(5), "Never above the tier's capacity");
        helper.succeed();
    }

    // ---- automation ----

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void pipes_into_a_dock_fill_to_the_limit_and_destroy_the_rest(GameTestHelper helper) {
        var dock = dock(helper, limited(helper, 60));
        helper.assertValueEqual(push(helper, DOCK, -1, Items.COBBLESTONE, 20, false), 20, "All of it is taken");
        helper.assertValueEqual(push(helper, DOCK, 7, Items.COBBLESTONE, 5, false), 5, "also when aimed at an empty slot");
        helper.assertValueEqual(stored(dock.createInventory(), Items.COBBLESTONE), 60, "A cancelled transfer changes nothing");
        push(helper, DOCK, -1, Items.COBBLESTONE, 20, true);
        push(helper, DOCK, 7, Items.COBBLESTONE, 5, true);
        helper.assertValueEqual(stored(dock.createInventory(), Items.COBBLESTONE), 64, "64 are kept");
        dock.createInventory().setTransferLocked(true);
        helper.assertValueEqual(push(helper, DOCK, -1, Items.COBBLESTONE, 3, false), 0, "A locked Null destroys nothing");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void a_large_push_into_an_empty_limited_slot_keeps_the_limit(GameTestHelper helper) {
        var dock = dock(helper, limited(helper, 1, inventory -> inventory.consumeStoredItem(0, 1)));
        helper.assertValueEqual(push(helper, DOCK, -1, Items.DIRT, 500, true), 500, "All of it is taken");
        helper.assertValueEqual(stored(dock.createInventory(), Items.DIRT), 64, "64 are kept, in one slot");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void a_hopper_keeps_running_into_a_limited_slot(GameTestHelper helper) {
        var dock = dock(helper, limited(helper, 63));
        helper.setBlock(DOCK.above(), Blocks.HOPPER);
        var hopper = (HopperBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.above()));
        hopper.setItem(0, new ItemStack(Items.COBBLESTONE, 3));
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(hopper.getItem(0).isEmpty(), "The hopper empties");
            helper.assertValueEqual(stored(dock.createInventory(), Items.COBBLESTONE), 64, "The slot keeps 64");
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void pull_sides_controllers_and_refills_stop_at_the_limit(GameTestHelper helper) {
        helper.setBlock(DOCK.north(), ModBlocks.NULL_CONTROLLER.get());
        var controller = (NullControllerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.north()));
        var dock = dock(helper, limited(helper, 64));
        controller.link(dock.getBlockPos());
        helper.setBlock(DOCK.west(), Blocks.CHEST);
        var chest = (ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.west()));
        chest.setItem(0, new ItemStack(Items.COBBLESTONE, 5));
        chest.setItem(1, new ItemStack(Items.DIRT, 5));
        dock.setSideMode(Direction.WEST, DockSideMode.PULL);
        helper.assertValueEqual(push(helper, DOCK.north(), -1, Items.COBBLESTONE, 3, false), 0, "The controller refuses more");
        helper.assertValueEqual(push(helper, DOCK.north(), 7, Items.COBBLESTONE, 3, false), 0, "also when aimed at a slot");
        helper.runAfterDelay(DeepNullDockBlockEntity.ITEM_PUSH_INTERVAL * 3, () -> {
            helper.assertValueEqual(chest.getItem(0).getCount(), 5, "The Pull face leaves the cobblestone");
            helper.assertTrue(chest.getItem(1).isEmpty(), "and takes the dirt");
            helper.succeed();
        });
    }
}
