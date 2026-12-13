package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.compat.GameTestAsserts;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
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
import net.minecraftforge.items.IItemHandlerModifiable;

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
    public static void storage_grids_see_the_dock_stored_amount_minus_keep_and_can_pull_with_auto_export_off(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory docked = dock.createInventory();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        docked.setStackInSlot(1, new ItemStack(Items.DIRT, 64));
        docked.setExtractionMode(1, ItemExtractionMode.KEEP_16);
        docked.setStackInSlot(2, new ItemStack(Items.SAND, 64));
        docked.setExtractionMode(2, ItemExtractionMode.KEEP_ALL);
        docked.setStackInSlot(3, new ItemStack(Items.GRAVEL, 1));
        GameTestAsserts.assertFalse(helper, dock.isAutoExportEnabled(), "Auto-Export is off");

        IItemHandler items = dock.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null).orElse(null);
        GameTestAsserts.assertValueEqual(helper, items.getStackInSlot(0).getCount(), 63, "64 cobblestone on Keep 1 shows as 63");
        GameTestAsserts.assertValueEqual(helper, items.getStackInSlot(1).getCount(), 48, "64 dirt on Keep 16 shows as 48");
        GameTestAsserts.assertTrue(helper, items.getStackInSlot(2).isEmpty(), "Keep All shows nothing to take");
        GameTestAsserts.assertTrue(helper, items.getStackInSlot(3).isEmpty(), "A single kept gravel shows nothing to take");

        GameTestAsserts.assertValueEqual(helper, items.extractItem(0, 64, false).getCount(), 63, "A storage bus pulls everything it was shown");
        GameTestAsserts.assertTrue(helper, items.extractItem(2, 10, false).isEmpty(), "Keep All gives nothing");
        DeepNullInventory after = dock.createInventory();
        GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(0).getCount(), 1, "Keep 1 leaves one cobblestone");
        GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(2).getCount(), 64, "The sand stays");

        // Inserting through the reduced view still adds to the real stack.
        GameTestAsserts.assertTrue(helper, items.insertItem(0, new ItemStack(Items.COBBLESTONE, 5), false).isEmpty(), "Cobblestone goes back in");
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 6, "The kept cobblestone is still there");
        GameTestAsserts.assertValueEqual(helper, items.getStackInSlot(0).getCount(), 5, "Six stored on Keep 1 shows as five");

        // A caller that writes a slot back through the reduced view keeps the hidden part.
        ((IItemHandlerModifiable) items).setStackInSlot(0, ItemStack.EMPTY);
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 1, "Writing the slot empty keeps the kept cobblestone");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void networked_storage_compatibility_off_shows_the_full_stored_amount(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory docked = dock.createInventory();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        docked.setStackInSlot(1, new ItemStack(Items.GRAVEL, 1));
        IItemHandler items = dock.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null).orElse(null);
        GameTestAsserts.assertTrue(helper, DeepNullConfig.networkedStorageCompatibility(), "The option is on by default");
        DeepNullConfig.setNetworkedStorageCompatibilityForTests(false);
        try {
            GameTestAsserts.assertValueEqual(helper, items.getStackInSlot(0).getCount(), 64, "With the option off, 64 cobblestone on Keep 1 shows as 64");
            GameTestAsserts.assertValueEqual(helper, items.getStackInSlot(1).getCount(), 1, "With the option off, the kept gravel is listed");
            GameTestAsserts.assertValueEqual(helper, items.extractItem(0, 64, false).getCount(), 63, "Keep 1 still holds one back");
            GameTestAsserts.assertTrue(helper, items.extractItem(1, 1, false).isEmpty(), "The kept gravel stays");
        } finally {
            DeepNullConfig.setNetworkedStorageCompatibilityForTests(true);
        }
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 1, "One cobblestone is left");
        GameTestAsserts.assertTrue(helper, items.getStackInSlot(0).isEmpty(), "With the option back on, the kept cobblestone is hidden");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void pipes_drain_a_docked_dampnull_with_auto_export_off(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        GameTestAsserts.assertFalse(helper, dock.isAutoExportEnabled(), "Auto-Export is off");
        IFluidHandler fluids = dock.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null).orElse(null);
        GameTestAsserts.assertValueEqual(helper, fluids.drain(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.EXECUTE).getAmount(), BUCKET, "A pipe drains a bucket");
        GameTestAsserts.assertValueEqual(helper, water(dock.createInventory()), BUCKET, "One bucket is left");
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

    private static int count(net.minecraft.world.Container container, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            if (container.getItem(slot).is(item)) {
                total += container.getItem(slot).getCount();
            }
        }
        return total;
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void auto_export_pushes_stored_items_into_neighbours_within_keep_rules(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory docked = dock.createInventory();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 100));
        docked.setStackInSlot(1, new ItemStack(Items.DIRT, 40));
        docked.setExtractionMode(1, ItemExtractionMode.KEEP_16);
        docked.setStackInSlot(2, new ItemStack(Items.SAND, 30));
        docked.setExtractionMode(2, ItemExtractionMode.KEEP_ALL);
        BlockPos chestPos = DOCK.east();
        helper.setBlock(chestPos, Blocks.CHEST);
        var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getBlockEntity(chestPos);
        BlockPos otherDock = DOCK.west();
        helper.setBlock(otherDock, ModBlocks.DEEP_NULL_DOCK.get());
        var neighbour = (DeepNullDockBlockEntity) helper.getBlockEntity(otherDock);
        neighbour.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));

        // Auto-Export off: neighbours can pull, but the dock pushes nothing itself.
        helper.runAfterDelay(DeepNullDockBlockEntity.ITEM_PUSH_INTERVAL * 2 + 1, () -> {
            GameTestAsserts.assertTrue(helper, chest.isEmpty(), "With Auto-Export off the dock pushes no items");
            dock.setAutoExportEnabled(true);
        });
        helper.runAfterDelay(DeepNullDockBlockEntity.ITEM_PUSH_INTERVAL * 6, () -> {
            GameTestAsserts.assertValueEqual(helper, count(chest, Items.COBBLESTONE), 99, "Cobblestone is pushed down to Keep 1");
            GameTestAsserts.assertValueEqual(helper, count(chest, Items.DIRT), 24, "Dirt is pushed down to Keep 16");
            GameTestAsserts.assertValueEqual(helper, count(chest, Items.SAND), 0, "Keep All pushes nothing");
            DeepNullInventory after = dock.createInventory();
            GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(0).getCount(), 1, "One cobblestone stays in the Null");
            GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(1).getCount(), 16, "Sixteen dirt stay in the Null");
            GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(2).getCount(), 30, "All the sand stays in the Null");
            DeepNullInventory other = neighbour.createInventory();
            for (int slot = 0; slot < other.getSlots(); slot++) {
                GameTestAsserts.assertTrue(helper, other.getStackInSlot(slot).isEmpty(), "Nothing is pushed into a neighbouring dock");
            }
            helper.succeed();
        });
    }
}
