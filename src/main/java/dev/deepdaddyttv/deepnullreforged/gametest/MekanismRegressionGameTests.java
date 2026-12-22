package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.compat.GameTestAsserts;

import dev.deepdaddyttv.deepnullreforged.compat.Stacks;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismCompat;
import dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismTransferCompat;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import mekanism.api.Action;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.gas.Gas;
import mekanism.api.chemical.gas.GasStack;
import mekanism.api.chemical.gas.IGasHandler;
import mekanism.common.capabilities.Capabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

@GameTestHolder(DeepNullReforged.MODID)
@PrefixGameTestTemplate(false)
public final class MekanismRegressionGameTests {
    private MekanismRegressionGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void mekanism_chemical_transfer_pushes_and_refills_only_matching_types(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }
        MekanismChecks.run(helper);
    }

    /** In game: crouch-right-click a Mekanism chemical tank with an empty DampNull fills its selected gas tank. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void crouch_click_on_a_mekanism_chemical_tank_fills_an_empty_dampnull(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }
        MekanismChecks.chemicalTankCrouchClick(helper);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void retained_gas_capabilities_share_held_item_state(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }
        MekanismChecks.retainedHeldGasHandlers(helper);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void retained_gas_capabilities_share_dock_state(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }
        MekanismChecks.retainedDockGasHandlers(helper);
    }

    /** Kept in its own class so Mekanism types only load when Mekanism is installed. */
    private static final class MekanismChecks {
        private static void retainedHeldGasHandlers(GameTestHelper helper) {
            var stack = gasDampNull(helper);
            GasStack gas = hydrogen(1_000L);
            IGasHandler first = stack.getCapability(Capabilities.GAS_HANDLER_CAPABILITY).orElse(null);
            IGasHandler second = stack.getCapability(Capabilities.GAS_HANDLER_CAPABILITY).orElse(null);
            GameTestAsserts.assertTrue(helper, first != null && second != null, "Gas-upgraded DampNull must expose gas capabilities");
            first.insertChemical(0, gas, Action.EXECUTE);
            second.insertChemical(0, gas, Action.EXECUTE);
            GameTestAsserts.assertValueEqual(helper,
                    new DeepNullInventory(DeepNullTier.REDSTONE, stack, helper.getLevel().registryAccess(), null).getChemicalInSlot(0).amount(),
                    2_000L, "Gas after two retained handlers each filled 1,000");
            first.extractChemical(0, 2_000L, Action.EXECUTE);
            GameTestAsserts.assertTrue(helper, second.extractChemical(0, 2_000L, Action.EXECUTE).isEmpty(),
                    "Retained gas handlers must not duplicate drained contents");
            helper.succeed();
        }

        private static void retainedDockGasHandlers(GameTestHelper helper) {
            var pos = new net.minecraft.core.BlockPos(1, 1, 1);
            helper.setBlock(pos, dev.deepdaddyttv.deepnullreforged.registry.ModBlocks.DEEP_NULL_DOCK.get());
            var dock = (dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity)
                    helper.getLevel().getBlockEntity(helper.absolutePos(pos));
            dock.setStoredDeepNull(gasDampNull(helper));
            GasStack gas = hydrogen(1_000L);
            IGasHandler north = dock.getCapability(Capabilities.GAS_HANDLER_CAPABILITY, net.minecraft.core.Direction.NORTH).orElse(null);
            IGasHandler south = dock.getCapability(Capabilities.GAS_HANDLER_CAPABILITY, net.minecraft.core.Direction.SOUTH).orElse(null);
            GameTestAsserts.assertTrue(helper, north != null && south != null, "A docked gas DampNull must expose gas on its sides");
            north.insertChemical(0, gas, Action.EXECUTE);
            south.insertChemical(0, gas, Action.EXECUTE);
            GameTestAsserts.assertValueEqual(helper, dock.createInventory().getChemicalInSlot(0).amount(), 2_000L,
                    "Gas after two dock sides each filled 1,000");
            dock.removeStoredDeepNull();
            GameTestAsserts.assertTrue(helper, north.extractChemical(0, 2_000L, Action.EXECUTE).isEmpty(),
                    "A retained dock handler must stop exposing a removed Null");
            helper.succeed();
        }

        private static net.minecraft.world.item.ItemStack gasDampNull(GameTestHelper helper) {
            var stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
            new DeepNullInventory(DeepNullTier.REDSTONE, stack, helper.getLevel().registryAccess(), null).getUpgradeHandler()
                    .setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
            return stack;
        }

        private static GasStack hydrogen(long amount) {
            return new GasStack(MekanismAPI.gasRegistry().getValue(new net.minecraft.resources.ResourceLocation("mekanism", "hydrogen")), amount);
        }

        private static void chemicalTankCrouchClick(GameTestHelper helper) {
            var level = helper.getLevel();
            var player = DeepNullGameTestSupport.fakePlayer(helper);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 4.5D)));
            var floorRel = new net.minecraft.core.BlockPos(2, 0, 2);
            helper.setBlock(floorRel, net.minecraft.world.level.block.Blocks.STONE);
            helper.setBlock(floorRel.above(), net.minecraft.world.level.block.Blocks.AIR);
            helper.setBlock(floorRel.above(2), net.minecraft.world.level.block.Blocks.AIR);
            helper.setBlock(floorRel.above(), net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(
                    new net.minecraft.resources.ResourceLocation("mekanism", "ultimate_chemical_tank")));
            var tankPos = helper.absolutePos(floorRel.above());
            var tile = level.getBlockEntity(tankPos);
            GameTestAsserts.assertTrue(helper, tile != null, "The chemical tank is placed, found " + level.getBlockState(tankPos));
            mekanism.api.chemical.gas.IGasTank gasTank = MekanismCompat.chemicalTankGasTank(tile);
            GameTestAsserts.assertTrue(helper, gasTank != null, "The chemical tank has a gas tank");
            gasTank.setStack(new GasStack(MekanismAPI.gasRegistry().getValue(new net.minecraft.resources.ResourceLocation("mekanism", "hydrogen")), 64_000L));
            GameTestAsserts.assertValueEqual(helper, gasTank.getStored(), 64_000L, "The tank holds 64,000 mB of hydrogen");

            var dampNull = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.GOLD).backingStack();
            GameTestAsserts.assertTrue(helper, dev.deepdaddyttv.deepnullreforged.inventory.UpgradeInstall.tryInstall(dampNull,
                    DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS), level.registryAccess(), false), "Gas Upgrade installed");
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, dampNull);
            player.setShiftKeyDown(true);
            var result = player.gameMode.useItemOn(player, level, dampNull, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(tankPos).add(0, 0, 0.5D), net.minecraft.core.Direction.SOUTH, tankPos, false));
            player.setShiftKeyDown(false);
            var after = new DeepNullInventory(DeepNullTier.GOLD, player.getMainHandItem(), level.registryAccess(), null);
            GameTestAsserts.assertTrue(helper, after.getChemicalInSlot(0).amount() > 0,
                    "The empty DampNull's selected tank fills with hydrogen (result " + result + ", selected " + after.getSelectedSlot() + ")");
            helper.succeed();
        }

        private static void run(GameTestHelper helper) {
            List<Gas> gases = new ArrayList<>(2);
            for (Gas gas : MekanismAPI.gasRegistry().getValues()) {
                if (!gas.isEmptyType()) {
                    gases.add(gas);
                }
                if (gases.size() >= 2) {
                    break;
                }
            }
            GameTestAsserts.assertTrue(helper, gases.size() >= 2, "Mekanism gas registry should expose at least two non-empty gases for integration tests");

            GasStack firstChemical = new GasStack(gases.get(0), 1_000L);
            GasStack secondChemical = new GasStack(gases.get(1), 800L);
            StoredChemical storedFirst = MekanismCompat.fromChemicalStack(firstChemical);
            StoredChemical storedSecond = MekanismCompat.fromChemicalStack(secondChemical);

            DeepNullInventory pushInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
            pushInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
            pushInventory.fillChemical(storedFirst, false);

            TestGasHandler pushTarget = new TestGasHandler(2, 10_000L);
            GameTestAsserts.assertTrue(helper, MekanismTransferCompat.moveChemicalsToTarget(pushInventory, pushTarget), "Mekanism push should move stored chemicals into the target");
            GameTestAsserts.assertValueEqual(helper, pushTarget.getChemicalInTank(0).getAmount(), 1_000L, "Chemical target should receive the stored chemical");

            DeepNullInventory refillInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
            refillInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
            refillInventory.fillChemical(Stacks.copyWithAmount(storedFirst, 500L), false);

            TestGasHandler refillTarget = new TestGasHandler(2, 10_000L);
            refillTarget.setChemicalInTank(0, secondChemical);
            refillTarget.setChemicalInTank(1, new GasStack(firstChemical, 600L));

            GameTestAsserts.assertTrue(helper, MekanismTransferCompat.moveChemicalsFromTarget(refillInventory, refillTarget), "Mekanism refill should pull matching stored chemicals");
            GameTestAsserts.assertValueEqual(helper, refillInventory.getChemicalInSlot(0).amount(), 1_100L, "Matching chemical should be refilled into the DampNull");
            GameTestAsserts.assertValueEqual(helper, refillTarget.getChemicalInTank(1).getAmount(), 0L, "Matching chemical should be drained from the source handler");
            // A second gas goes into the next empty tank, so the DampNull keeps taking gas once its first tank is used.
            int secondSlot = refillInventory.findMatchingChemicalSlot(storedSecond);
            GameTestAsserts.assertTrue(helper, secondSlot > 0, "The second gas goes into another tank, found slot " + secondSlot);
            GameTestAsserts.assertValueEqual(helper, refillInventory.getChemicalInSlot(secondSlot).amount(), 800L, "All of the second gas was taken");
            GameTestAsserts.assertValueEqual(helper, refillTarget.getChemicalInTank(0).getAmount(), 0L, "The second gas is drained from the source handler");

            // A DampNull with its empty gas tank selected fills that tank from a Mekanism tank.
            DeepNullInventory emptyInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
            emptyInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
            emptyInventory = new DeepNullInventory(DeepNullTier.REDSTONE, emptyInventory.backingStack(), helper.getLevel().registryAccess(), null);
            emptyInventory.setSelectedSlot(0);
            TestGasHandler fullTank = new TestGasHandler(1, 10_000L);
            fullTank.setChemicalInTank(0, firstChemical.copy());
            GameTestAsserts.assertTrue(helper, MekanismTransferCompat.moveChemicalsFromTarget(emptyInventory, fullTank), "The selected empty tank fills from the Mekanism tank");
            GameTestAsserts.assertValueEqual(helper, emptyInventory.getChemicalInSlot(0).amount(), 1_000L, "All 1000 of the gas went into the selected tank");
            helper.succeed();
        }
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void chemical_upgrade_installs_into_every_dampnull_tier(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }
        for (DeepNullTier tier : DeepNullTier.values()) {
            net.minecraft.world.item.ItemStack dampNull = DeepNullGameTestSupport.dampNullInventory(helper, tier).backingStack();
            GameTestAsserts.assertTrue(helper, dev.deepdaddyttv.deepnullreforged.inventory.UpgradeInstall.tryInstall(dampNull,
                            DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS), helper.getLevel().registryAccess(), false),
                    "The Gas Upgrade installs into the " + tier + " DampNull");
        }
        helper.succeed();
    }

    private static final class TestGasHandler implements IGasHandler {
        private final List<GasStack> contents;
        private final long capacity;

        private TestGasHandler(int tanks, long capacity) {
            this.capacity = capacity;
            this.contents = new ArrayList<>(tanks);
            for (int i = 0; i < tanks; i++) {
                contents.add(GasStack.EMPTY);
            }
        }

        @Override
        public int getTanks() {
            return contents.size();
        }

        @Override
        public GasStack getChemicalInTank(int tank) {
            return contents.get(tank).copy();
        }

        @Override
        public void setChemicalInTank(int tank, GasStack stack) {
            contents.set(tank, stack.copy());
        }

        @Override
        public long getTankCapacity(int tank) {
            return capacity;
        }

        @Override
        public boolean isValid(int tank, GasStack stack) {
            return !stack.isEmpty();
        }

        @Override
        public GasStack insertChemical(int tank, GasStack stack, Action action) {
            if (stack.isEmpty()) {
                return GasStack.EMPTY;
            }
            GasStack existing = contents.get(tank);
            if (!existing.isEmpty() && !existing.isTypeEqual(stack)) {
                return stack.copy();
            }
            long space = capacity - existing.getAmount();
            long accepted = Math.min(space, stack.getAmount());
            if (action.execute() && accepted > 0L) {
                contents.set(tank, new GasStack(stack, existing.getAmount() + accepted));
            }
            return accepted >= stack.getAmount() ? GasStack.EMPTY : new GasStack(stack, stack.getAmount() - accepted);
        }

        @Override
        public GasStack extractChemical(int tank, long amount, Action action) {
            GasStack existing = contents.get(tank);
            long extracted = Math.min(amount, existing.getAmount());
            if (extracted <= 0L) {
                return GasStack.EMPTY;
            }
            if (action.execute()) {
                long remaining = existing.getAmount() - extracted;
                contents.set(tank, remaining <= 0L ? GasStack.EMPTY : new GasStack(existing, remaining));
            }
            return new GasStack(existing, extracted);
        }
    }
}
