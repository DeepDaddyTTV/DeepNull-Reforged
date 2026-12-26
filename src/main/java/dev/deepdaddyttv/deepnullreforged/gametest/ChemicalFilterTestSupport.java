package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.DockSideMode;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity;
import dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismCompat;
import dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismTransferCompat;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterEntry;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterList;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import mekanism.api.Action;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.transmitter.TileEntityPressurizedTube;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.function.Consumer;

// Loaded only when Mekanism is installed, never by a base-only server.
final class ChemicalFilterTestSupport {
    private static final DeepNullTier TIER = DeepNullTier.EMERALD;
    private static final BlockPos DOCK = new BlockPos(3, 1, 3);

    private ChemicalFilterTestSupport() {
    }

    // ---- helpers ----

    private static ChemicalStack hydrogen(long amount) {
        return new ChemicalStack(MekanismChemicals.HYDROGEN, amount);
    }

    private static ChemicalStack oxygen(long amount) {
        return new ChemicalStack(MekanismChemicals.OXYGEN, amount);
    }

    private static ChemicalStack chlorine(long amount) {
        return new ChemicalStack(MekanismChemicals.CHLORINE, amount);
    }

    private static FilterEntry entry(ChemicalStack stack) {
        return FilterEntry.of(MekanismCompat.fromChemicalStack(stack));
    }

    /** Hydrogen allowed, oxygen blocked, chlorine discarded. */
    private static void threeLists(DeepNullInventory inventory) {
        inventory.setFilterEntry(FilterList.ALLOWED, 0, entry(hydrogen(1)));
        inventory.setFilterEntry(FilterList.BLOCKED, 0, entry(oxygen(1)));
        inventory.setFilterEntry(FilterList.DISCARDED, 0, entry(chlorine(1)));
    }

    private static DeepNullInventory open(GameTestHelper helper, ItemStack stack) {
        return new DeepNullInventory(TIER, stack, helper.getLevel().registryAccess(), null);
    }

    private static ItemStack dampNull(GameTestHelper helper, Consumer<DeepNullInventory> setup) {
        ItemStack stack = DeepNullGameTestSupport.dampNullStack(TIER);
        for (DeepNullUpgradeType type : new DeepNullUpgradeType[] {DeepNullUpgradeType.FILTER, DeepNullUpgradeType.GAS}) {
            helper.assertTrue(open(helper, stack).getUpgradeHandler().insertItem(type.slot(), DeepNullGameTestSupport.upgradeStack(type), false).isEmpty(),
                    "The DampNull takes the " + type + " upgrade");
        }
        setup.accept(open(helper, stack));
        return stack;
    }

    private static DeepNullDockBlockEntity dock(GameTestHelper helper, BlockPos pos, ItemStack docked) {
        helper.setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        dock.setStoredDeepNull(docked);
        return dock;
    }

    private static IChemicalHandler chemicals(GameTestHelper helper, BlockPos pos, Direction side) {
        return helper.getLevel().getCapability(Capabilities.CHEMICAL.block(), helper.absolutePos(pos), side);
    }

    private static Block mekanism(String name) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mekanism", name));
        if (block == net.minecraft.world.level.block.Blocks.AIR) {
            throw new IllegalStateException("Mekanism has no block " + name);
        }
        return block;
    }

    /** A real Mekanism tank that gives and takes on every side, holding the chemical. */
    private static TileEntityChemicalTank tank(GameTestHelper helper, BlockPos pos, ChemicalStack contents) {
        helper.setBlock(pos, mekanism("basic_chemical_tank"));
        var tile = (TileEntityChemicalTank) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        var sides = tile.getConfig().getConfig(TransmissionType.CHEMICAL);
        for (RelativeSide side : RelativeSide.values()) {
            sides.setDataType(DataType.INPUT_OUTPUT, side);
        }
        helper.getLevel().invalidateCapabilities(helper.absolutePos(pos));
        tile.getChemicalTank().setStack(contents);
        return tile;
    }

    private static long stored(DeepNullDockBlockEntity dock, Holder<Chemical> chemical) {
        return stored(dock.createInventory(), chemical);
    }

    private static long stored(DeepNullInventory inventory, Holder<Chemical> chemical) {
        long total = 0;
        for (int slot = 0; slot < inventory.getFluidSlotCount(); slot++) {
            var stack = inventory.getChemicalInSlot(slot);
            total += stack.chemicalId().equals(chemical.getRegisteredName()) ? stack.amount() : 0;
        }
        return total;
    }

    private static void assertOnlyHydrogen(GameTestHelper helper, DeepNullDockBlockEntity dock, long amount) {
        helper.assertValueEqual(stored(dock, MekanismChemicals.HYDROGEN), amount, "Allowed hydrogen is stored");
        helper.assertValueEqual(stored(dock, MekanismChemicals.OXYGEN), 0L, "Blocked oxygen is not");
        helper.assertValueEqual(stored(dock, MekanismChemicals.CHLORINE), 0L, "Discarded chlorine is not");
    }

    // ---- tests ----

    static void dockedLists(GameTestHelper helper) {
        var dock = dock(helper, DOCK, dampNull(helper, ChemicalFilterTestSupport::threeLists));
        IChemicalHandler handler = chemicals(helper, DOCK, Direction.WEST);
        helper.assertTrue(handler.isValid(0, hydrogen(1)) && handler.isValid(0, chlorine(1)), "Tubes are told it takes both");
        helper.assertFalse(handler.isValid(0, oxygen(1)), "but not oxygen");
        helper.assertTrue(handler.insertChemical(chlorine(500), Action.SIMULATE).isEmpty(), "A simulated insert says so too");
        helper.assertTrue(handler.insertChemical(hydrogen(500), Action.EXECUTE).isEmpty(), "Hydrogen goes in");
        helper.assertValueEqual(handler.insertChemical(oxygen(500), Action.EXECUTE).getAmount(), 500L, "Oxygen is refused");
        helper.assertTrue(handler.insertChemical(chlorine(500), Action.EXECUTE).isEmpty(), "Chlorine goes in");
        helper.assertTrue(handler.insertChemical(0, chlorine(500), Action.EXECUTE).isEmpty(), "also when aimed at a full tank");
        assertOnlyHydrogen(helper, dock, 500L);
        dock.createInventory().setFilterOthersAllowed(false);
        ChemicalStack ethene = new ChemicalStack(MekanismChemicals.ETHENE, 500);
        helper.assertValueEqual(handler.insertChemical(ethene, Action.EXECUTE).getAmount(), 500L, "Unlisted: Block keeps ethene out");
        helper.assertValueEqual(handler.insertChemical(chlorine(500), Action.EXECUTE).getAmount(), 500L, "and chlorine, which is refused and not destroyed");
        helper.assertValueEqual(handler.insertChemical(0, chlorine(500), Action.EXECUTE).getAmount(), 500L, "also when aimed at a tank");
        helper.assertFalse(handler.isValid(0, chlorine(1)), "Tubes are told it doesn't fit");
        dock.createInventory().setFilterEntry(FilterList.ALLOWED, 1, entry(chlorine(1)));
        helper.assertTrue(handler.insertChemical(chlorine(500), Action.EXECUTE).isEmpty(), "Allowed and Discarded: chlorine goes in");
        helper.assertValueEqual(stored(dock, MekanismChemicals.CHLORINE), 0L, "and is destroyed");
        dock.createInventory().setFilterOthersAllowed(true);
        helper.assertTrue(handler.insertChemical(ethene, Action.EXECUTE).isEmpty(), "Unlisted: Allow lets it in");
        helper.assertValueEqual(stored(dock, MekanismChemicals.ETHENE), 500L, "and it is stored");
        helper.succeed();
    }

    static void lockedSwallowsNothing(GameTestHelper helper) {
        dock(helper, DOCK, dampNull(helper, inventory -> {
            threeLists(inventory);
            inventory.setTransferLocked(true);
        }));
        helper.assertValueEqual(chemicals(helper, DOCK, Direction.WEST).insertChemical(chlorine(500), Action.EXECUTE).getAmount(), 500L, "The chlorine survives");
        helper.succeed();
    }

    /** One tank, tube and dock per chemical, in three rows. */
    static void tube(GameTestHelper helper) {
        ChemicalStack[] contents = {hydrogen(4_000), oxygen(4_000), chlorine(4_000)};
        TileEntityChemicalTank[] tanks = new TileEntityChemicalTank[contents.length];
        DeepNullDockBlockEntity[] docks = new DeepNullDockBlockEntity[contents.length];
        for (int row = 0; row < contents.length; row++) {
            BlockPos tankPos = new BlockPos(1, 1, 1 + row * 2);
            tanks[row] = tank(helper, tankPos, contents[row]);
            helper.setBlock(tankPos.east(), mekanism("basic_pressurized_tube"));
            docks[row] = dock(helper, tankPos.east(2), dampNull(helper, ChemicalFilterTestSupport::threeLists));
            // The tank pushes into the tube by itself, as with Mekanism's Auto-Eject turned on.
            tanks[row].getConfig().getConfig(TransmissionType.CHEMICAL).setEjecting(true);
        }
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(tanks[0].getChemicalTank().isEmpty(), "Hydrogen leaves its tank, left " + tanks[0].getChemicalTank().getStored());
                    helper.assertTrue(tanks[2].getChemicalTank().isEmpty(), "Chlorine leaves its tank, left " + tanks[2].getChemicalTank().getStored());
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    // Mekanism can leave a last millibucket in the tube.
                    long arrived = stored(docks[0], MekanismChemicals.HYDROGEN);
                    helper.assertTrue(arrived >= 3_900L, "Hydrogen arrives, found " + arrived);
                    helper.assertValueEqual(arrived + inTube(helper, 0), 4_000L, "No hydrogen is lost");
                    assertOnlyHydrogen(helper, docks[1], 0L);
                    assertOnlyHydrogen(helper, docks[2], 0L);
                    helper.assertValueEqual(tanks[1].getChemicalTank().getStored() + inTube(helper, 1), 4_000L, "No oxygen is lost: it waits in the tank and tube");
                })
                .thenSucceed();
    }

    /** Two rows with chlorine on Discarded and Unlisted on Block: only the DampNull that also allows it destroys it. */
    static void tubeKeptOut(GameTestHelper helper) {
        TileEntityChemicalTank[] tanks = new TileEntityChemicalTank[2];
        DeepNullDockBlockEntity[] docks = new DeepNullDockBlockEntity[2];
        for (int row = 0; row < 2; row++) {
            boolean allowed = row == 1;
            BlockPos tankPos = new BlockPos(1, 1, 1 + row * 2);
            tanks[row] = tank(helper, tankPos, chlorine(4_000));
            helper.setBlock(tankPos.east(), mekanism("basic_pressurized_tube"));
            docks[row] = dock(helper, tankPos.east(2), dampNull(helper, inventory -> {
                inventory.setFilterEntry(FilterList.DISCARDED, 0, entry(chlorine(1)));
                if (allowed) {
                    inventory.setFilterEntry(FilterList.ALLOWED, 0, entry(chlorine(1)));
                }
                inventory.setFilterOthersAllowed(false);
            }));
            tanks[row].getConfig().getConfig(TransmissionType.CHEMICAL).setEjecting(true);
        }
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(tanks[1].getChemicalTank().isEmpty(),
                        "Allowed chlorine leaves its tank, left " + tanks[1].getChemicalTank().getStored()))
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertValueEqual(tanks[0].getChemicalTank().getStored() + inTube(helper, 0), 4_000L, "Chlorine that is kept out waits in the tank and tube");
                    helper.assertValueEqual(stored(docks[0], MekanismChemicals.CHLORINE), 0L, "The first DampNull stores none");
                    helper.assertValueEqual(stored(docks[1], MekanismChemicals.CHLORINE), 0L, "Neither does the second, which destroys it");
                })
                .thenSucceed();
    }

    private static long inTube(GameTestHelper helper, int row) {
        var tube = helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(2, 1, 1 + row * 2)));
        return ((TileEntityPressurizedTube) tube).getTransmitter().getBufferWithFallback().getAmount();
    }

    /** One DampNull discards chlorine, a lower one stores it: it is stored while there is room, then destroyed. */
    static void controllerOrder(GameTestHelper helper) {
        var discarding = dock(helper, DOCK, dampNull(helper, ChemicalFilterTestSupport::threeLists));
        var storing = dock(helper, DOCK.south(2), dampNull(helper, inventory -> {
            inventory.setFilterEntry(FilterList.ALLOWED, 0, entry(chlorine(1)));
            inventory.setFilterOthersAllowed(false);
        }));
        BlockPos controllerPos = DOCK.west();
        helper.setBlock(controllerPos, ModBlocks.NULL_CONTROLLER.get());
        var controller = (NullControllerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(controllerPos));
        controller.link(discarding.getBlockPos());
        controller.link(storing.getBlockPos());
        controller.setPriority(discarding.getBlockPos(), 5);

        IChemicalHandler shared = chemicals(helper, controllerPos, Direction.WEST);
        helper.assertTrue(shared.insertChemical(chlorine(500), Action.SIMULATE).isEmpty(), "A simulated insert takes chlorine");
        helper.assertValueEqual(stored(storing, MekanismChemicals.CHLORINE), 0L, "and changes nothing");
        helper.assertTrue(shared.insertChemical(chlorine(500), Action.EXECUTE).isEmpty(), "A real one takes it too");
        helper.assertTrue(shared.insertChemical(0, chlorine(500), Action.EXECUTE).isEmpty(), "also when aimed at the discarding DampNull's tank");
        helper.assertValueEqual(stored(storing, MekanismChemicals.CHLORINE), 1_000L, "All of it is stored");
        helper.assertTrue(shared.isValid(0, chlorine(1)), "Tubes are told chlorine fits");
        for (Action action : Action.values()) {
            helper.assertValueEqual(shared.insertChemical(oxygen(500), action).getAmount(), 500L, "Blocked oxygen is refused");
            helper.assertValueEqual(shared.insertChemical(0, oxygen(500), action).getAmount(), 500L, "also when aimed at a tank");
        }

        long capacity = storing.createInventory().getFluidCapacity();
        for (int slot = 0; slot < storing.createInventory().getFluidSlotCount(); slot++) {
            storing.createInventory().setChemicalInSlot(slot, MekanismCompat.fromChemicalStack(chlorine(capacity)));
        }
        for (Action action : new Action[] {Action.SIMULATE, Action.EXECUTE}) {
            helper.assertTrue(shared.insertChemical(chlorine(500), action).isEmpty(), "With no room left it is destroyed");
        }
        assertOnlyHydrogen(helper, discarding, 0L);
        helper.assertValueEqual(shared.extractChemical(chlorine(700), Action.EXECUTE).getAmount(), 700L, "Stored chlorine comes out again");
        controller.setMayExtract(storing.getBlockPos(), false);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(shared.extractChemical(chlorine(700), Action.EXECUTE).isEmpty(), "but not from a Null it may only fill");
            controller.unlink(discarding.getBlockPos());
            helper.runAfterDelay(2, () -> {
                helper.assertValueEqual(shared.insertChemical(chlorine(1_000), Action.SIMULATE).getAmount(), 300L, "Without the discarding DampNull only the free 700 fit");
                helper.assertValueEqual(shared.insertChemical(chlorine(1_000), Action.EXECUTE).getAmount(), 300L, "really too");
                helper.succeed();
            });
        });
    }

    /** A full DampNull drains nothing, one with a little room takes just that, and a Transfer Rate holds. */
    static void pullWithoutRoom(GameTestHelper helper) {
        var dock = dock(helper, DOCK, dampNull(helper, unused -> { }));
        var tank = tank(helper, DOCK.west(), hydrogen(4_000));
        dock.setSideMode(Direction.WEST, DockSideMode.PULL);
        BlockPos at = dock.getBlockPos();
        DeepNullInventory inventory = dock.createInventory();
        int capacity = inventory.getFluidCapacity();
        for (int slot = 0; slot < inventory.getFluidSlotCount(); slot++) {
            inventory.fillChemical(slot, MekanismCompat.fromChemicalStack(oxygen(capacity)), false);
        }
        helper.assertValueEqual(dock.pullChemicals(helper.getLevel(), at), 0L, "No tank has room for hydrogen");
        helper.assertValueEqual(tank.getChemicalTank().getStored(), 4_000L, "so it stays");
        inventory = dock.createInventory();
        inventory.setChemicalInSlot(0, MekanismCompat.fromChemicalStack(hydrogen(capacity - 300)));
        helper.assertValueEqual(dock.pullChemicals(helper.getLevel(), at), 300L, "There is room for 300");
        helper.assertValueEqual(tank.getChemicalTank().getStored(), 3_700L, "and only those left the tank");
        helper.succeed();
    }

    /** Pull sides next to tanks of an allowed, a blocked and a discarded chemical, and a Null Controller next to another. */
    static void pullSidesAndController(GameTestHelper helper) {
        var dock = dock(helper, DOCK, dampNull(helper, ChemicalFilterTestSupport::threeLists));
        var chlorineTank = tank(helper, DOCK.west(), chlorine(4_000));
        var hydrogenTank = tank(helper, DOCK.north(), hydrogen(4_000));
        var oxygenTank = tank(helper, DOCK.south(), oxygen(4_000));
        for (Direction side : new Direction[] {Direction.WEST, Direction.NORTH, Direction.SOUTH}) {
            dock.setSideMode(side, DockSideMode.PULL);
        }

        BlockPos controllerPos = DOCK.east(2);
        helper.setBlock(controllerPos, ModBlocks.NULL_CONTROLLER.get());
        var controller = (NullControllerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(controllerPos));
        controller.link(dock.getBlockPos());
        helper.assertTrue(controller.activeDocks().contains(dock), "The dock is on the controller");
        var controllerTank = tank(helper, controllerPos.south(), chlorine(4_000));
        controllerTank.getConfig().getConfig(TransmissionType.CHEMICAL).setEjecting(true);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(chlorineTank.getChemicalTank().isEmpty(), "The Pull side empties the tank of chlorine");
            helper.assertTrue(hydrogenTank.getChemicalTank().isEmpty(), "and the one of hydrogen");
            helper.assertValueEqual(oxygenTank.getChemicalTank().getStored(), 4_000L, "Blocked oxygen stays in its tank");
            assertOnlyHydrogen(helper, dock, 4_000L);
            helper.assertTrue(controllerTank.getChemicalTank().isEmpty(), "The controller takes the chlorine a tank pushes into it");
            helper.succeed();
        });
    }

    static void held(GameTestHelper helper) {
        ItemStack stack = dampNull(helper, ChemicalFilterTestSupport::threeLists);
        IChemicalHandler inHand = stack.getCapability(Capabilities.CHEMICAL.item());
        helper.assertValueEqual(inHand.insertChemical(chlorine(500), Action.EXECUTE).getAmount(), 500L, "A machine filling it keeps its chlorine");
        helper.assertFalse(inHand.isValid(0, chlorine(1)), "and is told it doesn't fit");

        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        for (ChemicalStack contents : new ChemicalStack[] {chlorine(4_000), oxygen(4_000), hydrogen(4_000)}) {
            var tank = tank(helper, DOCK, contents.copy());
            BlockPos at = helper.absolutePos(DOCK);
            player.setPos(at.getX() + 0.5D, at.getY() + 1.0D, at.getZ() + 2.0D);
            player.setShiftKeyDown(true);
            player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(at), Direction.SOUTH, at, false));
            player.setShiftKeyDown(false);
            boolean allowed = contents.is(MekanismChemicals.HYDROGEN);
            helper.assertValueEqual(tank.getChemicalTank().getStored(), allowed ? 0L : 4_000L, "Left in the tank of " + contents);
        }
        helper.assertValueEqual(stored(open(helper, player.getMainHandItem()), MekanismChemicals.HYDROGEN), 4_000L, "Only hydrogen was taken");
        helper.succeed();
    }

    /** A tank that says yes and then takes only part: the rest has to go back in, whatever the filter says by now. */
    static void refusedPush(GameTestHelper helper) {
        DeepNullInventory inventory = open(helper, dampNull(helper, unused -> { }));
        inventory.fillChemical(MekanismCompat.fromChemicalStack(oxygen(1_000)), false);
        inventory.setFilterEntry(FilterList.BLOCKED, 0, entry(oxygen(1)));
        long[] taken = {0L};
        IChemicalHandler shrinking = new IChemicalHandler() {
            @Override
            public int getChemicalTanks() {
                return 1;
            }

            @Override
            public ChemicalStack getChemicalInTank(int tank) {
                return taken[0] == 0L ? ChemicalStack.EMPTY : oxygen(taken[0]);
            }

            @Override
            public void setChemicalInTank(int tank, ChemicalStack stack) {
                taken[0] = stack.getAmount();
            }

            @Override
            public long getChemicalTankCapacity(int tank) {
                return 400L;
            }

            @Override
            public boolean isValid(int tank, ChemicalStack stack) {
                return true;
            }

            @Override
            public ChemicalStack insertChemical(int tank, ChemicalStack stack, Action action) {
                if (taken[0] > 0L) {
                    return stack;
                }
                if (action.simulate()) {
                    return ChemicalStack.EMPTY;
                }
                taken[0] = 400L;
                return stack.copyWithAmount(stack.getAmount() - 400L);
            }

            @Override
            public ChemicalStack extractChemical(int tank, long amount, Action action) {
                return ChemicalStack.EMPTY;
            }
        };
        MekanismTransferCompat.moveChemicalsToTarget(inventory, shrinking);
        helper.assertValueEqual(taken[0], 400L, "The tank took 400");
        helper.assertValueEqual(stored(inventory, MekanismChemicals.OXYGEN), 600L, "The DampNull keeps the other 600");
        helper.succeed();
    }

    /** What the filter screen lists for a tank item on the cursor and for a chemical dragged from JEI. */
    static void entries(GameTestHelper helper) {
        ItemStack tankItem = new ItemStack(mekanism("basic_chemical_tank"));
        ItemStack damp = dampNull(helper, unused -> { });
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().setItem(0, damp);
        DeepNullMenu menu = DeepNullMenu.forItem(1, player.getInventory(), 0, TIER);
        helper.assertTrue(menu.filterEntryFor(tankItem).isEmpty(), "An empty tank stands for nothing");
        tankItem.getCapability(Capabilities.CHEMICAL.item()).insertChemical(chlorine(1_000), Action.EXECUTE);
        FilterEntry held = menu.filterEntryFor(tankItem);
        helper.assertTrue(held.sameTarget(entry(chlorine(1))), "A filled tank stands for its chlorine");
        helper.assertTrue(menu.setFilterEntry(FilterList.DISCARDED, 4, held), "It can be listed");
        helper.assertTrue(FilterEntry.of(MekanismCompat.chemicalFromIngredient(oxygen(1))).sameTarget(entry(oxygen(1))), "So can one from JEI");
        helper.assertTrue(MekanismCompat.chemicalFromIngredient(tankItem).isEmpty(), "Other ingredients aren't chemicals");
        helper.assertTrue(open(helper, player.getInventory().getItem(0)).getFilter().get(FilterList.DISCARDED, 4).sameTarget(held), "and it is saved with the DampNull");
        helper.succeed();
    }

    static void workbenchRecipe(GameTestHelper helper) {
        var recipe = NullWorkbenchRecipes.byId(helper.getLevel(), DeepNullReforged.id("null_workbench/gas_upgrade"));
        helper.assertTrue(recipe != null, "The recipe loads with Mekanism installed");
        BlockPos pos = new BlockPos(1, 1, 1);
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, pos);
        int slot = NullWorkbenchBlockEntity.INPUT_SLOT_START;
        for (var ingredient : recipe.ingredients()) {
            helper.assertFalse(ingredient.stacks().isEmpty(), "Every ingredient exists in Mekanism");
            ItemStack stack = ingredient.stacks().getFirst();
            helper.assertTrue(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("mekanism"), "Found " + stack);
            helper.assertTrue(stack.getCount() <= stack.getMaxStackSize(), "It fits in one slot: " + stack);
            workbench.getItemHandler().setStackInSlot(slot++, stack);
        }
        DeepNullGameTestSupport.tickWorkbench(helper, pos, 80);
        helper.assertTrue(workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).is(ModItems.GAS_UPGRADE.get()), "The Workbench makes it");
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            helper.assertTrue(workbench.getStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START + i).isEmpty(), "and uses the ingredients up");
        }
        helper.succeed();
    }

    /** Turning gas_upgrade off stops chemicals from moving, but what is stored stays until it is allowed again. */
    static void disabledUpgrade(GameTestHelper helper) {
        ItemStack stack = dampNull(helper, inventory -> {
            threeLists(inventory);
            inventory.fillChemical(MekanismCompat.fromChemicalStack(hydrogen(3_000)), false);
        });
        var dock = dock(helper, DOCK, stack);
        var full = tank(helper, DOCK.west(), hydrogen(4_000));
        try {
            DeepNullConfig.setDisabledItemsForTests("gas_upgrade");
            IChemicalHandler handler = chemicals(helper, DOCK, Direction.EAST);
            if (handler != null) {
                helper.assertValueEqual(handler.insertChemical(hydrogen(500), Action.EXECUTE).getAmount(), 500L, "Nothing goes in");
                helper.assertValueEqual(handler.insertChemical(chlorine(500), Action.EXECUTE).getAmount(), 500L, "Discarded chlorine isn't destroyed");
                helper.assertTrue(handler.extractChemical(500L, Action.EXECUTE).isEmpty(), "Nothing comes out");
            }
            MekanismTransferCompat.moveChemicalsToTarget(dock.createInventory(), chemicals(helper, DOCK.west(), Direction.EAST));
            helper.assertValueEqual(full.getChemicalTank().getStored(), 4_000L, "The tank next to it is left alone");

            // Every way of writing the DampNull again, while its Chemical Upgrade is off.
            DeepNullInventory inventory = dock.createInventory();
            helper.assertFalse(inventory.supportsChemicalStorage(), "It holds no chemicals for others");
            helper.assertTrue(NullWorkbenchBlockEntity.holdsAnything(inventory), "A recipe still sees that it isn't empty");
            for (int slot = 0; slot < inventory.getFluidSlotCount(); slot++) {
                helper.assertValueEqual(inventory.fillFluid(slot, new FluidStack(Fluids.WATER, 1_000), false), 0, "No tank takes water instead");
            }
            helper.assertValueEqual(inventory.fillFluid(new FluidStack(Fluids.WATER, 1_000), false), 0, "nor does the DampNull as a whole");
            inventory.setSelectedSlot(1);
            inventory.setFilterOthersAllowed(false);

            // Even with the turned-off card taken out, water goes to another tank.
            DeepNullInventory opened = dock.createInventory();
            ItemStack card = opened.getUpgradeHandler().extractItem(DeepNullUpgradeType.GAS.slot(), 1, false);
            helper.assertTrue(card.is(ModItems.GAS_UPGRADE.get()), "The card comes out");
            opened.fillFluid(new FluidStack(Fluids.WATER, 1_000), false);
            helper.assertTrue(NullWorkbenchBlockEntity.holdsAnything(dock.createInventory()), "The chemicals stay in the DampNull");
            helper.assertFalse(dock.createInventory().getUpgradeHandler().insertItem(DeepNullUpgradeType.GAS.slot(), card, false).isEmpty(), "The card doesn't go back in");
            DeepNullConfig.setDisabledItemsForTests();
            helper.assertTrue(dock.createInventory().getUpgradeHandler().insertItem(DeepNullUpgradeType.GAS.slot(), card, false).isEmpty(), "until it is allowed");
        } finally {
            DeepNullConfig.setDisabledItemsForTests();
        }
        helper.assertValueEqual(stored(dock, MekanismChemicals.HYDROGEN), 3_000L, "Allowed again, all the hydrogen is there");
        helper.assertValueEqual(chemicals(helper, DOCK, Direction.EAST).extractChemical(3_000L, Action.EXECUTE).getAmount(), 3_000L, "and it comes out");
        helper.succeed();
    }
}
