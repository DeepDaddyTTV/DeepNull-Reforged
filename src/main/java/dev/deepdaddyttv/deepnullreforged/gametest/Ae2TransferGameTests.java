package dev.deepdaddyttv.deepnullreforged.gametest;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import dev.deepdaddyttv.deepnullreforged.integration.ae2.Ae2TransferCompat;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void shift_right_click_on_an_ae2_cable_places_the_nulls_block(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.shiftClickOnCablePlaces(helper);
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void ae2_cables_placed_from_a_null_extend_an_existing_cable(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.cablesFromNullExtend(helper);
        helper.succeed();
    }

    /** Kept apart so the AE2 classes load only when AE2 is installed. */
    private static final class Checks {
        private static final net.minecraft.resources.ResourceLocation CABLE_ID = new net.minecraft.resources.ResourceLocation("ae2", "fluix_glass_cable");

        static void shiftClickOnCablePlaces(GameTestHelper helper) {
            var level = helper.getLevel();
            var player = DeepNullGameTestSupport.fakePlayer(helper);
            player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5D, 4.0D, 4.5D)));
            var base = new net.minecraft.core.BlockPos(1, 1, 1);
            helper.setBlock(base, net.minecraft.world.level.block.Blocks.STONE);
            var absoluteBase = helper.absolutePos(base);
            ItemStack cable = new ItemStack(net.minecraft.core.Registry.ITEM.get(CABLE_ID));
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, cable);
            cable.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absoluteBase).add(0, 0.5D, 0),
                            net.minecraft.core.Direction.UP, absoluteBase, false)));
            var absoluteCable = absoluteBase.above();
            helper.assertTrue(net.minecraft.core.Registry.BLOCK.getKey(level.getBlockState(absoluteCable).getBlock()).getNamespace().equals("ae2"),
                    "The AE2 cable is placed");

            ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
            DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
            inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
            inventory.setSelectedSlot(0);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);
            player.setShiftKeyDown(true);
            // Click the side of the cable's core, as a player aiming at the cable does, through the server's real
            // click handling (events, the sneaking rule and the item's own use all run).
            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absoluteCable).add(0, 0, 0.19D),
                    net.minecraft.core.Direction.SOUTH, absoluteCable, false);
            var result = player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
            player.setShiftKeyDown(false);
            helper.assertTrue(level.getBlockState(absoluteCable.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                    "Shift-right-click on the cable places cobblestone next to it (result " + result + ")");
        }

        static void cablesFromNullExtend(GameTestHelper helper) {
            var level = helper.getLevel();
            var player = DeepNullGameTestSupport.fakePlayer(helper);
            player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5D, 4.0D, 4.5D)));
            var cableItem = net.minecraft.core.Registry.ITEM.get(CABLE_ID);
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
            helper.assertTrue(after.getStackInSlot(0).getCount() == 62, "Two cables came out of the Null, " + after.getStackInSlot(0).getCount() + " left");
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
