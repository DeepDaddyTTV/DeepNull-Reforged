package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@PrefixGameTestTemplate(false)
public final class IssueRegressionGameTests {
    private IssueRegressionGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void ctrl_q_drops_one_normal_stack_from_half_million_items(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack stack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.getInventory().setItem(0, stack);
        inventory(helper, stack).setStackInSlot(0, new ItemStack(Items.CLAY, 500_000));
        DeepNullMenu menu = DeepNullMenu.forItem(1, player.getInventory(), 0, DeepNullTier.EMERALD);
        menu.clicked(0, 1, ClickType.THROW, player);
        helper.assertValueEqual(inventory(helper, stack).getStackInSlot(0).getCount(), 499_936,
                "Ctrl+Q must remove exactly one 64-item stack, not the bulk slot");
        menu.clicked(0, 0, ClickType.THROW, player);
        helper.assertValueEqual(inventory(helper, stack).getStackInSlot(0).getCount(), 499_935,
                "Q must remove exactly one item");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void ctrl_q_from_dock_is_bounded_and_respects_item_stack_size(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        DeepNullDockBlockEntity dock = placeDock(helper);
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.ENDER_PEARL, 500_000));
        DeepNullMenu.forDock(1, player.getInventory(), dock).clicked(0, 1, ClickType.THROW, player);
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 499_984,
                "Dock Ctrl+Q must drop one normal 16-item stack");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void mining_dock_with_pickaxe_preserves_stored_null(GameTestHelper helper) {
        checkDockMining(helper, new ItemStack(Items.DIAMOND_PICKAXE), GameType.SURVIVAL, false);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void breaking_dock_without_tool_preserves_stored_null(GameTestHelper helper) {
        checkDockMining(helper, ItemStack.EMPTY, GameType.SURVIVAL, false);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void creative_breaking_dock_preserves_dampnull_contents(GameTestHelper helper) {
        checkDockMining(helper, ItemStack.EMPTY, GameType.CREATIVE, true);
    }

    private static void checkDockMining(GameTestHelper helper, ItemStack tool, GameType mode, boolean damp) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(mode);
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, tool);
        DeepNullDockBlockEntity dock = placeDock(helper);
        ItemStack stored = damp ? DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD)
                : DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        DeepNullInventory original = inventory(helper, stored);
        if (damp) {
            original.fillFluid(0, new FluidStack(Fluids.WATER, 123_000), false);
        } else {
            original.setStackInSlot(0, new ItemStack(Items.DIAMOND, 500_000));
        }
        dock.setStoredDeepNull(stored);
        BlockPos pos = dock.getBlockPos();
        try {
            helper.assertTrue(player.gameMode.destroyBlock(pos), "Player mining must remove the dock");
            var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).stream()
                    .filter(entity -> entity.getItem().is(stored.getItem())).toList();
            helper.assertValueEqual(drops.size(), 1, "Breaking the dock must drop exactly one stored Null");
            helper.assertTrue(ItemStack.matches(drops.getFirst().getItem(), stored),
                    "Dropped Null must retain all contents and settings");
        } finally {
            player.setGameMode(GameType.SURVIVAL);
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void retained_fluid_capabilities_do_not_overwrite_other_transfers(GameTestHelper helper) {
        ItemStack stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD);
        inventory(helper, stack).setSelectedSlot(0);
        var first = stack.getCapability(Capabilities.FluidHandler.ITEM);
        var second = stack.getCapability(Capabilities.FluidHandler.ITEM);
        helper.assertTrue(first != null && second != null, "Registered fluid capabilities must be available");
        FluidTank source = new FluidTank(10_000);
        source.fill(new FluidStack(Fluids.WATER, 3_000), IFluidHandler.FluidAction.EXECUTE);
        FluidUtil.tryFluidTransfer(first, source, 1_000, true);
        FluidUtil.tryFluidTransfer(second, source, 2_000, true);
        helper.assertValueEqual(source.getFluidAmount(), 0, "Source tank must lose exactly the transferred fluid");
        helper.assertValueEqual(inventory(helper, stack).getFluidInSlot(0).getAmount(), 3_000,
                "Independent retained handlers must not overwrite the first fill");
        first.drain(3_000, IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(second.drain(3_000, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "A stale handler must not duplicate already-drained fluid");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void retained_fluid_capability_tracks_selection_and_simulates_without_mutation(GameTestHelper helper) {
        ItemStack stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD);
        inventory(helper, stack).setSelectedSlot(0);
        var handler = stack.getCapability(Capabilities.FluidHandler.ITEM);
        inventory(helper, stack).setSelectedSlot(2);
        ItemStack before = stack.copy();
        helper.assertValueEqual(handler.fill(new FluidStack(Fluids.WATER, 2_000), IFluidHandler.FluidAction.SIMULATE),
                2_000, "Simulation should report available space");
        helper.assertTrue(ItemStack.matches(stack, before), "Simulation must not alter stored data");
        handler.fill(new FluidStack(Fluids.WATER, 2_000), IFluidHandler.FluidAction.EXECUTE);
        helper.assertValueEqual(inventory(helper, stack).getFluidInSlot(2).getAmount(), 2_000,
                "Retained capability must follow the newly selected tank");
        helper.assertTrue(inventory(helper, stack).getFluidInSlot(0).isEmpty(), "Old selection must stay empty");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void retained_energy_and_item_capabilities_preserve_newer_contents(GameTestHelper helper) {
        ItemStack stack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        inventory(helper, stack).getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENERGY.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENERGY));
        var energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        var items = stack.getCapability(Capabilities.ItemHandler.ITEM);
        inventory(helper, stack).setStackInSlot(1, new ItemStack(Items.DIAMOND, 500_000));
        energy.receiveEnergy(1_000, false);
        helper.assertValueEqual(inventory(helper, stack).getStackInSlot(1).getCount(), 500_000,
                "Charging a retained capability must not erase newer contents");
        items.insertItem(0, new ItemStack(Items.DIRT, 8), false);
        DeepNullInventory result = inventory(helper, stack);
        helper.assertValueEqual(result.getStackInSlot(1).getCount(), 500_000, "Item capability must preserve newer slots");
        helper.assertValueEqual(result.getEnergyStored(), 1_000, "Item capability must preserve newer energy");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void emerald_contents_survive_itemstack_save_and_reload(GameTestHelper helper) {
        ItemStack stack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        inventory(helper, stack).setStackInSlot(0, new ItemStack(Items.CLAY, 500_000));
        ItemStack loaded = ItemStack.parse(helper.getLevel().registryAccess(), stack.save(helper.getLevel().registryAccess())).orElseThrow();
        helper.assertValueEqual(inventory(helper, loaded).getStackInSlot(0).getCount(), 500_000,
                "NBT reload must preserve bulk counts beyond vanilla stack limits");
        helper.assertTrue(ItemStack.matches(stack, loaded), "Full saved item data must survive the persistence boundary");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void repeated_world_source_pickup_reuses_matching_tank(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        var pickup = DeepNullItem.class.getDeclaredMethod("tryPickUpSourceFluid", Level.class, Player.class,
                ItemStack.class, DeepNullInventory.class, BlockPos.class, Direction.class);
        pickup.setAccessible(true);
        BlockPos relativePos = new BlockPos(1, 1, 1);
        for (var block : new net.minecraft.world.level.block.Block[]{Blocks.WATER, Blocks.LAVA}) {
            ItemStack stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
            DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, stack, helper.getLevel().registryAccess(), null);
            for (int bucket = 0; bucket < 16; bucket++) {
                helper.setBlock(relativePos, block);
                var result = (InteractionResult) pickup.invoke(null, helper.getLevel(), player, stack, inventory,
                        helper.absolutePos(relativePos), Direction.UP);
                helper.assertTrue(result != null && result.consumesAction(), "Source pickup must succeed for bucket " + bucket);
            }
            helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), 16_000, "First matching tank must fill to capacity");
            helper.assertTrue(inventory.getFluidInSlot(1).isEmpty(), "Pickup must not spread one bucket across each tank");
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void full_tank_rejects_container_transfer_without_draining_source(GameTestHelper helper) {
        ItemStack stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, stack, helper.getLevel().registryAccess(), null);
        inventory.setSelectedSlot(0);
        inventory.fillFluid(0, new FluidStack(Fluids.WATER, inventory.getFluidCapacity()), false);
        var handler = stack.getCapability(Capabilities.FluidHandler.ITEM);
        FluidTank source = new FluidTank(10_000);
        source.fill(new FluidStack(Fluids.WATER, 3_000), IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(FluidUtil.tryFluidTransfer(handler, source, 3_000, true).isEmpty(), "Full selected tank must reject transfer");
        helper.assertValueEqual(source.getFluidAmount(), 3_000, "Rejected transfer must leave the source intact");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void compression_still_converts_when_output_fits(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.GOLD);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ADVANCED_COMPRESSION.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ADVANCED_COMPRESSION));
        inventory.setStackInSlot(0, new ItemStack(Items.IRON_BLOCK));
        helper.assertTrue(inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 9), true).isEmpty(),
                "Compression simulation should accept a complete craft");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 1, "Simulation must not create output");
        helper.assertTrue(inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 9), false).isEmpty(),
                "Compression should still consume all nine ingots");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 2, "Compression must produce exactly one additional block");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void full_compression_output_does_not_block_raw_item_reinsertion(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.GOLD);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.BASIC_COMPRESSION.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.BASIC_COMPRESSION));
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ADVANCED_COMPRESSION.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ADVANCED_COMPRESSION));
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            inventory.setStackInSlot(slot, new ItemStack(Items.IRON_BLOCK, inventory.getSlotLimit(slot)));
        }
        inventory.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 64));
        helper.assertTrue(inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), true).isEmpty(),
                "A full compression destination must not reject raw ingots with room to stack");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 64, "Simulation must not insert anything");
        helper.assertTrue(inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), false).isEmpty(),
                "Manual reinsertion must fall back to the existing raw stack");
        helper.assertTrue(inventory.insertPickedUpIntoMatchingSlots(new ItemStack(Items.IRON_INGOT, 64), false).isEmpty(),
                "Pickup must fall back to the existing raw stack");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 192, "Both inserts must be conserved");
        helper.succeed();
    }

    private static DeepNullDockBlockEntity placeDock(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get());
        return (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }

    private static DeepNullInventory inventory(GameTestHelper helper, ItemStack stack) {
        return new DeepNullInventory(DeepNullTier.EMERALD, stack, helper.getLevel().registryAccess(), null);
    }
}
