package dev.deepdaddyttv.deepnullreforged.gametest;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import dev.deepdaddyttv.deepnullreforged.integration.ae2.Ae2TransferCompat;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Shift-click transfer between a Null and an AE2 ME network. Runs only when AE2 is loaded
 * (-PincludeAe2Runtime=true); otherwise each test passes without checking anything.
 */
public final class Ae2TransferGameTests {
    private static final long DROPLETS_PER_MB = 81L;

    public Ae2TransferGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void items_move_into_and_refill_from_me_storage(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.items(helper);
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void fluids_move_in_whole_millibuckets(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.fluids(helper);
        helper.succeed();
    }

    /** What the Null won't take has to stay in the network, which may not take it back once it is out. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void refill_leaves_what_the_null_refuses_in_the_network(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.refusedRefills(helper);
        helper.succeed();
    }

    private static boolean ae2Has(String path) {
        return ModList.get().isLoaded("ae2")
                && net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(new net.minecraft.resources.ResourceLocation("ae2", path));
    }

    private static net.minecraft.world.item.Item ae2Item(String path) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation("ae2", path));
    }

    private static void useItemOn(net.minecraft.server.level.ServerPlayer player, GameTestHelper helper, ItemStack stack,
                                  net.minecraft.core.BlockPos absolute, net.minecraft.core.Direction face, net.minecraft.world.phys.Vec3 hit) {
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(hit, face, absolute, false));
    }

    private static void placeOnFloor(net.minecraft.server.level.ServerPlayer player, GameTestHelper helper, String item, net.minecraft.core.BlockPos relative) {
        var floor = helper.absolutePos(relative.below());
        useItemOn(player, helper, new ItemStack(ae2Item(item)), floor, net.minecraft.core.Direction.UP,
                net.minecraft.world.phys.Vec3.atCenterOf(floor).add(0, 0.5D, 0));
    }

    private static void clearSpots(GameTestHelper helper, net.minecraft.core.BlockPos... spots) {
        for (var pos : spots) {
            helper.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.STONE);
            helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
            helper.setBlock(pos.above(), net.minecraft.world.level.block.Blocks.AIR);
            helper.setBlock(pos.south(), net.minecraft.world.level.block.Blocks.AIR);
        }
    }

    /** Crouch-right-clicks a Null holding 20 cobblestone on the target's south face; returns the Null. */
    private static ItemStack crouchClickWithCobble(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel level,
                                                   net.minecraft.core.BlockPos target, net.minecraft.world.phys.Vec3 hit) {
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 20));
        inventory.setSelectedSlot(0);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);
        player.setShiftKeyDown(true);
        player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(hit, net.minecraft.core.Direction.SOUTH, target, false));
        player.setShiftKeyDown(false);
        return nullStack;
    }

    private static int cobbleLeft(ItemStack nullStack, net.minecraft.server.level.ServerLevel level) {
        return new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null).getStackInSlot(0).getCount();
    }

    /** Crouch-right-click with a Null on a powered ME Terminal or ME Interface moves items; it never places a block. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void crouch_click_on_a_powered_terminal_or_interface_does_not_place_the_block(GameTestHelper helper) {
        if (!ae2Has("terminal")) {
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
        clearSpots(helper, cellPos, interfacePos, cablePos);
        var absCell = helper.absolutePos(cellPos);
        placeOnFloor(player, helper, "creative_energy_cell", cellPos);
        useItemOn(player, helper, new ItemStack(ae2Item("interface")), absCell, net.minecraft.core.Direction.EAST,
                net.minecraft.world.phys.Vec3.atCenterOf(absCell).add(0.5D, 0, 0));
        useItemOn(player, helper, new ItemStack(ae2Item("fluix_glass_cable")), absCell, net.minecraft.core.Direction.WEST,
                net.minecraft.world.phys.Vec3.atCenterOf(absCell).add(-0.5D, 0, 0));
        var absCable = helper.absolutePos(cablePos);
        useItemOn(player, helper, new ItemStack(ae2Item("terminal")), absCable, net.minecraft.core.Direction.SOUTH,
                net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.19D));
        var absInterface = helper.absolutePos(interfacePos);
        helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(absInterface).getBlock()).getPath().equals("interface"),
                "The ME Interface is placed, found " + level.getBlockState(absInterface));

        helper.runAfterDelay(60, () -> {
            for (boolean terminal : new boolean[]{true, false}) {
                var target = terminal ? absCable : absInterface;
                var hit = terminal
                        ? net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.45D)
                        : net.minecraft.world.phys.Vec3.atCenterOf(absInterface).add(0, 0, 0.5D);
                ItemStack nullStack = crouchClickWithCobble(player, level, target, hit);
                String name = terminal ? "ME Terminal" : "ME Interface";
                helper.assertFalse(level.getBlockState(target.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                        "Crouch-click on the " + name + " must not place cobblestone");
                helper.assertTrue(cobbleLeft(nullStack, level) != 19,
                        "Crouch-click on the " + name + " must not use one cobblestone as a placement");
            }
            helper.succeed();
        });
    }

    /** A terminal on a network with no power refuses: nothing is stored and no block is placed. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void crouch_click_on_an_unpowered_terminal_refuses(GameTestHelper helper) {
        if (!ae2Has("terminal")) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 4.5D)));
        var cablePos = new net.minecraft.core.BlockPos(2, 1, 2);
        clearSpots(helper, cablePos);
        placeOnFloor(player, helper, "fluix_glass_cable", cablePos);
        var absCable = helper.absolutePos(cablePos);
        useItemOn(player, helper, new ItemStack(ae2Item("terminal")), absCable, net.minecraft.core.Direction.SOUTH,
                net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.19D));

        helper.runAfterDelay(40, () -> {
            ItemStack nullStack = crouchClickWithCobble(player, level, absCable, net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.45D));
            helper.assertFalse(level.getBlockState(absCable.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                    "An unpowered terminal must not place cobblestone");
            helper.assertValueEqual(cobbleLeft(nullStack, level), 20, "An unpowered terminal takes nothing");
            helper.succeed();
        });
    }

    /** A full network: controller, drive with a 1k cell, cable and terminal. Crouch-click on the terminal stores 19 and keeps 1. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 300)
    public static void crouch_click_on_a_controller_network_terminal_stores_the_items(GameTestHelper helper) {
        if (!ae2Has("terminal")) {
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
        clearSpots(helper, cell, controller, drive, cable);
        String[] items = {"creative_energy_cell", "controller", "drive", "fluix_glass_cable"};
        net.minecraft.core.BlockPos[] spots = {cell, controller, drive, cable};
        for (int i = 0; i < items.length; i++) {
            placeOnFloor(player, helper, items[i], spots[i]);
        }
        var absCable = helper.absolutePos(cable);
        useItemOn(player, helper, new ItemStack(ae2Item("terminal")), absCable, net.minecraft.core.Direction.SOUTH,
                net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.19D));
        var driveStorage = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, helper.absolutePos(drive), net.minecraft.core.Direction.UP);
        helper.assertTrue(driveStorage != null, "The drive takes cells");
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            long inserted = driveStorage.insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(ae2Item("item_storage_cell_1k")), 1, tx);
            tx.commit();
            helper.assertValueEqual(inserted, 1L, "The 1k cell goes into the drive");
        }

        helper.runAfterDelay(100, () -> {
            ItemStack nullStack = crouchClickWithCobble(player, level, absCable, net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.45D));
            helper.assertFalse(level.getBlockState(absCable.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                    "Crouch-click on the terminal must not place cobblestone");
            helper.assertValueEqual(cobbleLeft(nullStack, level), 1, "19 cobblestone go into the network, 1 is kept");
            helper.succeed();
        });
    }

    /** An ME Chest with a cell takes a crouch-click only while powered; unpowered it refuses and places nothing. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void crouch_click_on_an_unpowered_me_chest_refuses(GameTestHelper helper) throws ReflectiveOperationException {
        if (!ae2Has("chest")) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 4.5D)));
        var chest = new net.minecraft.core.BlockPos(2, 1, 2);
        var cell = chest.east();
        clearSpots(helper, chest, cell);
        placeOnFloor(player, helper, "chest", chest);
        var absChest = helper.absolutePos(chest);
        Object chestEntity = level.getBlockEntity(absChest);
        helper.assertTrue(chestEntity != null, "The ME Chest is placed, found " + level.getBlockState(absChest));
        Object internal = chestEntity.getClass().getMethod("getInternalInventory").invoke(chestEntity);
        Object left = appeng.api.inventories.InternalInventory.class.getMethod("insertItem", int.class, ItemStack.class, boolean.class)
                .invoke(internal, 1, new ItemStack(ae2Item("item_storage_cell_1k")), false);
        helper.assertTrue(((ItemStack) left).isEmpty(), "The 1k cell goes into the ME Chest");
        var hit = net.minecraft.world.phys.Vec3.atCenterOf(absChest).add(0, 0, 0.5D);

        helper.runAfterDelay(20, () -> {
            ItemStack nullStack = crouchClickWithCobble(player, level, absChest, hit);
            helper.assertFalse(level.getBlockState(absChest.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE), "No cobblestone is placed");
            helper.assertValueEqual(cobbleLeft(nullStack, level), 20, "An unpowered ME Chest takes nothing");

            placeOnFloor(player, helper, "creative_energy_cell", cell);
            helper.runAfterDelay(40, () -> {
                ItemStack powered = crouchClickWithCobble(player, level, absChest, hit);
                helper.assertValueEqual(cobbleLeft(powered, level), 1, "A powered ME Chest takes 19 and the Null keeps 1");
                helper.succeed();
            });
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void shift_right_click_on_an_ae2_cable_places_the_nulls_block(GameTestHelper helper) {
        var cableId = new net.minecraft.resources.ResourceLocation("ae2", "fluix_glass_cable");
        if (!ModList.get().isLoaded("ae2") || !net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(cableId)) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5D, 4.0D, 4.5D)));
        var base = new net.minecraft.core.BlockPos(1, 1, 1);
        helper.setBlock(base, net.minecraft.world.level.block.Blocks.STONE);
        var absoluteBase = helper.absolutePos(base);
        ItemStack cable = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(cableId));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, cable);
        cable.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absoluteBase).add(0, 0.5D, 0),
                        net.minecraft.core.Direction.UP, absoluteBase, false)));
        var absoluteCable = absoluteBase.above();
        helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(absoluteCable).getBlock()).getNamespace().equals("ae2"),
                "The AE2 cable is placed");

        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        inventory.setSelectedSlot(0);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);
        player.setShiftKeyDown(true);
        // Click the side of the cable's core, as a player aiming at the cable does.
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absoluteCable).add(0, 0, 0.19D),
                net.minecraft.core.Direction.SOUTH, absoluteCable, false);
        // Through the server's real click handling, including the sneaking rule.
        var result = player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        player.setShiftKeyDown(false);
        helper.assertTrue(level.getBlockState(absoluteCable.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                "Shift-right-click on the cable places cobblestone next to it (result " + result + ")");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void ae2_cables_placed_from_a_null_extend_an_existing_cable(GameTestHelper helper) {
        var cableId = new net.minecraft.resources.ResourceLocation("ae2", "fluix_glass_cable");
        if (!ModList.get().isLoaded("ae2") || !net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(cableId)) {
            helper.succeed();
            return;
        }
        Checks.cables(helper, cableId);
        helper.succeed();
    }

    /** Kept apart so the AE2 classes load only when AE2 is installed. */
    private static final class Checks {
        static void cables(GameTestHelper helper, net.minecraft.resources.ResourceLocation cableId) {
            var level = helper.getLevel();
            var player = DeepNullGameTestSupport.fakePlayer(helper);
            player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5D, 4.0D, 4.5D)));
            var cableItem = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(cableId);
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
        }

        static void items(GameTestHelper helper) {
            DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
            inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
            MapStorage storage = new MapStorage(Long.MAX_VALUE);

            helper.assertTrue(Ae2TransferCompat.moveItemsToStorage(inventory, storage, IActionSource.empty()), "Items should move into ME storage");
            long stored = storage.amount(AEItemKey.of(Items.COBBLESTONE));
            int left = inventory.getStackInSlot(0).getCount();
            helper.assertValueEqual(stored + left, 40L, "Moving items must neither lose nor create cobblestone");
            helper.assertTrue(stored > 0, "Some cobblestone should be in ME storage");

            if (left == 0) {
                // An emptied slot has no item type left to refill; give it one back to refill against.
                inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 1));
                storage.extract(AEItemKey.of(Items.COBBLESTONE), 1, Actionable.MODULATE, IActionSource.empty());
            }
            int before = inventory.getStackInSlot(0).getCount();
            long storedBefore = storage.amount(AEItemKey.of(Items.COBBLESTONE));
            helper.assertTrue(Ae2TransferCompat.refillStoredItemTypes(inventory, storage, IActionSource.empty()), "Stored item types should refill from ME storage");
            helper.assertValueEqual(inventory.getStackInSlot(0).getCount() - before + 0L, storedBefore - storage.amount(AEItemKey.of(Items.COBBLESTONE)), "Refill must take exactly what it adds");
        }

        static void refusedRefills(GameTestHelper helper) {
            AEItemKey cobblestone = AEItemKey.of(Items.COBBLESTONE);
            AEFluidKey water = AEFluidKey.of(Fluids.WATER);
            // One network only gives, like an extract-only storage bus; the other takes everything back.
            for (long capacity : new long[]{0L, Long.MAX_VALUE}) {
                String network = capacity == 0L ? "extract-only network: " : "normal network: ";
                MapStorage storage = new MapStorage(capacity);
                storage.amounts.put(cobblestone, 6L);
                storage.amounts.put(water, 6000L * DROPLETS_PER_MB);

                DeepNullInventory items = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
                items.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 1));
                items.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
                items.setFilterMode(DeepNullFilterMode.BLACKLIST);
                items.setFilterStack(0, new ItemStack(Items.COBBLESTONE));
                boolean moved = Ae2TransferCompat.refillStoredItemTypes(items, storage, IActionSource.empty());
                helper.assertValueEqual(items.getStackInSlot(0).getCount(), 1, network + "blocked cobblestone is not refilled");
                helper.assertValueEqual(storage.amount(cobblestone), 6L, network + "blocked cobblestone stays in the network");
                helper.assertFalse(moved, network + "a blocked item doesn't count as moved");

                // A Null set to hold gas takes no more water into the tank that still has some.
                DeepNullInventory fluids = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.IRON);
                fluids.fillFluid(0, new FluidStack(Fluids.WATER, 1000), false);
                fluids.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
                helper.assertFalse(fluids.acceptsNormalFluids(), "The Gas Upgrade turns fluids off");
                moved = Ae2TransferCompat.refillStoredFluidTypes(fluids, storage, IActionSource.empty());
                helper.assertValueEqual(fluids.getFluidInSlot(0).getAmount(), 1000, network + "refused water is not refilled");
                helper.assertValueEqual(storage.amount(water), 6000L * DROPLETS_PER_MB, network + "refused water stays in the network");
                helper.assertFalse(moved, network + "a refused fluid doesn't count as moved");
            }
        }

        static void fluids(GameTestHelper helper) {
            DeepNullInventory inventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.IRON);
            inventory.fillFluid(0, new FluidStack(Fluids.WATER, 1000), false);
            MapStorage storage = new MapStorage(Long.MAX_VALUE);

            helper.assertTrue(Ae2TransferCompat.moveFluidsToStorage(inventory, storage, IActionSource.empty()), "Water should move into ME storage");
            helper.assertValueEqual(storage.amount(AEFluidKey.of(Fluids.WATER)), 1000L * DROPLETS_PER_MB, "1000 mB is 81000 AE2 droplets");
            helper.assertTrue(inventory.getFluidInSlot(0).isEmpty(), "The tank should be empty after the move");

            // Less than one millibucket in the network: nothing to take, and no droplets lost.
            MapStorage crumbs = new MapStorage(Long.MAX_VALUE);
            crumbs.insert(AEFluidKey.of(Fluids.WATER), 40, Actionable.MODULATE, IActionSource.empty());
            inventory.fillFluid(0, new FluidStack(Fluids.WATER, 1), false);
            Ae2TransferCompat.refillStoredFluidTypes(inventory, crumbs, IActionSource.empty());
            helper.assertValueEqual(crumbs.amount(AEFluidKey.of(Fluids.WATER)), 40L, "Partial millibuckets must stay in the network");

            // A network that only accepts part of a millibucket keeps the Null's fluid untouched.
            MapStorage tight = new MapStorage(40);
            inventory.fillFluid(0, new FluidStack(Fluids.WATER, 9), false);
            int beforeMb = inventory.getFluidInSlot(0).getAmount();
            Ae2TransferCompat.moveFluidsToStorage(inventory, tight, IActionSource.empty());
            helper.assertValueEqual(tight.amount(AEFluidKey.of(Fluids.WATER)), 0L, "No partial millibucket should be inserted");
            helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), beforeMb, "Water must stay in the Null when the network cannot take a whole millibucket");
        }
    }

    /** A plain in-memory ME storage with a per-key capacity. */
    private static final class MapStorage implements MEStorage {
        private final Map<AEKey, Long> amounts = new HashMap<>();
        private final long capacityPerKey;

        MapStorage(long capacityPerKey) {
            this.capacityPerKey = capacityPerKey;
        }

        long amount(AEKey key) {
            return amounts.getOrDefault(key, 0L);
        }

        @Override
        public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
            long accepted = Math.min(amount, capacityPerKey - amount(what));
            if (accepted > 0 && mode == Actionable.MODULATE) {
                amounts.merge(what, accepted, Long::sum);
            }
            return Math.max(accepted, 0);
        }

        @Override
        public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
            long taken = Math.min(amount, amount(what));
            if (taken > 0 && mode == Actionable.MODULATE) {
                amounts.put(what, amount(what) - taken);
            }
            return taken;
        }

        @Override
        public Component getDescription() {
            return Component.literal("Test ME storage");
        }
    }
}
