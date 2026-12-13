package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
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
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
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
    private static final int BUCKET = FluidType.BUCKET_VOLUME;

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
        IFluidHandlerItem fluids = container.getItem(0).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
        helper.assertTrue(fluids != null, "A held DampNull exposes a fluid handler");

        DeepNullGameTestSupport.assertValueEqual(helper, fluids.drain(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.SIMULATE).getAmount(), BUCKET, "A test drain offers one bucket");
        DeepNullGameTestSupport.assertValueEqual(helper, water(helper, container.getItem(0)), BUCKET * 4, "A simulated drain leaves the DampNull full");

        DeepNullGameTestSupport.assertValueEqual(helper, fluids.drain(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.EXECUTE).getAmount(), BUCKET, "Draining takes one bucket");
        DeepNullGameTestSupport.assertValueEqual(helper, water(helper, container.getItem(0)), BUCKET * 3, "A real drain reaches the DampNull in its slot");
        helper.assertTrue(fluids.getContainer() == container.getItem(0), "The handler works on the DampNull itself, not a copy");

        IFluidHandlerItem again = container.getItem(0).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
        DeepNullGameTestSupport.assertValueEqual(helper, again.fill(new FluidStack(Fluids.WATER, BUCKET * 2), IFluidHandler.FluidAction.EXECUTE), BUCKET * 2, "Filling adds two buckets");
        DeepNullGameTestSupport.assertValueEqual(helper, water(helper, container.getItem(0)), BUCKET * 5, "A real fill reaches the DampNull in its slot");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_linked_dampnull_ignores_simulated_fluid_transfers(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        helper.assertTrue(DeepNullInventory.linkDockedNull(dock, card) != null, "Linking starts a channel");
        helper.assertTrue(dock.createInventory().isOnEnderChannel(), "The docked DampNull is on the channel");
        DeepNullGameTestSupport.assertValueEqual(helper, water(dock.createInventory()), BUCKET * 2, "The channel holds the water");

        dock.setAutoExportEnabled(true);
        IFluidHandler fluids = dock.getCapability(ForgeCapabilities.FLUID_HANDLER, null).orElse(null);
        helper.assertTrue(fluids != null, "The dock exposes a fluid handler");
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.SIMULATE) > 0, "A test fill is accepted");
        DeepNullGameTestSupport.assertValueEqual(helper, water(dock.createInventory()), BUCKET * 2, "A simulated fill adds nothing to the channel");
        helper.assertTrue(fluids.drain(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.SIMULATE).getAmount() > 0, "A test drain is accepted");
        DeepNullGameTestSupport.assertValueEqual(helper, water(dock.createInventory()), BUCKET * 2, "A simulated drain takes nothing from the channel");
        fluids.fill(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.EXECUTE);
        DeepNullGameTestSupport.assertValueEqual(helper, water(dock.createInventory()), BUCKET * 3, "A real fill reaches the channel");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_item_inserts_fill_the_matching_slot_before_an_empty_one(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(3, new ItemStack(Items.COBBLESTONE, 5));
        IItemHandler items = dock.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);

        DeepNullGameTestSupport.assertValueEqual(helper, items.insertItem(0, new ItemStack(Items.COBBLESTONE, 4), false).getCount(), 4, "An empty slot refuses cobblestone while slot 3 has room");
        DeepNullGameTestSupport.assertValueEqual(helper, items.insertItem(3, new ItemStack(Items.COBBLESTONE, 10), false).getCount(), 0, "The matching slot takes the cobblestone");
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.DIRT, 2), false).isEmpty(), "An empty slot still takes a new item");
        DeepNullInventory after = dock.createInventory();
        DeepNullGameTestSupport.assertValueEqual(helper, after.getStackInSlot(3).getCount(), 15, "Cobblestone joins its existing slot");
        helper.assertTrue(after.getStackInSlot(0).is(Items.DIRT), "Slot 0 holds the dirt, not a second cobblestone stack");
        helper.assertTrue(after.getStackInSlot(1).isEmpty(), "No other slot was used");
        helper.succeed();
    }

    private static IItemHandler dockItems(GameTestHelper helper) {
        return helper.getLevel().getBlockEntity(helper.absolutePos(DOCK)).getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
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
        helper.assertFalse(dock.isAutoExportEnabled(), "Auto-Export is off");

        IItemHandler items = dockItems(helper);
        DeepNullGameTestSupport.assertValueEqual(helper, items.getStackInSlot(0).getCount(), 63, "64 cobblestone on Keep 1 shows as 63");
        DeepNullGameTestSupport.assertValueEqual(helper, items.getStackInSlot(1).getCount(), 48, "64 dirt on Keep 16 shows as 48");
        helper.assertTrue(items.getStackInSlot(2).isEmpty(), "Keep All shows nothing to take");
        helper.assertTrue(items.getStackInSlot(3).isEmpty(), "A single kept gravel shows nothing to take");

        DeepNullGameTestSupport.assertValueEqual(helper, items.extractItem(0, 100, false).getCount(), 63, "A storage bus pulls everything it was shown");
        helper.assertTrue(items.extractItem(2, 10, false).isEmpty(), "Keep All gives nothing");
        DeepNullInventory after = dock.createInventory();
        DeepNullGameTestSupport.assertValueEqual(helper, after.getStackInSlot(0).getCount(), 1, "Keep 1 leaves one cobblestone");
        DeepNullGameTestSupport.assertValueEqual(helper, after.getStackInSlot(2).getCount(), 64, "The sand stays");

        // Inserting through the reduced view still adds to the real stack.
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.COBBLESTONE, 5), false).isEmpty(), "Cobblestone goes back in");
        DeepNullGameTestSupport.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 6, "The kept cobblestone is still there");
        DeepNullGameTestSupport.assertValueEqual(helper, items.getStackInSlot(0).getCount(), 5, "Six stored on Keep 1 shows as five");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void networked_storage_compatibility_off_shows_the_full_stored_amount(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory docked = dock.createInventory();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        docked.setStackInSlot(1, new ItemStack(Items.GRAVEL, 1));
        IItemHandler items = dockItems(helper);
        helper.assertTrue(DeepNullConfig.networkedStorageCompatibility(), "The option is on by default");
        DeepNullConfig.setNetworkedStorageCompatibilityForTests(false);
        try {
            DeepNullGameTestSupport.assertValueEqual(helper, items.getStackInSlot(0).getCount(), 64, "With the option off, 64 cobblestone on Keep 1 shows as 64");
            DeepNullGameTestSupport.assertValueEqual(helper, items.getStackInSlot(1).getCount(), 1, "With the option off, the kept gravel is listed");
            DeepNullGameTestSupport.assertValueEqual(helper, items.extractItem(0, 100, false).getCount(), 63, "Keep 1 still holds one back");
            helper.assertTrue(items.extractItem(1, 1, false).isEmpty(), "The kept gravel stays");
        } finally {
            DeepNullConfig.setNetworkedStorageCompatibilityForTests(true);
        }
        DeepNullGameTestSupport.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 1, "One cobblestone is left");
        helper.assertTrue(items.getStackInSlot(0).isEmpty(), "With the option back on, the kept cobblestone is hidden");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void pipes_drain_a_docked_dampnull_with_auto_export_off(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        helper.assertFalse(dock.isAutoExportEnabled(), "Auto-Export is off");
        IFluidHandler fluids = dock.getCapability(ForgeCapabilities.FLUID_HANDLER, null).orElse(null);
        DeepNullGameTestSupport.assertValueEqual(helper, fluids.drain(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.EXECUTE).getAmount(), BUCKET, "A pipe drains a bucket");
        DeepNullGameTestSupport.assertValueEqual(helper, water(dock.createInventory()), BUCKET, "One bucket is left");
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
            DeepNullGameTestSupport.assertValueEqual(helper, after.getStackInSlot(5).getCount(), 4, "The hopper fills the slot that holds cobblestone");
            helper.assertTrue(after.getStackInSlot(0).isEmpty(), "Slot 0 stays empty");
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_fluid_fills_go_to_the_matching_tank_before_an_empty_one(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(2, new FluidStack(Fluids.WATER, BUCKET), false);
        IFluidHandler fluids = dock.getCapability(ForgeCapabilities.FLUID_HANDLER, null).orElse(null);

        DeepNullGameTestSupport.assertValueEqual(helper, fluids.fill(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.EXECUTE), BUCKET, "The dock accepts the water");
        DeepNullGameTestSupport.assertValueEqual(helper, fluids.fill(new FluidStack(Fluids.LAVA, BUCKET), IFluidHandler.FluidAction.EXECUTE), BUCKET, "An empty tank still takes a new fluid");
        DeepNullInventory after = dock.createInventory();
        DeepNullGameTestSupport.assertValueEqual(helper, after.getFluidInSlot(2).getAmount(), BUCKET * 2, "Water joins its existing tank");
        DeepNullGameTestSupport.assertValueEqual(helper, water(after), BUCKET * 2, "No second water tank was started");
        helper.succeed();
    }

    /** Auto-Export on: the dock pushes its items into a touching chest, leaving each slot's keep amount behind. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void auto_export_pushes_stored_items_into_a_touching_chest(GameTestHelper helper) {
        BlockPos dockPos = new BlockPos(1, 1, 1);
        BlockPos chestPos = dockPos.east();
        helper.setBlock(chestPos, Blocks.CHEST);
        helper.setBlock(dockPos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getBlockEntity(dockPos);
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        DeepNullInventory docked = dock.createInventory();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 19));
        docked.setStackInSlot(1, new ItemStack(Items.DIRT, 100));
        docked.setStackInSlot(2, new ItemStack(Items.SAND, 5));
        docked.setExtractionMode(2, ItemExtractionMode.KEEP_ALL);
        dock.setAutoExportEnabled(true);
        helper.succeedWhen(() -> {
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getBlockEntity(chestPos);
            DeepNullInventory after = dock.createInventory();
            DeepNullGameTestSupport.assertValueEqual(helper, chest.countItem(Items.COBBLESTONE), 18, "18 cobblestone reach the chest");
            DeepNullGameTestSupport.assertValueEqual(helper, chest.countItem(Items.DIRT), 99, "99 dirt reach the chest");
            DeepNullGameTestSupport.assertValueEqual(helper, chest.countItem(Items.SAND), 0, "A Keep All slot pushes nothing");
            DeepNullGameTestSupport.assertValueEqual(helper, after.getStackInSlot(0).getCount(), 1, "Keep 1 leaves one cobblestone");
            DeepNullGameTestSupport.assertValueEqual(helper, after.getStackInSlot(1).getCount(), 1, "Keep 1 leaves one dirt");
            DeepNullGameTestSupport.assertValueEqual(helper, after.getStackInSlot(2).getCount(), 5, "The sand stays");
        });
    }

    /** Auto-Export off: the dock pushes nothing on its own. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void auto_export_off_pushes_no_items(GameTestHelper helper) {
        BlockPos dockPos = new BlockPos(1, 1, 1);
        BlockPos chestPos = dockPos.east();
        helper.setBlock(chestPos, Blocks.CHEST);
        helper.setBlock(dockPos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getBlockEntity(dockPos);
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 19));
        helper.runAfterDelay(40, () -> {
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getBlockEntity(chestPos);
            DeepNullGameTestSupport.assertValueEqual(helper, chest.countItem(Items.COBBLESTONE), 0, "Nothing is pushed with Auto-Export off");
            DeepNullGameTestSupport.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 19, "The Null keeps its items");
            helper.succeed();
        });
    }

    /** Two docks side by side with Auto-Export on never trade items. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void auto_export_skips_neighbouring_docks(GameTestHelper helper) {
        BlockPos dockPos = new BlockPos(1, 1, 1);
        BlockPos otherPos = dockPos.east();
        helper.setBlock(dockPos, ModBlocks.DEEP_NULL_DOCK.get());
        helper.setBlock(otherPos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getBlockEntity(dockPos);
        var other = (DeepNullDockBlockEntity) helper.getBlockEntity(otherPos);
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        other.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 19));
        dock.setAutoExportEnabled(true);
        helper.runAfterDelay(40, () -> {
            DeepNullGameTestSupport.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 19, "The dock keeps its items");
            helper.assertTrue(other.createInventory().getStackInSlot(0).isEmpty(), "The other dock gets nothing");
            helper.succeed();
        });
    }
}
