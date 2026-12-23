package dev.deepdaddyttv.deepnullreforged.gametest;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.parts.automation.FabricExternalStorageStrategy;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.compat.Components;
import dev.deepdaddyttv.deepnullreforged.integration.ae2.Ae2TransferCompat;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * AE2 support: shift-use transfer into and out of ME storage, and an AE2 storage bus reading a docked Null. Runs only
 * when AE2 is loaded (-PincludeAe2Runtime=true); otherwise each test passes without checking anything.
 */
public final class Ae2RegressionGameTests {
    public Ae2RegressionGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void shift_transfer_moves_items_into_and_out_of_me_storage(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.items(helper);
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void shift_transfer_moves_fluids_in_whole_millibuckets(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.fluids(helper);
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void storage_bus_reads_and_writes_a_docked_null(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.storageBus(helper);
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void shift_right_click_on_an_ae2_cable_places_the_nulls_block(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.shiftClickOnCable(helper);
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void ae2_cables_placed_from_a_null_extend_an_existing_cable(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.cablesFromNull(helper);
        helper.succeed();
    }

    /** Crouch-right-click with a Null on a powered ME Terminal or ME Interface never places the Null's block. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void crouch_click_on_a_powered_terminal_or_interface_does_not_place_the_block(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.terminalAndInterface(helper);
    }

    /** A full network: controller, drive with a 1k cell, cable and terminal. Crouch-click on the terminal stores 19 and keeps 1. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 300)
    public static void crouch_click_on_a_controller_network_terminal_stores_the_items(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.controllerNetwork(helper);
    }

    /** An ME Chest with a cell takes a crouch-click only while powered; unpowered it refuses and places nothing. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void crouch_click_on_an_unpowered_me_chest_refuses(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.unpoweredChest(helper);
    }

    /** An item the Null's filter blocks stays in the network instead of being taken out and lost. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void refill_leaves_items_the_null_refuses_in_the_network(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.refusedItemRefill(helper);
        helper.succeed();
    }

    /** A fluid the DampNull refuses stays in the network instead of being taken out and lost. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void refill_leaves_fluid_the_null_refuses_in_the_network(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.refusedFluidRefill(helper);
        helper.succeed();
    }

    /** Kept apart so AE2 classes load only when AE2 is installed. */
    private static final class Checks {
        private static net.minecraft.world.item.Item ae2Item(String path) {
            return net.minecraft.core.Registry.ITEM.get(new net.minecraft.resources.ResourceLocation("ae2", path));
        }

        private static void useItemOn(net.minecraft.server.level.ServerPlayer player, GameTestHelper helper, ItemStack stack,
                                      BlockPos absolute, Direction face, net.minecraft.world.phys.Vec3 hit) {
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
            player.gameMode.useItemOn(player, helper.getLevel(), stack, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(hit, face, absolute, false));
        }

        private static ItemStack crouchClickWithCobble(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel level,
                                                       BlockPos target, net.minecraft.world.phys.Vec3 hit) {
            ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
            DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
            inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 20));
            inventory.setSelectedSlot(0);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);
            player.setShiftKeyDown(true);
            player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(hit, Direction.SOUTH, target, false));
            player.setShiftKeyDown(false);
            return nullStack;
        }

        private static int heldCount(net.minecraft.server.level.ServerLevel level, ItemStack nullStack) {
            return new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null).getStackInSlot(0).getCount();
        }

        static void terminalAndInterface(GameTestHelper helper) {
            var level = helper.getLevel();
            var player = DeepNullGameTestSupport.fakePlayer(helper);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 4.5D)));
            var cellPos = new BlockPos(2, 1, 2);
            var interfacePos = cellPos.east();
            var cablePos = cellPos.west();
            for (var pos : new BlockPos[]{cellPos, interfacePos, cablePos, cellPos.above(), interfacePos.above(), cablePos.above(), interfacePos.south(), cablePos.south()}) {
                helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
            }
            helper.setBlock(cellPos.below(), net.minecraft.world.level.block.Blocks.STONE);
            var absCell = helper.absolutePos(cellPos);
            useItemOn(player, helper, new ItemStack(ae2Item("creative_energy_cell")), absCell.below(), Direction.UP,
                    net.minecraft.world.phys.Vec3.atCenterOf(absCell.below()).add(0, 0.5D, 0));
            useItemOn(player, helper, new ItemStack(ae2Item("interface")), absCell, Direction.EAST,
                    net.minecraft.world.phys.Vec3.atCenterOf(absCell).add(0.5D, 0, 0));
            useItemOn(player, helper, new ItemStack(ae2Item("fluix_glass_cable")), absCell, Direction.WEST,
                    net.minecraft.world.phys.Vec3.atCenterOf(absCell).add(-0.5D, 0, 0));
            var absCable = helper.absolutePos(cablePos);
            useItemOn(player, helper, new ItemStack(ae2Item("terminal")), absCable, Direction.SOUTH,
                    net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.19D));
            var absInterface = helper.absolutePos(interfacePos);
            helper.assertTrue(level.getBlockEntity(absInterface) instanceof appeng.blockentity.misc.InterfaceBlockEntity,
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
                    helper.assertTrue(heldCount(level, nullStack) != 19,
                            "Crouch-click on the " + name + " must not use one cobblestone as a placement");
                }
                helper.succeed();
            });
        }

        static void controllerNetwork(GameTestHelper helper) {
            var level = helper.getLevel();
            var player = DeepNullGameTestSupport.fakePlayer(helper);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 4.5D)));
            var cell = new BlockPos(2, 1, 2);
            var controller = cell.east();
            var drive = controller.east();
            var cable = cell.west();
            for (var pos : new BlockPos[]{cell, controller, drive, cable}) {
                helper.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.STONE);
                helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
                helper.setBlock(pos.above(), net.minecraft.world.level.block.Blocks.AIR);
                helper.setBlock(pos.south(), net.minecraft.world.level.block.Blocks.AIR);
            }
            String[] items = {"creative_energy_cell", "controller", "drive", "fluix_glass_cable"};
            BlockPos[] spots = {cell, controller, drive, cable};
            for (int i = 0; i < items.length; i++) {
                var floor = helper.absolutePos(spots[i].below());
                useItemOn(player, helper, new ItemStack(ae2Item(items[i])), floor, Direction.UP,
                        net.minecraft.world.phys.Vec3.atCenterOf(floor).add(0, 0.5D, 0));
            }
            var absCable = helper.absolutePos(cable);
            useItemOn(player, helper, new ItemStack(ae2Item("terminal")), absCable, Direction.SOUTH,
                    net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.19D));
            var driveEntity = level.getBlockEntity(helper.absolutePos(drive));
            helper.assertTrue(driveEntity instanceof appeng.blockentity.storage.DriveBlockEntity, "The drive is placed");
            ItemStack cellLeft = ((appeng.blockentity.storage.DriveBlockEntity) driveEntity).getInternalInventory()
                    .insertItem(0, new ItemStack(ae2Item("item_storage_cell_1k")), false);
            helper.assertTrue(cellLeft.isEmpty(), "The 1k cell goes into the drive");

            helper.runAfterDelay(100, () -> {
                ItemStack nullStack = crouchClickWithCobble(player, level, absCable, net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.45D));
                helper.assertFalse(level.getBlockState(absCable.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                        "Crouch-click on the terminal must not place cobblestone");
                helper.assertValueEqual(heldCount(level, nullStack), 1, "19 cobblestone go into the network, 1 is kept");
                helper.succeed();
            });
        }

        static void unpoweredChest(GameTestHelper helper) {
            var level = helper.getLevel();
            var player = DeepNullGameTestSupport.fakePlayer(helper);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 4.5D)));
            var chest = new BlockPos(2, 1, 2);
            var cell = chest.east();
            for (var pos : new BlockPos[]{chest, cell}) {
                helper.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.STONE);
                helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
                helper.setBlock(pos.south(), net.minecraft.world.level.block.Blocks.AIR);
            }
            var chestFloor = helper.absolutePos(chest.below());
            useItemOn(player, helper, new ItemStack(ae2Item("chest")), chestFloor, Direction.UP,
                    net.minecraft.world.phys.Vec3.atCenterOf(chestFloor).add(0, 0.5D, 0));
            var absChest = helper.absolutePos(chest);
            var chestEntity = level.getBlockEntity(absChest);
            helper.assertTrue(chestEntity instanceof appeng.blockentity.storage.ChestBlockEntity, "The ME Chest is placed, found " + level.getBlockState(absChest));
            ItemStack left = ((appeng.blockentity.storage.ChestBlockEntity) chestEntity).getInternalInventory()
                    .insertItem(1, new ItemStack(ae2Item("item_storage_cell_1k")), false);
            helper.assertTrue(left.isEmpty(), "The 1k cell goes into the ME Chest");
            var chestHit = net.minecraft.world.phys.Vec3.atCenterOf(absChest).add(0, 0, 0.5D);

            helper.runAfterDelay(20, () -> {
                ItemStack nullStack = crouchClickWithCobble(player, level, absChest, chestHit);
                helper.assertFalse(level.getBlockState(absChest.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE), "No cobblestone is placed");
                helper.assertValueEqual(heldCount(level, nullStack), 20, "An unpowered ME Chest takes nothing");

                var cellFloor = helper.absolutePos(cell.below());
                useItemOn(player, helper, new ItemStack(ae2Item("creative_energy_cell")), cellFloor, Direction.UP,
                        net.minecraft.world.phys.Vec3.atCenterOf(cellFloor).add(0, 0.5D, 0));
                helper.runAfterDelay(40, () -> {
                    ItemStack powered = crouchClickWithCobble(player, level, absChest, chestHit);
                    helper.assertValueEqual(heldCount(level, powered), 1, "A powered ME Chest takes 19 and the Null keeps 1");
                    helper.succeed();
                });
            });
        }
        static void items(GameTestHelper helper) {
            DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
            inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
            MemoryStorage storage = new MemoryStorage();
            IActionSource source = IActionSource.empty();

            helper.assertTrue(Ae2TransferCompat.moveItemsToStorage(inventory, storage, source), "Items move into ME storage");
            AEItemKey cobble = AEItemKey.of(Items.COBBLESTONE);
            long inMe = storage.stacks.get(cobble);
            int left = inventory.getStackInSlot(0).getCount();
            helper.assertTrue(inMe > 0, "ME storage received cobblestone");
            helper.assertValueEqual(inMe + left, 40L, "No items are lost or duplicated on the way in");

            storage.stacks.add(cobble, 100);
            helper.assertTrue(Ae2TransferCompat.moveItemsFromStorage(inventory, storage, source), "Stored types refill from ME storage");
            int refilled = inventory.getStackInSlot(0).getCount();
            helper.assertTrue(refilled > left, "The Null slot refilled");
            helper.assertValueEqual(storage.stacks.get(cobble) + refilled, inMe + 100 + left, "Refill keeps the total");
        }

        static void refusedItemRefill(GameTestHelper helper) {
            AEItemKey cobblestone = AEItemKey.of(Items.COBBLESTONE);
            MemoryStorage storage = new MemoryStorage();
            storage.stacks.add(cobblestone, 6L);
            DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
            inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 1));
            inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
            inventory.setFilterMode(DeepNullFilterMode.BLACKLIST);
            inventory.setFilterStack(0, new ItemStack(Items.COBBLESTONE));
            boolean moved = Ae2TransferCompat.moveItemsFromStorage(inventory, storage, IActionSource.empty());
            helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 1, "Blocked cobblestone is not refilled");
            helper.assertValueEqual(storage.stacks.get(cobblestone), 6L, "Blocked cobblestone stays in the network");
            helper.assertFalse(moved, "A blocked item doesn't count as moved");
        }

        static void refusedFluidRefill(GameTestHelper helper) {
            AEFluidKey water = AEFluidKey.of(Fluids.WATER);
            MemoryStorage storage = new MemoryStorage();
            storage.stacks.add(water, 6000L * 81L);
            // A Null set to hold gas takes no more water into the tank that still has some.
            DeepNullInventory inventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.IRON);
            inventory.fillFluid(0, new FluidStack(Fluids.WATER, 1000), false);
            inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
            helper.assertFalse(inventory.acceptsNormalFluids(), "The Gas Upgrade turns fluids off");
            boolean moved = Ae2TransferCompat.moveFluidsFromStorage(inventory, storage, IActionSource.empty());
            helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), 1000, "Refused water is not refilled");
            helper.assertValueEqual(storage.stacks.get(water), 6000L * 81L, "Refused water stays in the network");
            helper.assertFalse(moved, "A refused fluid doesn't count as moved");
        }

        static void fluids(GameTestHelper helper) {
            DeepNullInventory inventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.IRON);
            inventory.fillFluid(0, new FluidStack(Fluids.WATER, 1500), false);
            MemoryStorage storage = new MemoryStorage();
            IActionSource source = IActionSource.empty();
            AEFluidKey water = AEFluidKey.of(Fluids.WATER);

            helper.assertTrue(Ae2TransferCompat.moveFluidsToStorage(inventory, storage, source), "Fluid moves into ME storage");
            long droplets = storage.stacks.get(water);
            int leftMb = inventory.getFluidInSlot(0).getAmount();
            helper.assertValueEqual(droplets % 81L, 0L, "ME storage gets whole millibuckets (81 droplets each)");
            helper.assertValueEqual(droplets / 81L + leftMb, 1500L, "No fluid is lost or duplicated on the way in");

            storage.stacks.add(water, 81L * 250 + 40);
            if (inventory.getFluidInSlot(0).isEmpty()) {
                inventory.fillFluid(0, new FluidStack(Fluids.WATER, 1), false);
                storage.stacks.remove(water, 81L);
            }
            int before = inventory.getFluidInSlot(0).getAmount();
            long meBefore = storage.stacks.get(water);
            helper.assertTrue(Ae2TransferCompat.moveFluidsFromStorage(inventory, storage, source), "Stored fluid refills from ME storage");
            int gained = inventory.getFluidInSlot(0).getAmount() - before;
            helper.assertValueEqual(meBefore - storage.stacks.get(water), gained * 81L, "Refill takes exactly what the Null gained");
            helper.assertTrue(storage.stacks.get(water) % 81L == 40L, "Leftover partial millibuckets stay in ME storage");
        }

        private static final net.minecraft.resources.ResourceLocation CABLE_ID = new net.minecraft.resources.ResourceLocation("ae2", "fluix_glass_cable");

        static void shiftClickOnCable(GameTestHelper helper) {
            var cableItem = net.minecraft.core.Registry.ITEM.getOptional(CABLE_ID);
            helper.assertTrue(cableItem.isPresent(), "AE2 has a fluix glass cable");
            var level = helper.getLevel();
            var player = DeepNullGameTestSupport.fakePlayer(helper);
            player.getInventory().clearContent();
            player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5D, 4.0D, 4.5D)));
            var base = new BlockPos(1, 1, 1);
            helper.setBlock(base, net.minecraft.world.level.block.Blocks.STONE);
            var absoluteBase = helper.absolutePos(base);
            ItemStack cable = new ItemStack(cableItem.get());
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, cable);
            cable.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absoluteBase).add(0, 0.5D, 0),
                            Direction.UP, absoluteBase, false)));
            var absoluteCable = absoluteBase.above();
            helper.assertTrue(net.minecraft.core.Registry.BLOCK.getKey(level.getBlockState(absoluteCable).getBlock()).getNamespace().equals("ae2"),
                    "The AE2 cable is placed");

            ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
            DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
            inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
            inventory.setSelectedSlot(0);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);
            player.setShiftKeyDown(true);
            // Click the side of the cable's core, as a player aiming at the cable does, through the server's click path.
            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absoluteCable).add(0, 0, 0.19D),
                    Direction.SOUTH, absoluteCable, false);
            var result = player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
            player.setShiftKeyDown(false);
            helper.assertTrue(level.getBlockState(absoluteCable.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                    "Shift-right-click on the cable places cobblestone next to it (result " + result + ")");
        }

        static void cablesFromNull(GameTestHelper helper) {
            var cableItem = net.minecraft.core.Registry.ITEM.getOptional(CABLE_ID);
            helper.assertTrue(cableItem.isPresent(), "AE2 has a fluix glass cable");
            var level = helper.getLevel();
            var player = DeepNullGameTestSupport.fakePlayer(helper);
            player.getInventory().clearContent();
            player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5D, 4.0D, 4.5D)));
            ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
            DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
            inventory.setStackInSlot(0, new ItemStack(cableItem.get(), 64));
            inventory.setSelectedSlot(0);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);

            var base = new BlockPos(1, 1, 1);
            helper.setBlock(base, net.minecraft.world.level.block.Blocks.STONE);
            var absoluteBase = helper.absolutePos(base);
            player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absoluteBase).add(0, 0.5D, 0),
                            Direction.UP, absoluteBase, false));
            var first = absoluteBase.above();
            helper.assertTrue(level.getBlockEntity(first) instanceof appeng.api.parts.IPartHost, "The first cable is placed from the Null");

            // Click the side of the placed cable's core: AE2 puts the next cable beside it.
            player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(first).add(0, 0, 0.19D),
                            Direction.SOUTH, first, false));
            helper.assertTrue(level.getBlockEntity(first.south()) instanceof appeng.api.parts.IPartHost, "The second cable goes next to the first");
            var after = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
            helper.assertValueEqual(after.getStackInSlot(0).getCount(), 62, "Two cables came out of the Null");
        }

        static void storageBus(GameTestHelper helper) {
            BlockPos pos = new BlockPos(1, 1, 1);
            helper.setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get());
            var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
            dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
            dock.createInventory().setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 30));

            // The same wrapper an AE2 storage bus facing the dock's top builds.
            MEStorage bus = FabricExternalStorageStrategy.createItem(helper.getLevel(), helper.absolutePos(pos), Direction.UP)
                    .createWrapper(false, () -> { });
            AEItemKey iron = AEItemKey.of(Items.IRON_INGOT);
            IActionSource source = IActionSource.empty();
            helper.assertValueEqual(bus.getAvailableStacks().get(iron), 29L, "The storage bus sees the docked Null's items minus the one Keep 1 holds");

            helper.assertFalse(dock.isAutoExportEnabled(), "Auto-Export is off");
            helper.assertValueEqual(bus.extract(iron, 12, Actionable.MODULATE, source), 12L, "The storage bus can take items out with Auto-Export off");
            helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 18, "Taking through the bus empties the Null");
            helper.assertValueEqual(bus.insert(iron, 5, Actionable.MODULATE, source), 5L, "The storage bus can put items back");
            helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 23, "Inserting through the bus fills the Null");
        }
    }

    /** A plain in-memory ME storage, standing in for a network. */
    private static final class MemoryStorage implements MEStorage {
        final KeyCounter stacks = new KeyCounter();

        @Override
        public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
            if (mode == Actionable.MODULATE) {
                stacks.add(what, amount);
            }
            return amount;
        }

        @Override
        public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
            long taken = Math.min(amount, stacks.get(what));
            if (mode == Actionable.MODULATE && taken > 0) {
                stacks.remove(what, taken);
            }
            return taken;
        }

        @Override
        public void getAvailableStacks(KeyCounter out) {
            out.addAll(stacks);
        }

        @Override
        public Component getDescription() {
            return Components.literal("Test storage");
        }
    }
}
