package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.compat.GameTestAsserts;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidAttributes;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

/** Fluid and item transfers into and out of held and docked Nulls through Forge capabilities. */
@GameTestHolder(DeepNullReforged.MODID)
@PrefixGameTestTemplate(false)
public final class AutomationTransferGameTests {
    private static final BlockPos DOCK = new BlockPos(1, 1, 1);
    private static final int BUCKET = FluidAttributes.BUCKET_VOLUME;

    private AutomationTransferGameTests() {
    }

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
    public static void held_dampnull_fluid_capability_writes_to_the_dampnull(GameTestHelper helper) {
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON);
        new DeepNullInventory(DeepNullTier.IRON, dampNull, helper.getLevel().registryAccess(), null)
                .fillFluid(new FluidStack(Fluids.WATER, BUCKET * 4), false);
        SimpleContainer container = new SimpleContainer(1);
        container.setItem(0, dampNull);
        IFluidHandlerItem fluids = container.getItem(0).getCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY).orElse(null);
        GameTestAsserts.assertTrue(helper, fluids != null, "A held DampNull exposes a fluid handler");

        GameTestAsserts.assertValueEqual(helper, fluids.drain(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.SIMULATE).getAmount(), BUCKET, "A test drain offers one bucket");
        GameTestAsserts.assertValueEqual(helper, water(helper, container.getItem(0)), BUCKET * 4, "A simulated drain leaves the DampNull full");

        GameTestAsserts.assertValueEqual(helper, fluids.drain(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.EXECUTE).getAmount(), BUCKET, "Draining takes one bucket");
        GameTestAsserts.assertValueEqual(helper, water(helper, container.getItem(0)), BUCKET * 3, "A real drain reaches the DampNull in its slot");
        GameTestAsserts.assertTrue(helper, fluids.getContainer() == container.getItem(0), "The handler works on the DampNull itself, not a copy");

        IFluidHandlerItem again = container.getItem(0).getCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY).orElse(null);
        GameTestAsserts.assertValueEqual(helper, again.fill(new FluidStack(Fluids.WATER, BUCKET * 2), IFluidHandler.FluidAction.EXECUTE), BUCKET * 2, "Filling adds two buckets");
        GameTestAsserts.assertValueEqual(helper, water(helper, container.getItem(0)), BUCKET * 5, "A real fill reaches the DampNull in its slot");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_linked_dampnull_ignores_simulated_fluid_transfers(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        GameTestAsserts.assertTrue(helper, DeepNullInventory.linkDockedNull(dock, card) != null, "Linking starts a channel");
        GameTestAsserts.assertTrue(helper, dock.createInventory().isOnEnderChannel(), "The docked DampNull is on the channel");
        GameTestAsserts.assertValueEqual(helper, water(dock.createInventory()), BUCKET * 2, "The channel holds the water");

        dock.setAutoExportEnabled(true);
        IFluidHandler fluids = dock.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null).orElse(null);
        GameTestAsserts.assertTrue(helper, fluids != null, "The dock exposes a fluid handler");
        GameTestAsserts.assertTrue(helper, fluids.fill(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.SIMULATE) > 0, "A test fill is accepted");
        GameTestAsserts.assertValueEqual(helper, water(dock.createInventory()), BUCKET * 2, "A simulated fill adds nothing to the channel");
        GameTestAsserts.assertTrue(helper, fluids.drain(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.SIMULATE).getAmount() > 0, "A test drain is accepted");
        GameTestAsserts.assertValueEqual(helper, water(dock.createInventory()), BUCKET * 2, "A simulated drain takes nothing from the channel");
        fluids.fill(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.EXECUTE);
        GameTestAsserts.assertValueEqual(helper, water(dock.createInventory()), BUCKET * 3, "A real fill reaches the channel");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_item_inserts_fill_the_matching_slot_before_an_empty_one(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(3, new ItemStack(Items.COBBLESTONE, 5));
        IItemHandler items = dock.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null).orElse(null);

        GameTestAsserts.assertValueEqual(helper, items.insertItem(0, new ItemStack(Items.COBBLESTONE, 4), false).getCount(), 4, "An empty slot refuses cobblestone while slot 3 has room");
        GameTestAsserts.assertValueEqual(helper, items.insertItem(3, new ItemStack(Items.COBBLESTONE, 10), false).getCount(), 0, "The matching slot takes the cobblestone");
        GameTestAsserts.assertTrue(helper, items.insertItem(0, new ItemStack(Items.DIRT, 2), false).isEmpty(), "An empty slot still takes a new item");
        DeepNullInventory after = dock.createInventory();
        GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(3).getCount(), 15, "Cobblestone joins its existing slot");
        GameTestAsserts.assertTrue(helper, after.getStackInSlot(0).is(Items.DIRT), "Slot 0 holds the dirt, not a second cobblestone stack");
        GameTestAsserts.assertTrue(helper, after.getStackInSlot(1).isEmpty(), "No other slot was used");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void hopper_into_a_dock_fills_the_matching_slot(GameTestHelper helper) {
        BlockPos hopperPos = new BlockPos(1, 2, 1);
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(5, new ItemStack(Items.COBBLESTONE, 1));
        helper.setBlock(hopperPos, Blocks.HOPPER);
        var hopper = (HopperBlockEntity) helper.getBlockEntity(hopperPos);
        hopper.setItem(0, new ItemStack(Items.COBBLESTONE, 3));

        helper.runAfterDelay(60, () -> {
            DeepNullInventory after = dock.createInventory();
            GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(5).getCount(), 4, "The hopper fills the slot that holds cobblestone");
            GameTestAsserts.assertTrue(helper, after.getStackInSlot(0).isEmpty(), "Slot 0 stays empty");
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_fluid_fills_go_to_the_matching_tank_before_an_empty_one(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(2, new FluidStack(Fluids.WATER, BUCKET), false);
        IFluidHandler fluids = dock.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null).orElse(null);

        GameTestAsserts.assertValueEqual(helper, fluids.fill(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.EXECUTE), BUCKET, "The dock accepts the water");
        GameTestAsserts.assertValueEqual(helper, fluids.fill(new FluidStack(Fluids.LAVA, BUCKET), IFluidHandler.FluidAction.EXECUTE), BUCKET, "An empty tank still takes a new fluid");
        DeepNullInventory after = dock.createInventory();
        GameTestAsserts.assertValueEqual(helper, after.getFluidInSlot(2).getAmount(), BUCKET * 2, "Water joins its existing tank");
        GameTestAsserts.assertValueEqual(helper, water(after), BUCKET * 2, "No second water tank was started");
        helper.succeed();
    }
}
