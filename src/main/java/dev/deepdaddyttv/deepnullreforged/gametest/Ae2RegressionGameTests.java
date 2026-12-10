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
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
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

    /** Kept apart so AE2 classes load only when AE2 is installed. */
    private static final class Checks {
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
