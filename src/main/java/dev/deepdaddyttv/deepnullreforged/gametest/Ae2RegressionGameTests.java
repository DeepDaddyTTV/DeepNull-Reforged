package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterEntry;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterList;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidInstance;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static net.minecraft.world.item.Items.COBBLESTONE;
import static net.minecraft.world.item.Items.DIRT;
import static net.minecraft.world.item.Items.STICK;

public final class Ae2RegressionGameTests {
    private Ae2RegressionGameTests() {
    }

    public static void docks_pull_from_an_ae2_sky_stone_tank(GameTestHelper helper) {
        var tankId = net.minecraft.resources.Identifier.parse("ae2:sky_stone_tank");
        if (!net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(tankId)) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var dockPos = new net.minecraft.core.BlockPos(2, 1, 2);
        helper.setBlock(dockPos, dev.deepdaddyttv.deepnullreforged.registry.ModBlocks.DEEP_NULL_DOCK.get());
        helper.setBlock(dockPos.west(), net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(tankId));
        var dock = (dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity) level.getBlockEntity(helper.absolutePos(dockPos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        var tank = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK, helper.absolutePos(dockPos.west()), net.minecraft.core.Direction.EAST);
        helper.assertTrue(tank != null, "The tank offers its fluid to the dock's side");
        try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
            helper.assertValueEqual(tank.insert(net.neoforged.neoforge.transfer.fluid.FluidResource.of(net.minecraft.world.level.material.Fluids.WATER), 4000, tx), 4000, "The tank is filled");
            tx.commit();
        }
        dock.setSideMode(net.minecraft.core.Direction.WEST, dev.deepdaddyttv.deepnullreforged.block.DockSideMode.PULL);
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(tank.getAmountAsInt(0), 0, "The Pull face drains the tank");
            helper.assertValueEqual(dock.createInventory().getFluidInSlot(0).getAmount(), 4000, "into the DampNull");
            helper.succeed();
        });
    }

    public static void shift_right_click_on_an_ae2_cable_places_the_nulls_block(GameTestHelper helper) {
        var cableId = net.minecraft.resources.Identifier.parse("ae2:fluix_glass_cable");
        if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(cableId)) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5D, 4.0D, 4.5D)));
        var base = new net.minecraft.core.BlockPos(1, 1, 1);
        helper.setBlock(base, net.minecraft.world.level.block.Blocks.STONE);
        var absoluteBase = helper.absolutePos(base);
        ItemStack cable = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(cableId));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, cable);
        cable.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absoluteBase).add(0, 0.5D, 0),
                        net.minecraft.core.Direction.UP, absoluteBase, false)));
        var cablePos = base.above();
        var absoluteCable = helper.absolutePos(cablePos);
        helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(absoluteCable).getBlock()).getNamespace().equals("ae2"),
                "The AE2 cable is placed");

        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(COBBLESTONE, 64));
        inventory.setSelectedSlot(0);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);
        player.setShiftKeyDown(true);
        // Click the side of the cable's core, as a player aiming at the cable does.
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absoluteCable).add(0, 0, 0.19D),
                net.minecraft.core.Direction.SOUTH, absoluteCable, false);
        // Through the server's real click handling: events, the sneaking rule and onItemUseFirst all run.
        var result = player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        player.setShiftKeyDown(false);
        helper.assertTrue(level.getBlockState(absoluteCable.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                "Shift-right-click on the cable places cobblestone next to it (result " + result + ")");
        helper.succeed();
    }

    private static net.minecraft.world.item.Item ae2Item(String path) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("ae2:" + path));
    }

    private static boolean ae2TerminalsPresent() {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.Identifier.parse("ae2:terminal"));
    }

    private static void placeAe2(net.minecraft.server.level.ServerPlayer player, GameTestHelper helper, String item,
                                 net.minecraft.core.BlockPos absolute, net.minecraft.core.Direction face, net.minecraft.world.phys.Vec3 hit) {
        ItemStack stack = new ItemStack(ae2Item(item));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(hit, face, absolute, false));
    }

    private static ItemStack nullWithCobblestone(GameTestHelper helper, int count) {
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(COBBLESTONE, count));
        inventory.setSelectedSlot(0);
        return nullStack;
    }

    private static net.minecraft.world.InteractionResult crouchClick(net.minecraft.server.level.ServerPlayer player, GameTestHelper helper, ItemStack nullStack,
                                                                    net.minecraft.core.BlockPos absolute, net.minecraft.world.phys.Vec3 hit) {
        player.setShiftKeyDown(true);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);
        var result = player.gameMode.useItemOn(player, helper.getLevel(), nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(hit, net.minecraft.core.Direction.SOUTH, absolute, false));
        player.setShiftKeyDown(false);
        return result;
    }

    /** Crouch-right-click with a Null on a powered ME Terminal or ME Interface moves items; it never places a block. */
    public static void crouch_click_on_a_powered_terminal_or_interface_does_not_place_the_block(GameTestHelper helper) {
        if (!ae2TerminalsPresent()) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 4.5D)));
        var cellPos = new net.minecraft.core.BlockPos(2, 1, 2);
        var interfacePos = cellPos.east();
        var cablePos = cellPos.west();
        for (var pos : new net.minecraft.core.BlockPos[]{cellPos, interfacePos, cablePos, cellPos.above(), interfacePos.above(), cablePos.above(), interfacePos.south(), cablePos.south()}) {
            helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
        }
        helper.setBlock(cellPos.below(), net.minecraft.world.level.block.Blocks.STONE);
        var absCell = helper.absolutePos(cellPos);
        placeAe2(player, helper, "creative_energy_cell", absCell.below(), net.minecraft.core.Direction.UP,
                net.minecraft.world.phys.Vec3.atCenterOf(absCell.below()).add(0, 0.5D, 0));
        placeAe2(player, helper, "interface", absCell, net.minecraft.core.Direction.EAST,
                net.minecraft.world.phys.Vec3.atCenterOf(absCell).add(0.5D, 0, 0));
        placeAe2(player, helper, "fluix_glass_cable", absCell, net.minecraft.core.Direction.WEST,
                net.minecraft.world.phys.Vec3.atCenterOf(absCell).add(-0.5D, 0, 0));
        var absCable = helper.absolutePos(cablePos);
        placeAe2(player, helper, "terminal", absCable, net.minecraft.core.Direction.SOUTH,
                net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.19D));
        var absInterface = helper.absolutePos(interfacePos);
        helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(absInterface).getBlock()).getPath().equals("interface"),
                "The ME Interface is placed, found " + level.getBlockState(absInterface));

        helper.runAfterDelay(60, () -> {
            for (boolean terminal : new boolean[]{true, false}) {
                ItemStack nullStack = nullWithCobblestone(helper, 20);
                var target = terminal ? absCable : absInterface;
                var hit = terminal
                        ? net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.45D)
                        : net.minecraft.world.phys.Vec3.atCenterOf(absInterface).add(0, 0, 0.5D);
                var result = crouchClick(player, helper, nullStack, target, hit);
                String name = terminal ? "ME Terminal" : "ME Interface";
                helper.assertFalse(level.getBlockState(target.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                        "Crouch-click on the " + name + " must not place cobblestone (result " + result + ")");
                var after = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
                helper.assertTrue(after.getStackInSlot(0).getCount() != 19,
                        "Crouch-click on the " + name + " must not use one cobblestone as a placement (result " + result + ")");
            }
            helper.succeed();
        });
    }

    /** A full network: controller, drive with a 1k cell, cable and terminal. Crouch-click on the terminal stores 19 and keeps 1. */
    public static void crouch_click_on_a_controller_network_terminal_stores_the_items(GameTestHelper helper) {
        if (!ae2TerminalsPresent()) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 4.5D)));
        var cell = new net.minecraft.core.BlockPos(2, 1, 2);
        var controller = cell.east();
        var drive = controller.east();
        var cable = cell.west();
        for (var pos : new net.minecraft.core.BlockPos[]{cell, controller, drive, cable}) {
            helper.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.STONE);
            helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
            helper.setBlock(pos.above(), net.minecraft.world.level.block.Blocks.AIR);
            helper.setBlock(pos.south(), net.minecraft.world.level.block.Blocks.AIR);
        }
        String[] items = {"creative_energy_cell", "controller", "drive", "fluix_glass_cable"};
        net.minecraft.core.BlockPos[] spots = {cell, controller, drive, cable};
        for (int i = 0; i < items.length; i++) {
            var floor = helper.absolutePos(spots[i].below());
            placeAe2(player, helper, items[i], floor, net.minecraft.core.Direction.UP,
                    net.minecraft.world.phys.Vec3.atCenterOf(floor).add(0, 0.5D, 0));
        }
        var absCable = helper.absolutePos(cable);
        placeAe2(player, helper, "terminal", absCable, net.minecraft.core.Direction.SOUTH,
                net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.19D));
        var driveHandler = dev.deepdaddyttv.deepnullreforged.capability.LegacyCapabilityBridge.getItemHandler(level, helper.absolutePos(drive), null);
        helper.assertTrue(driveHandler != null, "The drive takes cells");
        ItemStack cellLeft = driveHandler.insertItem(0, new ItemStack(ae2Item("item_storage_cell_1k")), false);
        helper.assertTrue(cellLeft.isEmpty(), "The 1k cell goes into the drive");

        helper.runAfterDelay(100, () -> {
            ItemStack nullStack = nullWithCobblestone(helper, 20);
            var result = crouchClick(player, helper, nullStack, absCable, net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.45D));
            helper.assertFalse(level.getBlockState(absCable.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                    "Crouch-click on the terminal must not place cobblestone (result " + result + ")");
            var after = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
            helper.assertValueEqual(after.getStackInSlot(0).getCount(), 1, "19 cobblestone go into the network, 1 is kept (result " + result + ")");
            helper.succeed();
        });
    }

    /** An ME Chest with a cell takes a crouch-click only while powered; unpowered it refuses and places nothing. */
    public static void crouch_click_on_an_unpowered_me_chest_refuses(GameTestHelper helper) throws ReflectiveOperationException {
        if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.Identifier.parse("ae2:chest"))) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 4.5D)));
        var chest = new net.minecraft.core.BlockPos(2, 1, 2);
        var cell = chest.east();
        for (var pos : new net.minecraft.core.BlockPos[]{chest, cell}) {
            helper.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.STONE);
            helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
            helper.setBlock(pos.south(), net.minecraft.world.level.block.Blocks.AIR);
        }
        var chestFloor = helper.absolutePos(chest.below());
        placeAe2(player, helper, "chest", chestFloor, net.minecraft.core.Direction.UP, net.minecraft.world.phys.Vec3.atCenterOf(chestFloor).add(0, 0.5D, 0));
        var absChest = helper.absolutePos(chest);
        Object chestEntity = level.getBlockEntity(absChest);
        helper.assertTrue(chestEntity != null, "The ME Chest is placed, found " + level.getBlockState(absChest));
        Object internal = chestEntity.getClass().getMethod("getInternalInventory").invoke(chestEntity);
        Object left = internal.getClass().getMethod("insertItem", int.class, ItemStack.class, boolean.class)
                .invoke(internal, 1, new ItemStack(ae2Item("item_storage_cell_1k")), false);
        helper.assertTrue(((ItemStack) left).isEmpty(), "The 1k cell goes into the ME Chest");
        var hit = net.minecraft.world.phys.Vec3.atCenterOf(absChest).add(0, 0, 0.5D);

        helper.runAfterDelay(20, () -> {
            ItemStack unpowered = nullWithCobblestone(helper, 20);
            var result = crouchClick(player, helper, unpowered, absChest, hit);
            helper.assertFalse(level.getBlockState(absChest.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE), "No cobblestone is placed");
            helper.assertValueEqual(new DeepNullInventory(DeepNullTier.IRON, unpowered, level.registryAccess(), null).getStackInSlot(0).getCount(), 20,
                    "An unpowered ME Chest takes nothing (result " + result + ")");

            var cellFloor = helper.absolutePos(cell.below());
            placeAe2(player, helper, "creative_energy_cell", cellFloor, net.minecraft.core.Direction.UP, net.minecraft.world.phys.Vec3.atCenterOf(cellFloor).add(0, 0.5D, 0));
            helper.runAfterDelay(40, () -> {
                ItemStack powered = nullWithCobblestone(helper, 20);
                var poweredResult = crouchClick(player, helper, powered, absChest, hit);
                helper.assertValueEqual(new DeepNullInventory(DeepNullTier.IRON, powered, level.registryAccess(), null).getStackInSlot(0).getCount(), 1,
                        "A powered ME Chest takes 19 and the Null keeps 1 (result " + poweredResult + ")");
                helper.succeed();
            });
        });
    }

    /** A terminal with no power refuses, like AE2 itself: nothing moves and the Null's block isn't placed. */
    public static void crouch_click_on_an_unpowered_terminal_refuses_and_places_nothing(GameTestHelper helper) {
        if (!ae2TerminalsPresent()) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 4.5D)));
        var cable = new net.minecraft.core.BlockPos(2, 1, 2);
        helper.setBlock(cable.below(), net.minecraft.world.level.block.Blocks.STONE);
        helper.setBlock(cable, net.minecraft.world.level.block.Blocks.AIR);
        helper.setBlock(cable.south(), net.minecraft.world.level.block.Blocks.AIR);
        var floor = helper.absolutePos(cable.below());
        placeAe2(player, helper, "fluix_glass_cable", floor, net.minecraft.core.Direction.UP, net.minecraft.world.phys.Vec3.atCenterOf(floor).add(0, 0.5D, 0));
        var absCable = helper.absolutePos(cable);
        placeAe2(player, helper, "terminal", absCable, net.minecraft.core.Direction.SOUTH,
                net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.19D));
        helper.runAfterDelay(20, () -> {
            ItemStack nullStack = nullWithCobblestone(helper, 20);
            var result = crouchClick(player, helper, nullStack, absCable, net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.45D));
            helper.assertFalse(level.getBlockState(absCable.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                    "An unpowered terminal must not get the Null's block placed in front of it (result " + result + ")");
            var after = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
            helper.assertValueEqual(after.getStackInSlot(0).getCount(), 20, "Nothing leaves the Null (result " + result + ")");
            helper.succeed();
        });
    }

    public static void ae2_cables_placed_from_a_null_extend_an_existing_cable(GameTestHelper helper) {
        var cableId = net.minecraft.resources.Identifier.parse("ae2:fluix_glass_cable");
        if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(cableId)) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5D, 4.0D, 4.5D)));
        var cableItem = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(cableId);
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(cableItem, 64));
        inventory.setSelectedSlot(0);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);

        var base = new net.minecraft.core.BlockPos(1, 1, 1);
        helper.setBlock(base, net.minecraft.world.level.block.Blocks.STONE);
        var absoluteBase = helper.absolutePos(base);
        player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absoluteBase).add(0, 0.5D, 0),
                        net.minecraft.core.Direction.UP, absoluteBase, false));
        var first = absoluteBase.above();
        helper.assertTrue(level.getBlockEntity(first) instanceof appeng.api.parts.IPartHost, "The first cable is placed from the Null");

        // Click the side of the placed cable's core: AE2 puts the next cable beside it.
        player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(first).add(0, 0, 0.19D),
                        net.minecraft.core.Direction.SOUTH, first, false));
        helper.assertTrue(level.getBlockEntity(first.south()) instanceof appeng.api.parts.IPartHost, "The second cable goes next to the first");
        var after = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
        helper.assertValueEqual(after.getStackInSlot(0).getCount(), 62, "Two cables came out of the Null");
        helper.succeed();
    }

    public static void storage_bus_facade_reports_extractable_dock_items_without_changing_them(GameTestHelper helper) throws ReflectiveOperationException {
        if (!classPresent("appeng.me.storage.ExternalStorageFacade")) {
            helper.succeed();
            return;
        }
        var pos = new net.minecraft.core.BlockPos(1, 1, 1);
        helper.setBlock(pos, dev.deepdaddyttv.deepnullreforged.registry.ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        var inv = dock.createInventory();
        var items = java.util.List.of(net.minecraft.world.item.Items.IRON_INGOT, net.minecraft.world.item.Items.GOLD_INGOT,
                net.minecraft.world.item.Items.COAL, net.minecraft.world.item.Items.COPPER_INGOT, net.minecraft.world.item.Items.REDSTONE,
                net.minecraft.world.item.Items.DIAMOND, net.minecraft.world.item.Items.QUARTZ, net.minecraft.world.item.Items.LAPIS_LAZULI);
        for (int i = 0; i < items.size(); i++) inv.setStackInSlot(i, new ItemStack(items.get(i), 1024));
        var facadeClass = Class.forName("appeng.me.storage.ExternalStorageFacade");
        var facade = facadeClass.getMethod("ofItemHandler", net.neoforged.neoforge.transfer.ResourceHandler.class)
                .invoke(null, dock.getTransferItemHandler(null));
        facadeClass.getMethod("setExtractableOnly", boolean.class).invoke(facade, true);
        var counterClass = Class.forName("appeng.api.stacks.KeyCounter");
        var list = Class.forName("appeng.api.storage.MEStorage").getMethod("getAvailableStacks", counterClass);
        var counter = counterClass.getConstructor().newInstance();
        list.invoke(facade, counter);
        // Storage buses can pull with Auto-Export off, so the stock is listed either way.
        helper.assertValueEqual((int) counterClass.getMethod("size").invoke(counter), 8, "Auto-Export off: AE2 still sees the stock");
        long[] times = new long[32];
        for (int i = -8; i < times.length; i++) {
            counter = counterClass.getConstructor().newInstance();
            long start = System.nanoTime();
            list.invoke(facade, counter);
            if (i >= 0) times[i] = System.nanoTime() - start;
            helper.assertValueEqual((int) counterClass.getMethod("size").invoke(counter), 8, "All eight resources visible");
        }
        java.util.Arrays.sort(times);
        com.mojang.logging.LogUtils.getLogger().info("DeepNull AE2 available-stack scan (54 slots, 8 occupied, 32 scans): median={} us, p95={} us",
                (times[15] + times[16]) / 2000, times[30] / 1000);
        var storage = Class.forName("appeng.api.storage.MEStorage");
        var keyType = Class.forName("appeng.api.stacks.AEKey");
        var actionType = Class.forName("appeng.api.config.Actionable");
        var sourceType = Class.forName("appeng.api.networking.security.IActionSource");
        var modulate = actionType.getField("MODULATE").get(null);
        var source = sourceType.getMethod("empty").invoke(null);
        var iron = Class.forName("appeng.api.stacks.AEItemKey").getMethod("of", ItemStack.class).invoke(null, new ItemStack(items.getFirst()));
        var extract = storage.getMethod("extract", keyType, long.class, actionType, sourceType);
        var insert = storage.getMethod("insert", keyType, long.class, actionType, sourceType);
        for (int i = 0; i < 100; i++) {
            helper.assertValueEqual(extract.invoke(facade, iron, 16L, modulate, source), 16L, "AE2 took 16 iron");
            helper.assertValueEqual(dock.getTransferItemHandler(null).getAmountAsLong(0), 1007L, "Dock debited exactly 16 (1008 stored, 1 kept, so 1007 shown)");
            helper.assertValueEqual(insert.invoke(facade, iron, 16L, modulate, source), 16L, "AE2 returned all 16 iron");
        }
        var reread = dock.createInventory();
        for (int i = 0; i < items.size(); i++) helper.assertValueEqual(reread.getStackInSlot(i).getCount(), 1024, "An AE2 listing cannot consume stock");
        helper.succeed();
    }

    public static void ae2_item_transfer_pushes_and_refills_only_matching_types(GameTestHelper helper) throws ReflectiveOperationException {
        if (!classPresent("appeng.api.storage.MEStorage")) {
            helper.succeed();
            return;
        }

        Class<?> ae2TransferClass = Class.forName("dev.deepdaddyttv.deepnullreforged.integration.ae2.Ae2TransferCompat");
        Class<?> actionableClass = Class.forName("appeng.api.config.Actionable");
        Class<?> actionSourceClass = Class.forName("appeng.api.networking.security.IActionSource");
        Class<?> meStorageClass = Class.forName("appeng.api.storage.MEStorage");
        Class<?> aeItemKeyClass = Class.forName("appeng.api.stacks.AEItemKey");

        Object actionableModulate = Enum.valueOf((Class<Enum>) actionableClass.asSubclass(Enum.class), "MODULATE");
        Object actionSource = actionSourceClass.getMethod("empty").invoke(null);
        Method aeItemKeyOf = aeItemKeyClass.getMethod("of", ItemStack.class);

        DeepNullInventory pushInventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        pushInventory.setStackInSlot(0, new ItemStack(COBBLESTONE, 8));
        pushInventory.setStackInSlot(1, new ItemStack(DIRT, 5));
        pushInventory.setCustomExtractionMinimum(0, 0);
        pushInventory.setCustomExtractionMinimum(1, 0);

        ReflectiveMeStorage pushStorage = new ReflectiveMeStorage(meStorageClass, actionableClass, actionSourceClass);
        Method moveItemsTo = ae2TransferClass.getMethod("moveItemsToStorage", DeepNullInventory.class, meStorageClass, actionSourceClass);
        helper.assertTrue((Boolean) moveItemsTo.invoke(null, pushInventory, pushStorage.proxy(), actionSource), "AE2 item push should move stored items into ME storage");
        helper.assertValueEqual(pushStorage.amount(aeItemKeyOf.invoke(null, new ItemStack(COBBLESTONE))), 8L, "AE2 storage should receive cobblestone");
        helper.assertValueEqual(pushStorage.amount(aeItemKeyOf.invoke(null, new ItemStack(DIRT))), 5L, "AE2 storage should receive dirt");

        DeepNullInventory refillInventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        refillInventory.setStackInSlot(0, new ItemStack(COBBLESTONE, 1));

        ReflectiveMeStorage refillStorage = new ReflectiveMeStorage(meStorageClass, actionableClass, actionSourceClass);
        refillStorage.put(aeItemKeyOf.invoke(null, new ItemStack(COBBLESTONE)), 6L);
        refillStorage.put(aeItemKeyOf.invoke(null, new ItemStack(STICK)), 9L);

        Method moveItemsFrom = ae2TransferClass.getMethod("moveItemsFromStorage", DeepNullInventory.class, meStorageClass, actionSourceClass);
        helper.assertTrue((Boolean) moveItemsFrom.invoke(null, refillInventory, refillStorage.proxy(), actionSource), "AE2 refill should pull matching stored items");
        helper.assertValueEqual(refillInventory.getStackInSlot(0).getCount(), 7, "Matching stored items should be refilled from AE2");
        helper.assertTrue(refillInventory.getStackInSlot(1).isEmpty(), "Non-matching AE2 items should not create new DeepNull stacks");
        helper.assertValueEqual(refillStorage.amount(aeItemKeyOf.invoke(null, new ItemStack(STICK))), 9L, "Non-matching AE2 items should remain in storage");

        refillInventory.setVoidLimit(0, 10);
        refillStorage.put(aeItemKeyOf.invoke(null, new ItemStack(COBBLESTONE)), 6L);
        moveItemsFrom.invoke(null, refillInventory, refillStorage.proxy(), actionSource);
        helper.assertValueEqual(refillInventory.getStackInSlot(0).getCount(), 10, "A refill stops at the slot's void limit");
        helper.assertValueEqual(refillStorage.amount(aeItemKeyOf.invoke(null, new ItemStack(COBBLESTONE))), 3L, "and leaves the rest in the network");
        helper.succeed();
    }

    public static void ae2_fluid_transfer_pushes_and_refills_only_matching_types(GameTestHelper helper) throws ReflectiveOperationException {
        if (!classPresent("appeng.api.storage.MEStorage")) {
            helper.succeed();
            return;
        }

        Class<?> ae2TransferClass = Class.forName("dev.deepdaddyttv.deepnullreforged.integration.ae2.Ae2TransferCompat");
        Class<?> actionableClass = Class.forName("appeng.api.config.Actionable");
        Class<?> actionSourceClass = Class.forName("appeng.api.networking.security.IActionSource");
        Class<?> meStorageClass = Class.forName("appeng.api.storage.MEStorage");
        Class<?> aeFluidKeyClass = Class.forName("appeng.api.stacks.AEFluidKey");

        Object actionSource = actionSourceClass.getMethod("empty").invoke(null);
        Method aeFluidKeyOf = aeFluidKeyClass.getMethod("of", FluidStack.class);

        DeepNullInventory pushInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        pushInventory.fillFluid(new FluidStack(Fluids.WATER, FluidInstance.BUCKET_VOLUME * 2), false);
        pushInventory.fillFluid(new FluidStack(Fluids.LAVA, FluidInstance.BUCKET_VOLUME), false);

        ReflectiveMeStorage pushStorage = new ReflectiveMeStorage(meStorageClass, actionableClass, actionSourceClass);
        Method moveFluidsTo = ae2TransferClass.getMethod("moveFluidsToStorage", DeepNullInventory.class, meStorageClass, actionSourceClass);
        helper.assertTrue((Boolean) moveFluidsTo.invoke(null, pushInventory, pushStorage.proxy(), actionSource), "AE2 fluid push should move stored fluids into ME storage");
        helper.assertValueEqual(pushStorage.amount(aeFluidKeyOf.invoke(null, new FluidStack(Fluids.WATER, FluidInstance.BUCKET_VOLUME))), (long) FluidInstance.BUCKET_VOLUME * 2, "AE2 storage should receive water");
        helper.assertValueEqual(pushStorage.amount(aeFluidKeyOf.invoke(null, new FluidStack(Fluids.LAVA, FluidInstance.BUCKET_VOLUME))), (long) FluidInstance.BUCKET_VOLUME, "AE2 storage should receive lava");

        DeepNullInventory refillInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        refillInventory.fillFluid(new FluidStack(Fluids.WATER, FluidInstance.BUCKET_VOLUME), false);

        ReflectiveMeStorage refillStorage = new ReflectiveMeStorage(meStorageClass, actionableClass, actionSourceClass);
        refillStorage.put(aeFluidKeyOf.invoke(null, new FluidStack(Fluids.WATER, FluidInstance.BUCKET_VOLUME)), FluidInstance.BUCKET_VOLUME * 3L);
        refillStorage.put(aeFluidKeyOf.invoke(null, new FluidStack(Fluids.LAVA, FluidInstance.BUCKET_VOLUME)), FluidInstance.BUCKET_VOLUME * 4L);

        Method moveFluidsFrom = ae2TransferClass.getMethod("moveFluidsFromStorage", DeepNullInventory.class, meStorageClass, actionSourceClass);
        helper.assertTrue((Boolean) moveFluidsFrom.invoke(null, refillInventory, refillStorage.proxy(), actionSource), "AE2 refill should pull matching stored fluids");
        helper.assertValueEqual(refillInventory.getFluidInSlot(0).getAmount(), FluidInstance.BUCKET_VOLUME * 4, "Matching stored fluids should be refilled from AE2");
        helper.assertValueEqual(refillStorage.amount(aeFluidKeyOf.invoke(null, new FluidStack(Fluids.LAVA, FluidInstance.BUCKET_VOLUME))), FluidInstance.BUCKET_VOLUME * 4L, "Non-matching AE2 fluids should remain in storage");
        helper.succeed();
    }

    /** What the filter blocks has to stay in the network: taking it out with nowhere to put it would destroy it. */
    public static void refill_leaves_what_the_filter_blocks_in_the_ae2_network(GameTestHelper helper) throws ReflectiveOperationException {
        if (!classPresent("appeng.api.storage.MEStorage")) {
            helper.succeed();
            return;
        }
        Class<?> compat = Class.forName("dev.deepdaddyttv.deepnullreforged.integration.ae2.Ae2TransferCompat");
        Class<?> sourceClass = Class.forName("appeng.api.networking.security.IActionSource");
        Class<?> storageClass = Class.forName("appeng.api.storage.MEStorage");
        Object source = sourceClass.getMethod("empty").invoke(null);
        ReflectiveMeStorage storage = new ReflectiveMeStorage(storageClass, Class.forName("appeng.api.config.Actionable"), sourceClass);

        DeepNullInventory items = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
        items.setStackInSlot(0, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 1));
        items.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
        items.setFilterEntry(FilterList.BLOCKED, 0, FilterEntry.of(new ItemStack(net.minecraft.world.item.Items.COBBLESTONE)));
        Object cobblestone = Class.forName("appeng.api.stacks.AEItemKey").getMethod("of", ItemStack.class).invoke(null, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE));
        storage.put(cobblestone, 6L);
        compat.getMethod("moveItemsFromStorage", DeepNullInventory.class, storageClass, sourceClass).invoke(null, items, storage.proxy(), source);
        helper.assertValueEqual(items.getStackInSlot(0).getCount(), 1, "The blocked item is not refilled");
        helper.assertValueEqual(storage.amount(cobblestone), 6L, "and stays in the network");

        DeepNullInventory fluids = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.IRON);
        fluids.fillFluid(new FluidStack(Fluids.WATER, FluidInstance.BUCKET_VOLUME), false);
        fluids.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
        fluids.setFilterEntry(FilterList.BLOCKED, 0, FilterEntry.of(new FluidStack(Fluids.WATER, 1)));
        Object water = Class.forName("appeng.api.stacks.AEFluidKey").getMethod("of", FluidStack.class).invoke(null, new FluidStack(Fluids.WATER, 1));
        storage.put(water, 6000L);
        compat.getMethod("moveFluidsFromStorage", DeepNullInventory.class, storageClass, sourceClass).invoke(null, fluids, storage.proxy(), source);
        helper.assertValueEqual(fluids.getFluidInSlot(0).getAmount(), FluidInstance.BUCKET_VOLUME, "The blocked fluid is not refilled");
        helper.assertValueEqual(storage.amount(water), 6000L, "and stays in the network");
        helper.succeed();
    }

    private static boolean classPresent(String className) {
        try {
            Class.forName(className, false, Ae2RegressionGameTests.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError exception) {
            return false;
        }
    }

    private static final class ReflectiveMeStorage implements InvocationHandler {
        private final Map<Object, Long> contents = new HashMap<>();
        private final Object actionableModulate;
        private final Object proxy;

        private ReflectiveMeStorage(Class<?> meStorageClass, Class<?> actionableClass, Class<?> actionSourceClass) {
            this.actionableModulate = Enum.valueOf((Class<Enum>) actionableClass.asSubclass(Enum.class), "MODULATE");
            this.proxy = Proxy.newProxyInstance(meStorageClass.getClassLoader(), new Class<?>[]{meStorageClass}, this);
        }

        private Object proxy() {
            return proxy;
        }

        private long amount(Object key) {
            return contents.getOrDefault(key, 0L);
        }

        private void put(Object key, long amount) {
            contents.put(key, amount);
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            return switch (method.getName()) {
                case "insert" -> insert(args[0], ((Number) args[1]).longValue(), args[2]);
                case "extract" -> extract(args[0], ((Number) args[1]).longValue(), args[2]);
                case "getDescription" -> Component.literal("Fake ME Storage");
                default -> throw new UnsupportedOperationException("Unsupported reflective AE2 storage method: " + method.getName());
            };
        }

        private long insert(Object key, long amount, Object actionMode) {
            if (amount <= 0L) {
                return 0L;
            }
            if (actionableModulate.equals(actionMode)) {
                contents.merge(key, amount, Long::sum);
            }
            return amount;
        }

        private long extract(Object key, long amount, Object actionMode) {
            long available = contents.getOrDefault(key, 0L);
            long extracted = Math.min(amount, available);
            if (actionableModulate.equals(actionMode) && extracted > 0L) {
                long remaining = available - extracted;
                if (remaining <= 0L) {
                    contents.remove(key);
                } else {
                    contents.put(key, remaining);
                }
            }
            return extracted;
        }
    }
}
