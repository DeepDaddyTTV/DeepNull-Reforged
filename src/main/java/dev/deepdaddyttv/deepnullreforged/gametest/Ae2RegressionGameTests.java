package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.compat.GameTestAsserts;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static net.minecraft.world.item.Items.COBBLESTONE;
import static net.minecraft.world.item.Items.DIRT;
import static net.minecraft.world.item.Items.STICK;

@GameTestHolder(DeepNullReforged.MODID)
@PrefixGameTestTemplate(false)
public final class Ae2RegressionGameTests {
    private Ae2RegressionGameTests() {
    }

    private static boolean isAe2Block(net.minecraft.world.level.block.state.BlockState state) {
        var id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && id.getNamespace().equals("ae2");
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void shift_right_click_on_an_ae2_cable_places_the_nulls_block(GameTestHelper helper) {
        var cableItem = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("ae2", "fluix_glass_cable"));
        if (cableItem == null || cableItem == net.minecraft.world.item.Items.AIR) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5D, 4.0D, 4.5D)));
        var base = new net.minecraft.core.BlockPos(1, 1, 1);
        helper.setBlock(base, net.minecraft.world.level.block.Blocks.STONE);
        helper.setBlock(base.above(), net.minecraft.world.level.block.Blocks.AIR);
        helper.setBlock(base.above().south(), net.minecraft.world.level.block.Blocks.AIR);
        var absoluteBase = helper.absolutePos(base);
        ItemStack cable = new ItemStack(cableItem);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, cable);
        cable.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absoluteBase).add(0, 0.5D, 0),
                        net.minecraft.core.Direction.UP, absoluteBase, false)));
        var absoluteCable = absoluteBase.above();
        GameTestAsserts.assertTrue(helper, isAe2Block(level.getBlockState(absoluteCable)), "The AE2 cable is placed");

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
        GameTestAsserts.assertTrue(helper, level.getBlockState(absoluteCable.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                "Shift-right-click on the cable places cobblestone next to it (result " + result + ")");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void ae2_cables_placed_from_a_null_extend_an_existing_cable(GameTestHelper helper) {
        var cableItem = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("ae2", "fluix_glass_cable"));
        if (cableItem == null || cableItem == net.minecraft.world.item.Items.AIR) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5D, 4.0D, 4.5D)));
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(cableItem, 64));
        inventory.setSelectedSlot(0);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);

        var base = new net.minecraft.core.BlockPos(1, 1, 1);
        helper.setBlock(base, net.minecraft.world.level.block.Blocks.STONE);
        helper.setBlock(base.above(), net.minecraft.world.level.block.Blocks.AIR);
        helper.setBlock(base.above().south(), net.minecraft.world.level.block.Blocks.AIR);
        var absoluteBase = helper.absolutePos(base);
        player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absoluteBase).add(0, 0.5D, 0),
                        net.minecraft.core.Direction.UP, absoluteBase, false));
        var first = absoluteBase.above();
        GameTestAsserts.assertTrue(helper, isAe2Block(level.getBlockState(first)), "The first cable is placed from the Null");

        // Click the side of the placed cable's core: AE2 puts the next cable beside it.
        player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(first).add(0, 0, 0.19D),
                        net.minecraft.core.Direction.SOUTH, first, false));
        GameTestAsserts.assertTrue(helper, isAe2Block(level.getBlockState(first.south())), "The second cable goes next to the first");
        var after = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(0).getCount(), 62, "Two cables came out of the Null");
        helper.succeed();
    }

    private static net.minecraft.world.item.Item ae2Item(String path) {
        return net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("ae2", path));
    }

    private static void useItemOn(net.minecraft.server.level.ServerPlayer player, GameTestHelper helper, ItemStack stack,
                                  net.minecraft.core.BlockPos absolute, net.minecraft.core.Direction face, net.minecraft.world.phys.Vec3 hit) {
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(hit, face, absolute, false));
    }

    /** Crouch-right-click with a Null on a powered ME Terminal or ME Interface moves items; it never places a block. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void crouch_click_on_a_powered_terminal_or_interface_does_not_place_the_block(GameTestHelper helper) {
        if (!net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(new net.minecraft.resources.ResourceLocation("ae2", "terminal"))) {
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
        useItemOn(player, helper, new ItemStack(ae2Item("creative_energy_cell")), absCell.below(), net.minecraft.core.Direction.UP,
                net.minecraft.world.phys.Vec3.atCenterOf(absCell.below()).add(0, 0.5D, 0));
        useItemOn(player, helper, new ItemStack(ae2Item("interface")), absCell, net.minecraft.core.Direction.EAST,
                net.minecraft.world.phys.Vec3.atCenterOf(absCell).add(0.5D, 0, 0));
        useItemOn(player, helper, new ItemStack(ae2Item("fluix_glass_cable")), absCell, net.minecraft.core.Direction.WEST,
                net.minecraft.world.phys.Vec3.atCenterOf(absCell).add(-0.5D, 0, 0));
        var absCable = helper.absolutePos(cablePos);
        useItemOn(player, helper, new ItemStack(ae2Item("terminal")), absCable, net.minecraft.core.Direction.SOUTH,
                net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.19D));
        var absInterface = helper.absolutePos(interfacePos);
        GameTestAsserts.assertTrue(helper, net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(level.getBlockState(absInterface).getBlock()).getPath().equals("interface"),
                "The ME Interface is placed, found " + level.getBlockState(absInterface));

        helper.runAfterDelay(60, () -> {
            for (boolean terminal : new boolean[]{true, false}) {
                ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
                DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
                inventory.setStackInSlot(0, new ItemStack(COBBLESTONE, 20));
                inventory.setSelectedSlot(0);
                player.setShiftKeyDown(true);
                var target = terminal ? absCable : absInterface;
                var hit = terminal
                        ? net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.45D)
                        : net.minecraft.world.phys.Vec3.atCenterOf(absInterface).add(0, 0, 0.5D);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);
                var result = player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(hit, net.minecraft.core.Direction.SOUTH, target, false));
                player.setShiftKeyDown(false);
                String name = terminal ? "ME Terminal" : "ME Interface";
                GameTestAsserts.assertFalse(helper, level.getBlockState(target.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                        "Crouch-click on the " + name + " must not place cobblestone (result " + result + ")");
                var after = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
                GameTestAsserts.assertTrue(helper, after.getStackInSlot(0).getCount() != 19,
                        "Crouch-click on the " + name + " must not use one cobblestone as a placement (result " + result + ")");
            }
            helper.succeed();
        });
    }

    /** A terminal with no power refuses, like AE2 itself: nothing moves and the Null's block isn't placed. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void crouch_click_on_an_unpowered_terminal_refuses_and_places_nothing(GameTestHelper helper) {
        if (!net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(new net.minecraft.resources.ResourceLocation("ae2", "terminal"))) {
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
        useItemOn(player, helper, new ItemStack(ae2Item("fluix_glass_cable")), floor, net.minecraft.core.Direction.UP,
                net.minecraft.world.phys.Vec3.atCenterOf(floor).add(0, 0.5D, 0));
        var absCable = helper.absolutePos(cable);
        useItemOn(player, helper, new ItemStack(ae2Item("terminal")), absCable, net.minecraft.core.Direction.SOUTH,
                net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.19D));
        helper.runAfterDelay(20, () -> {
            ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
            DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
            inventory.setStackInSlot(0, new ItemStack(COBBLESTONE, 20));
            inventory.setSelectedSlot(0);
            player.setShiftKeyDown(true);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);
            var result = player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.45D),
                            net.minecraft.core.Direction.SOUTH, absCable, false));
            player.setShiftKeyDown(false);
            GameTestAsserts.assertFalse(helper, level.getBlockState(absCable.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                    "An unpowered terminal must not get the Null's block placed in front of it (result " + result + ")");
            var after = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
            GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(0).getCount(), 20, "Nothing leaves the Null (result " + result + ")");
            helper.succeed();
        });
    }

    /** A full network: controller, drive with a 1k cell, cable and terminal. Crouch-click on the terminal stores 19 and keeps 1. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 300)
    public static void crouch_click_on_a_controller_network_terminal_stores_the_items(GameTestHelper helper) {
        if (!net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(new net.minecraft.resources.ResourceLocation("ae2", "terminal"))) {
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
            useItemOn(player, helper, new ItemStack(ae2Item(items[i])), floor, net.minecraft.core.Direction.UP,
                    net.minecraft.world.phys.Vec3.atCenterOf(floor).add(0, 0.5D, 0));
        }
        var absCable = helper.absolutePos(cable);
        useItemOn(player, helper, new ItemStack(ae2Item("terminal")), absCable, net.minecraft.core.Direction.SOUTH,
                net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.19D));
        var driveHandler = dev.deepdaddyttv.deepnullreforged.compat.Capabilities.block(level, net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, helper.absolutePos(drive), null);
        GameTestAsserts.assertTrue(helper, driveHandler != null, "The drive takes cells");
        ItemStack cellLeft = driveHandler.insertItem(0, new ItemStack(ae2Item("item_storage_cell_1k")), false);
        GameTestAsserts.assertTrue(helper, cellLeft.isEmpty(), "The 1k cell goes into the drive");

        helper.runAfterDelay(100, () -> {
            ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
            DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
            inventory.setStackInSlot(0, new ItemStack(COBBLESTONE, 20));
            inventory.setSelectedSlot(0);
            player.setShiftKeyDown(true);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);
            var result = player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.45D),
                            net.minecraft.core.Direction.SOUTH, absCable, false));
            player.setShiftKeyDown(false);
            GameTestAsserts.assertFalse(helper, level.getBlockState(absCable.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                    "Crouch-click on the terminal must not place cobblestone (result " + result + ")");
            var after = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
            GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(0).getCount(), 1, "19 cobblestone go into the network, 1 is kept (result " + result + ")");
            helper.succeed();
        });
    }

    /** An ME Chest with a cell takes a crouch-click only while powered; unpowered it refuses and places nothing. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void crouch_click_on_an_unpowered_me_chest_refuses(GameTestHelper helper) throws ReflectiveOperationException {
        if (!net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(new net.minecraft.resources.ResourceLocation("ae2", "chest"))) {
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
        useItemOn(player, helper, new ItemStack(ae2Item("chest")), chestFloor, net.minecraft.core.Direction.UP,
                net.minecraft.world.phys.Vec3.atCenterOf(chestFloor).add(0, 0.5D, 0));
        var absChest = helper.absolutePos(chest);
        Object chestEntity = level.getBlockEntity(absChest);
        GameTestAsserts.assertTrue(helper, chestEntity != null, "The ME Chest is placed, found " + level.getBlockState(absChest));
        Object internal = chestEntity.getClass().getMethod("getInternalInventory").invoke(chestEntity);
        Object left = internal.getClass().getMethod("insertItem", int.class, ItemStack.class, boolean.class)
                .invoke(internal, 1, new ItemStack(ae2Item("item_storage_cell_1k")), false);
        GameTestAsserts.assertTrue(helper, ((ItemStack) left).isEmpty(), "The 1k cell goes into the ME Chest");

        helper.runAfterDelay(20, () -> {
            ItemStack nullStack = crouchClickWithCobble(player, level, absChest);
            GameTestAsserts.assertFalse(helper, level.getBlockState(absChest.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE), "No cobblestone is placed");
            GameTestAsserts.assertValueEqual(helper, new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null).getStackInSlot(0).getCount(), 20,
                    "An unpowered ME Chest takes nothing");

            var cellFloor = helper.absolutePos(cell.below());
            useItemOn(player, helper, new ItemStack(ae2Item("creative_energy_cell")), cellFloor, net.minecraft.core.Direction.UP,
                    net.minecraft.world.phys.Vec3.atCenterOf(cellFloor).add(0, 0.5D, 0));
            helper.runAfterDelay(40, () -> {
                ItemStack powered = crouchClickWithCobble(player, level, absChest);
                GameTestAsserts.assertValueEqual(helper, new DeepNullInventory(DeepNullTier.IRON, powered, level.registryAccess(), null).getStackInSlot(0).getCount(), 1,
                        "A powered ME Chest takes 19 and the Null keeps 1");
                helper.succeed();
            });
        });
    }

    private static ItemStack crouchClickWithCobble(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos target) {
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(COBBLESTONE, 20));
        inventory.setSelectedSlot(0);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);
        player.setShiftKeyDown(true);
        player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(target).add(0, 0, 0.5D),
                        net.minecraft.core.Direction.SOUTH, target, false));
        player.setShiftKeyDown(false);
        return nullStack;
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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
        GameTestAsserts.assertTrue(helper, (Boolean) moveItemsTo.invoke(null, pushInventory, pushStorage.proxy(), actionSource), "AE2 item push should move stored items into ME storage");
        GameTestAsserts.assertValueEqual(helper, pushStorage.amount(aeItemKeyOf.invoke(null, new ItemStack(COBBLESTONE))), 8L, "AE2 storage should receive cobblestone");
        GameTestAsserts.assertValueEqual(helper, pushStorage.amount(aeItemKeyOf.invoke(null, new ItemStack(DIRT))), 5L, "AE2 storage should receive dirt");

        DeepNullInventory refillInventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        refillInventory.setStackInSlot(0, new ItemStack(COBBLESTONE, 1));

        ReflectiveMeStorage refillStorage = new ReflectiveMeStorage(meStorageClass, actionableClass, actionSourceClass);
        refillStorage.put(aeItemKeyOf.invoke(null, new ItemStack(COBBLESTONE)), 6L);
        refillStorage.put(aeItemKeyOf.invoke(null, new ItemStack(STICK)), 9L);

        Method moveItemsFrom = ae2TransferClass.getMethod("moveItemsFromStorage", DeepNullInventory.class, meStorageClass, actionSourceClass);
        GameTestAsserts.assertTrue(helper, (Boolean) moveItemsFrom.invoke(null, refillInventory, refillStorage.proxy(), actionSource), "AE2 refill should pull matching stored items");
        GameTestAsserts.assertValueEqual(helper, refillInventory.getStackInSlot(0).getCount(), 7, "Matching stored items should be refilled from AE2");
        GameTestAsserts.assertTrue(helper, refillInventory.getStackInSlot(1).isEmpty(), "Non-matching AE2 items should not create new DeepNull stacks");
        GameTestAsserts.assertValueEqual(helper, refillStorage.amount(aeItemKeyOf.invoke(null, new ItemStack(STICK))), 9L, "Non-matching AE2 items should remain in storage");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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
        pushInventory.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME * 2), false);
        pushInventory.fillFluid(new FluidStack(Fluids.LAVA, FluidType.BUCKET_VOLUME), false);

        ReflectiveMeStorage pushStorage = new ReflectiveMeStorage(meStorageClass, actionableClass, actionSourceClass);
        Method moveFluidsTo = ae2TransferClass.getMethod("moveFluidsToStorage", DeepNullInventory.class, meStorageClass, actionSourceClass);
        GameTestAsserts.assertTrue(helper, (Boolean) moveFluidsTo.invoke(null, pushInventory, pushStorage.proxy(), actionSource), "AE2 fluid push should move stored fluids into ME storage");
        GameTestAsserts.assertValueEqual(helper, pushStorage.amount(aeFluidKeyOf.invoke(null, new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME))), (long) FluidType.BUCKET_VOLUME * 2, "AE2 storage should receive water");
        GameTestAsserts.assertValueEqual(helper, pushStorage.amount(aeFluidKeyOf.invoke(null, new FluidStack(Fluids.LAVA, FluidType.BUCKET_VOLUME))), (long) FluidType.BUCKET_VOLUME, "AE2 storage should receive lava");

        DeepNullInventory refillInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        refillInventory.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);

        ReflectiveMeStorage refillStorage = new ReflectiveMeStorage(meStorageClass, actionableClass, actionSourceClass);
        refillStorage.put(aeFluidKeyOf.invoke(null, new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME)), FluidType.BUCKET_VOLUME * 3L);
        refillStorage.put(aeFluidKeyOf.invoke(null, new FluidStack(Fluids.LAVA, FluidType.BUCKET_VOLUME)), FluidType.BUCKET_VOLUME * 4L);

        Method moveFluidsFrom = ae2TransferClass.getMethod("moveFluidsFromStorage", DeepNullInventory.class, meStorageClass, actionSourceClass);
        GameTestAsserts.assertTrue(helper, (Boolean) moveFluidsFrom.invoke(null, refillInventory, refillStorage.proxy(), actionSource), "AE2 refill should pull matching stored fluids");
        GameTestAsserts.assertValueEqual(helper, refillInventory.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME * 4, "Matching stored fluids should be refilled from AE2");
        GameTestAsserts.assertValueEqual(helper, refillStorage.amount(aeFluidKeyOf.invoke(null, new FluidStack(Fluids.LAVA, FluidType.BUCKET_VOLUME))), FluidType.BUCKET_VOLUME * 4L, "Non-matching AE2 fluids should remain in storage");
        helper.succeed();
    }

    /** What the Null refuses has to stay in the network: taking it out with nowhere to put it would destroy it. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void refill_leaves_what_the_null_refuses_in_the_ae2_network(GameTestHelper helper) throws ReflectiveOperationException {
        if (!classPresent("appeng.api.storage.MEStorage")) {
            helper.succeed();
            return;
        }
        Class<?> compat = Class.forName("dev.deepdaddyttv.deepnullreforged.integration.ae2.Ae2TransferCompat");
        Class<?> storageClass = Class.forName("appeng.api.storage.MEStorage");
        Class<?> sourceClass = Class.forName("appeng.api.networking.security.IActionSource");
        Object source = sourceClass.getMethod("empty").invoke(null);
        ReflectiveMeStorage storage = new ReflectiveMeStorage(storageClass, Class.forName("appeng.api.config.Actionable"), sourceClass);
        Object cobblestone = Class.forName("appeng.api.stacks.AEItemKey").getMethod("of", ItemStack.class).invoke(null, new ItemStack(COBBLESTONE));
        Object water = Class.forName("appeng.api.stacks.AEFluidKey").getMethod("of", FluidStack.class).invoke(null, new FluidStack(Fluids.WATER, 1));
        Method refillItems = compat.getMethod("moveItemsFromStorage", DeepNullInventory.class, storageClass, sourceClass);
        Method refillFluids = compat.getMethod("moveFluidsFromStorage", DeepNullInventory.class, storageClass, sourceClass);

        DeepNullInventory filtered = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
        filtered.setStackInSlot(0, new ItemStack(COBBLESTONE, 1));
        filtered.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
        filtered.setFilterMode(DeepNullFilterMode.BLACKLIST);
        filtered.setFilterStack(0, new ItemStack(COBBLESTONE));
        storage.put(cobblestone, 6L);
        GameTestAsserts.assertFalse(helper, (Boolean) refillItems.invoke(null, filtered, storage.proxy(), source), "A blocked item is not refilled");
        GameTestAsserts.assertValueEqual(helper, filtered.getStackInSlot(0).getCount(), 1, "The Null still holds one cobblestone");
        GameTestAsserts.assertValueEqual(helper, storage.amount(cobblestone), 6L, "The blocked cobblestone stays in the network");

        DeepNullInventory chemical = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.IRON);
        chemical.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        chemical.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
        storage.put(water, 6000L);
        GameTestAsserts.assertFalse(helper, (Boolean) refillFluids.invoke(null, chemical, storage.proxy(), source), "A Null with a Chemical Upgrade takes no fluids");
        GameTestAsserts.assertValueEqual(helper, chemical.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "The tank still holds one bucket");
        GameTestAsserts.assertValueEqual(helper, storage.amount(water), 6000L, "The refused water stays in the network");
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
