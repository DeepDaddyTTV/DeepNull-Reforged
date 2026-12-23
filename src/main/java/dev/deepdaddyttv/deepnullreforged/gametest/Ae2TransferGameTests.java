package dev.deepdaddyttv.deepnullreforged.gametest;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import dev.deepdaddyttv.deepnullreforged.integration.ae2.Ae2TransferCompat;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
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

    /** What the Null won't take has to stay in the network, which may not take it back once it is out. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void refill_leaves_what_the_null_refuses_in_the_network(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.refusedRefills(helper);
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void crouch_click_on_an_unpowered_terminal_refuses(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.unpoweredTerminalRefuses(helper);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void crouch_click_on_an_unpowered_me_chest_refuses(GameTestHelper helper) throws ReflectiveOperationException {
        if (!ModList.get().isLoaded("ae2")) {
            helper.succeed();
            return;
        }
        Checks.unpoweredMeChestRefuses(helper);
    }

    /** Kept apart so the AE2 classes load only when AE2 is installed. */
    private static final class Checks {
        private static net.minecraft.world.item.Item ae2Item(String path) {
            return net.minecraft.core.Registry.ITEM.get(new net.minecraft.resources.ResourceLocation("ae2", path));
        }

        private static void useItemOn(net.minecraft.server.level.ServerPlayer player, GameTestHelper helper, ItemStack stack,
                                      net.minecraft.core.BlockPos absolute, net.minecraft.core.Direction face, net.minecraft.world.phys.Vec3 hit) {
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
            player.gameMode.useItemOn(player, helper.getLevel(), stack, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(hit, face, absolute, false));
        }

        private static ItemStack crouchClickWithCobble(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel level,
                                                       net.minecraft.core.BlockPos target, net.minecraft.world.phys.Vec3 hit) {
            ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
            DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
            inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 20));
            inventory.setSelectedSlot(0);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);
            player.setShiftKeyDown(true);
            player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(hit, net.minecraft.core.Direction.SOUTH, target, false));
            player.setShiftKeyDown(false);
            return nullStack;
        }

        private static int cobbleLeft(net.minecraft.server.level.ServerLevel level, ItemStack nullStack) {
            return new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null).getStackInSlot(0).getCount();
        }

        /** A terminal on a cable with no power refuses a crouch-click: nothing moves and no block is placed. */
        static void unpoweredTerminalRefuses(GameTestHelper helper) {
            var level = helper.getLevel();
            var player = DeepNullGameTestSupport.fakePlayer(helper);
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
            helper.assertTrue(level.getBlockEntity(absCable) instanceof appeng.api.parts.IPartHost host
                    && host.getPart(net.minecraft.core.Direction.SOUTH) instanceof appeng.api.storage.ITerminalHost, "The terminal is placed on the cable");
            helper.runAfterDelay(20, () -> {
                ItemStack nullStack = crouchClickWithCobble(player, level, absCable, net.minecraft.world.phys.Vec3.atCenterOf(absCable).add(0, 0, 0.45D));
                helper.assertFalse(level.getBlockState(absCable.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                        "Crouch-click on an unpowered terminal must not place cobblestone");
                helper.assertTrue(cobbleLeft(level, nullStack) == 20, "An unpowered terminal takes nothing, " + cobbleLeft(level, nullStack) + " left");
                helper.succeed();
            });
        }

        /** An ME Chest with a cell takes a crouch-click only while powered; unpowered it refuses and places nothing. */
        static void unpoweredMeChestRefuses(GameTestHelper helper) throws ReflectiveOperationException {
            var level = helper.getLevel();
            var player = DeepNullGameTestSupport.fakePlayer(helper);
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
            helper.assertTrue(chestEntity instanceof appeng.api.implementations.blockentities.IMEChest, "The ME Chest is placed, found " + level.getBlockState(absChest));
            Object internal = chestEntity.getClass().getMethod("getInternalInventory").invoke(chestEntity);
            Object left = internal.getClass().getMethod("insertItem", int.class, ItemStack.class, boolean.class)
                    .invoke(internal, 1, new ItemStack(ae2Item("item_storage_cell_1k")), false);
            helper.assertTrue(((ItemStack) left).isEmpty(), "The 1k cell goes into the ME Chest");
            var hit = net.minecraft.world.phys.Vec3.atCenterOf(absChest).add(0, 0, 0.5D);

            helper.runAfterDelay(20, () -> {
                ItemStack nullStack = crouchClickWithCobble(player, level, absChest, hit);
                helper.assertFalse(level.getBlockState(absChest.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE), "No cobblestone is placed");
                helper.assertTrue(cobbleLeft(level, nullStack) == 20, "An unpowered ME Chest takes nothing, " + cobbleLeft(level, nullStack) + " left");

                var cellFloor = helper.absolutePos(cell.below());
                useItemOn(player, helper, new ItemStack(ae2Item("creative_energy_cell")), cellFloor, net.minecraft.core.Direction.UP,
                        net.minecraft.world.phys.Vec3.atCenterOf(cellFloor).add(0, 0.5D, 0));
                helper.runAfterDelay(40, () -> {
                    ItemStack powered = crouchClickWithCobble(player, level, absChest, hit);
                    helper.assertTrue(cobbleLeft(level, powered) == 1, "A powered ME Chest takes 19 and the Null keeps 1, " + cobbleLeft(level, powered) + " left");
                    helper.succeed();
                });
            });
        }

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

        static void refusedRefills(GameTestHelper helper) {
            AEItemKey cobblestone = AEItemKey.of(Items.COBBLESTONE);
            AEFluidKey water = AEFluidKey.of(Fluids.WATER);
            // One network only gives, like an extract-only storage bus; the other takes everything back.
            for (long capacity : new long[]{0L, Long.MAX_VALUE}) {
                String network = capacity == 0L ? "extract-only network: " : "normal network: ";
                MapStorage storage = new MapStorage(capacity);
                storage.amounts.put(cobblestone, 6L);
                storage.amounts.put(water, 6000L * DROPLETS_PER_MB);

                DeepNullInventory items = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
                items.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 1));
                items.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
                items.setFilterMode(DeepNullFilterMode.BLACKLIST);
                items.setFilterStack(0, new ItemStack(Items.COBBLESTONE));
                boolean moved = Ae2TransferCompat.refillStoredItemTypes(items, storage, IActionSource.empty());
                helper.assertValueEqual(items.getStackInSlot(0).getCount(), 1, network + "blocked cobblestone is not refilled");
                helper.assertValueEqual(storage.amount(cobblestone), 6L, network + "blocked cobblestone stays in the network");
                helper.assertFalse(moved, network + "a blocked item doesn't count as moved");

                // A Null set to hold gas takes no more water into the tank that still has some.
                DeepNullInventory fluids = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.IRON);
                fluids.fillFluid(0, new FluidStack(Fluids.WATER, 1000), false);
                fluids.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
                helper.assertFalse(fluids.acceptsNormalFluids(), "The Gas Upgrade turns fluids off");
                moved = Ae2TransferCompat.refillStoredFluidTypes(fluids, storage, IActionSource.empty());
                helper.assertValueEqual(fluids.getFluidInSlot(0).getAmount(), 1000, network + "refused water is not refilled");
                helper.assertValueEqual(storage.amount(water), 6000L * DROPLETS_PER_MB, network + "refused water stays in the network");
                helper.assertFalse(moved, network + "a refused fluid doesn't count as moved");
            }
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
