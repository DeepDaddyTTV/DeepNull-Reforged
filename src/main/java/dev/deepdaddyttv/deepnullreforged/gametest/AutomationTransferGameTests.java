package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import dev.deepdaddyttv.deepnullreforged.compat.transfer.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

/** Fluid and item transfers into and out of held and docked Nulls through the Fabric Transfer API. */
public final class AutomationTransferGameTests {
    private static final BlockPos DOCK = new BlockPos(1, 1, 1);
    private static final int BUCKET = FluidType.BUCKET_VOLUME;
    private static final long DROPLETS = FluidConstants.BUCKET;
    private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);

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
    public static void held_dampnull_fluid_storage_writes_through_its_item_context(GameTestHelper helper) {
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON);
        new DeepNullInventory(DeepNullTier.IRON, dampNull, helper.getLevel().registryAccess(), null)
                .fillFluid(new FluidStack(Fluids.WATER, BUCKET * 4), false);
        SimpleContainer container = new SimpleContainer(1);
        container.setItem(0, dampNull);
        ContainerItemContext context = ContainerItemContext.ofSingleSlot(InventoryStorage.of(container, null).getSlot(0));
        Storage<FluidVariant> fluids = context.find(FluidStorage.ITEM);
        helper.assertTrue(fluids != null, "A held DampNull exposes fluid storage");

        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(fluids.extract(WATER, DROPLETS, tx), DROPLETS, "Draining takes one bucket");
        }
        helper.assertValueEqual(water(helper, container.getItem(0)), BUCKET * 4, "An aborted drain leaves the DampNull full");

        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(fluids.extract(WATER, DROPLETS, tx), DROPLETS, "Draining takes one bucket");
            tx.commit();
        }
        helper.assertValueEqual(water(helper, container.getItem(0)), BUCKET * 3, "A committed drain reaches the DampNull in its slot");

        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(fluids.insert(WATER, DROPLETS * 2, tx), DROPLETS * 2, "Filling adds two buckets");
            tx.commit();
        }
        helper.assertValueEqual(water(helper, container.getItem(0)), BUCKET * 5, "A committed fill reaches the DampNull in its slot");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_linked_dampnull_rolls_back_aborted_fluid_transfers(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, BUCKET * 2), false);
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        helper.assertTrue(DeepNullInventory.linkDockedNull(dock, card) != null, "Linking starts a channel");
        helper.assertTrue(dock.createInventory().isOnEnderChannel(), "The docked DampNull is on the channel");
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 2, "The channel holds the water");

        Storage<FluidVariant> fluids = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), null);
        dock.setAutoExportEnabled(true);
        try (var tx = Transaction.openOuter()) {
            helper.assertTrue(fluids.insert(WATER, DROPLETS, tx) > 0, "A test fill is accepted");
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 2, "An aborted fill adds nothing to the channel");
        try (var tx = Transaction.openOuter()) {
            helper.assertTrue(fluids.extract(WATER, DROPLETS, tx) > 0, "A test drain is accepted");
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 2, "An aborted drain takes nothing from the channel");
        try (var tx = Transaction.openOuter()) {
            fluids.insert(WATER, DROPLETS, tx);
            tx.commit();
        }
        helper.assertValueEqual(water(dock.createInventory()), BUCKET * 3, "A committed fill reaches the channel");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_item_inserts_fill_the_matching_slot_before_an_empty_one(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(3, new ItemStack(Items.COBBLESTONE, 5));
        var items = (SlottedStorage<ItemVariant>) ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), null);

        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(items.getSlot(0).insert(ItemVariant.of(Items.COBBLESTONE), 4, tx), 0L, "An empty slot refuses cobblestone while slot 3 has room");
            helper.assertValueEqual(items.insert(ItemVariant.of(Items.COBBLESTONE), 10, tx), 10L, "Unaimed insert accepts the cobblestone");
            helper.assertValueEqual(items.getSlot(0).insert(ItemVariant.of(Items.DIRT), 2, tx), 2L, "An empty slot still takes a new item");
            tx.commit();
        }
        DeepNullInventory after = dock.createInventory();
        helper.assertValueEqual(after.getStackInSlot(3).getCount(), 15, "Cobblestone joins its existing slot");
        helper.assertTrue(after.getStackInSlot(0).is(Items.DIRT), "Slot 0 holds the dirt, not a second cobblestone stack");
        helper.assertTrue(after.getStackInSlot(1).isEmpty(), "No other slot was used");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void hopper_into_a_dock_fills_the_matching_slot(GameTestHelper helper) {
        BlockPos hopperPos = new BlockPos(1, 2, 1);
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(5, new ItemStack(Items.COBBLESTONE, 1));
        helper.setBlock(hopperPos, Blocks.HOPPER);
        var hopper = (HopperBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(hopperPos));
        hopper.setItem(0, new ItemStack(Items.COBBLESTONE, 3));

        helper.runAfterDelay(60, () -> {
            DeepNullInventory after = dock.createInventory();
            helper.assertValueEqual(after.getStackInSlot(5).getCount(), 4, "The hopper fills the slot that holds cobblestone");
            helper.assertTrue(after.getStackInSlot(0).isEmpty(), "Slot 0 stays empty");
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_fluid_inserts_fill_the_matching_tank_before_an_empty_one(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(2, new FluidStack(Fluids.WATER, BUCKET), false);
        var fluids = (SlottedStorage<FluidVariant>) FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(DOCK), null);

        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(fluids.getSlot(0).insert(WATER, DROPLETS, tx), 0L, "An empty tank refuses water while tank 2 has room");
            helper.assertValueEqual(fluids.insert(WATER, DROPLETS, tx), DROPLETS, "Unaimed fill accepts the water");
            helper.assertValueEqual(fluids.getSlot(0).insert(FluidVariant.of(Fluids.LAVA), DROPLETS, tx), DROPLETS, "An empty tank still takes a new fluid");
            tx.commit();
        }
        DeepNullInventory after = dock.createInventory();
        helper.assertValueEqual(after.getFluidInSlot(2).getAmount(), BUCKET * 2, "Water joins its existing tank");
        helper.assertTrue(after.getFluidInSlot(0).getFluid() == Fluids.LAVA, "Tank 0 holds the lava");
        helper.assertValueEqual(water(after), BUCKET * 2, "No second water tank was started");
        helper.succeed();
    }
}
