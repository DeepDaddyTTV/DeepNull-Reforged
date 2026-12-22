package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.compat.GameTestAsserts;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.CapabilityItemHandler;

/** Two callers that keep a handler for the same Null must see each other's changes, and compression stays optional. */
@GameTestHolder(DeepNullReforged.MODID)
@PrefixGameTestTemplate(false)
public final class RetainedCapabilityGameTests {
    private RetainedCapabilityGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void retained_fluid_capabilities_do_not_overwrite_other_transfers(GameTestHelper helper) {
        ItemStack stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD);
        inventory(helper, stack).setSelectedSlot(0);
        var first = stack.getCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY).orElse(null);
        var second = stack.getCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY).orElse(null);
        GameTestAsserts.assertTrue(helper, first != null && second != null, "Registered fluid capabilities must be available");
        FluidTank source = new FluidTank(10_000);
        source.fill(new FluidStack(Fluids.WATER, 3_000), IFluidHandler.FluidAction.EXECUTE);
        FluidUtil.tryFluidTransfer(first, source, 1_000, true);
        FluidUtil.tryFluidTransfer(second, source, 2_000, true);
        GameTestAsserts.assertValueEqual(helper, source.getFluidAmount(), 0, "Source tank must lose exactly the transferred fluid");
        GameTestAsserts.assertValueEqual(helper, inventory(helper, stack).getFluidInSlot(0).getAmount(), 3_000,
                "Independent retained handlers must not overwrite the first fill");
        first.drain(3_000, IFluidHandler.FluidAction.EXECUTE);
        GameTestAsserts.assertTrue(helper, second.drain(3_000, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "A stale handler must not duplicate already-drained fluid");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void retained_fluid_capability_tracks_selection_and_simulates_without_mutation(GameTestHelper helper) {
        ItemStack stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD);
        inventory(helper, stack).setSelectedSlot(0);
        var handler = stack.getCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY).orElse(null);
        inventory(helper, stack).setSelectedSlot(2);
        ItemStack before = stack.copy();
        GameTestAsserts.assertValueEqual(helper, handler.fill(new FluidStack(Fluids.WATER, 2_000), IFluidHandler.FluidAction.SIMULATE),
                2_000, "Simulation should report available space");
        GameTestAsserts.assertTrue(helper, ItemStack.matches(stack, before), "Simulation must not alter stored data");
        handler.fill(new FluidStack(Fluids.WATER, 2_000), IFluidHandler.FluidAction.EXECUTE);
        GameTestAsserts.assertValueEqual(helper, inventory(helper, stack).getFluidInSlot(2).getAmount(), 2_000,
                "Retained capability must follow the newly selected tank");
        GameTestAsserts.assertTrue(helper, inventory(helper, stack).getFluidInSlot(0).isEmpty(), "Old selection must stay empty");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void retained_energy_and_item_capabilities_preserve_newer_contents(GameTestHelper helper) {
        ItemStack stack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        inventory(helper, stack).getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENERGY.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENERGY));
        var energy = stack.getCapability(CapabilityEnergy.ENERGY).orElse(null);
        var items = stack.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY).orElse(null);
        inventory(helper, stack).setStackInSlot(1, new ItemStack(Items.DIAMOND, 500_000));
        energy.receiveEnergy(1_000, false);
        GameTestAsserts.assertValueEqual(helper, inventory(helper, stack).getStackInSlot(1).getCount(), 500_000,
                "Charging a retained capability must not erase newer contents");
        items.insertItem(0, new ItemStack(Items.DIRT, 8), false);
        DeepNullInventory result = inventory(helper, stack);
        GameTestAsserts.assertValueEqual(helper, result.getStackInSlot(1).getCount(), 500_000, "Item capability must preserve newer slots");
        GameTestAsserts.assertValueEqual(helper, result.getEnergyStored(), 1_000, "Item capability must preserve newer energy");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void compression_still_converts_when_output_fits(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.GOLD);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ADVANCED_COMPRESSION.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ADVANCED_COMPRESSION));
        inventory.setStackInSlot(0, new ItemStack(Items.IRON_BLOCK));
        GameTestAsserts.assertTrue(helper, inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 9), true).isEmpty(),
                "Compression simulation should accept a complete craft");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 1, "Simulation must not create output");
        GameTestAsserts.assertTrue(helper, inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 9), false).isEmpty(),
                "Compression should still consume all nine ingots");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 2, "Compression must produce exactly one additional block");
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
        GameTestAsserts.assertTrue(helper, inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), true).isEmpty(),
                "A full compression destination must not reject raw ingots with room to stack");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 64, "Simulation must not insert anything");
        GameTestAsserts.assertTrue(helper, inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), false).isEmpty(),
                "Manual reinsertion must fall back to the existing raw stack");
        GameTestAsserts.assertTrue(helper, inventory.insertPickedUpIntoMatchingSlots(new ItemStack(Items.IRON_INGOT, 64), false).isEmpty(),
                "Pickup must fall back to the existing raw stack");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 192, "Both inserts must be conserved");
        helper.succeed();
    }

    private static DeepNullInventory inventory(GameTestHelper helper, ItemStack stack) {
        return new DeepNullInventory(DeepNullTier.EMERALD, stack, helper.getLevel().registryAccess(), null);
    }
}
