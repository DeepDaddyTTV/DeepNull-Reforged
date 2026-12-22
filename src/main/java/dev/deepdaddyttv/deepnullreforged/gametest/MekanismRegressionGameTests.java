package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismCompat;
import dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismTransferCompat;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import mekanism.api.Action;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.gas.Gas;
import mekanism.api.chemical.gas.GasStack;
import mekanism.api.chemical.gas.IGasHandler;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Registered from DeepNullReforged only when Mekanism is present. It has no GameTestHolder annotation because Forge
 * loads every holder class, and this one cannot be loaded without Mekanism on the classpath.
 * Mekanism 10.4 keeps gases in their own registry, so the Gas Upgrade moves gases.
 */
@PrefixGameTestTemplate(false)
public final class MekanismRegressionGameTests {
    private MekanismRegressionGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, templateNamespace = DeepNullReforged.MODID)
    public static void retained_gas_capabilities_share_held_item_state(GameTestHelper helper) {
        var stack = gasDampNull(helper);
        GasStack gas = hydrogen(1_000L);
        IGasHandler first = stack.getCapability(MekanismCompat.GAS_HANDLER).orElse(null);
        IGasHandler second = stack.getCapability(MekanismCompat.GAS_HANDLER).orElse(null);
        helper.assertTrue(first != null && second != null, "Gas-upgraded DampNull must expose gas capabilities");
        first.insertChemical(0, gas, Action.EXECUTE);
        second.insertChemical(0, gas, Action.EXECUTE);
        DeepNullGameTestSupport.assertValueEqual(helper,
                new DeepNullInventory(DeepNullTier.REDSTONE, stack, helper.getLevel().registryAccess(), null).getChemicalInSlot(0).amount(),
                2_000L, "Gas after two retained handlers each filled 1,000");
        first.extractChemical(0, 2_000L, Action.EXECUTE);
        helper.assertTrue(second.extractChemical(0, 2_000L, Action.EXECUTE).isEmpty(),
                "Retained gas handlers must not duplicate drained contents");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, templateNamespace = DeepNullReforged.MODID)
    public static void retained_gas_capabilities_share_dock_state(GameTestHelper helper) {
        var pos = new net.minecraft.core.BlockPos(1, 1, 1);
        helper.setBlock(pos, dev.deepdaddyttv.deepnullreforged.registry.ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity)
                helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        dock.setStoredDeepNull(gasDampNull(helper));
        GasStack gas = hydrogen(1_000L);
        IGasHandler north = dock.getCapability(MekanismCompat.GAS_HANDLER, net.minecraft.core.Direction.NORTH).orElse(null);
        IGasHandler south = dock.getCapability(MekanismCompat.GAS_HANDLER, net.minecraft.core.Direction.SOUTH).orElse(null);
        helper.assertTrue(north != null && south != null, "A docked gas DampNull must expose gas on its sides");
        north.insertChemical(0, gas, Action.EXECUTE);
        south.insertChemical(0, gas, Action.EXECUTE);
        DeepNullGameTestSupport.assertValueEqual(helper, dock.createInventory().getChemicalInSlot(0).amount(), 2_000L,
                "Gas after two dock sides each filled 1,000");
        dock.removeStoredDeepNull();
        helper.assertTrue(north.extractChemical(0, 2_000L, Action.EXECUTE).isEmpty(),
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, templateNamespace = DeepNullReforged.MODID)
    public static void mekanism_chemical_transfer_pushes_and_refills_only_matching_types(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }

        List<Gas> gases = new ArrayList<>(2);
        for (Gas gas : MekanismAPI.gasRegistry().getValues()) {
            if (!gas.isEmptyType()) {
                gases.add(gas);
            }
            if (gases.size() >= 2) {
                break;
            }
        }
        helper.assertTrue(gases.size() >= 2, "Mekanism gas registry should expose at least two non-empty gases for integration tests");

        GasStack firstGas = new GasStack(gases.get(0), 1_000L);
        GasStack secondGas = new GasStack(gases.get(1), 800L);
        StoredChemical storedFirst = MekanismCompat.fromGasStack(firstGas);
        StoredChemical storedSecond = MekanismCompat.fromGasStack(secondGas);

        DeepNullInventory pushInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        pushInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
        pushInventory.fillChemical(storedFirst, false);

        IGasHandler pushTarget = FakeGasHandler.create(2, 10_000L);
        helper.assertTrue(MekanismTransferCompat.moveChemicalsToTarget(pushInventory, pushTarget), "Mekanism push should move stored gases into the target");
        DeepNullGameTestSupport.assertValueEqual(helper, pushTarget.getChemicalInTank(0).getAmount(), 1_000L, "Gas target should receive the stored gas");

        DeepNullInventory refillInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        refillInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
        refillInventory.fillChemical(storedFirst.copyWithAmount(500L), false);

        IGasHandler refillTarget = FakeGasHandler.create(2, 10_000L);
        refillTarget.setChemicalInTank(0, secondGas);
        refillTarget.setChemicalInTank(1, new GasStack(firstGas, 600L));

        helper.assertTrue(MekanismTransferCompat.moveChemicalsFromTarget(refillInventory, refillTarget), "Mekanism refill should pull matching stored gases");
        DeepNullGameTestSupport.assertValueEqual(helper, refillInventory.getChemicalInSlot(0).amount(), 1_100L, "Matching gas should be refilled into the DampNull");
        DeepNullGameTestSupport.assertValueEqual(helper, refillTarget.getChemicalInTank(1).getAmount(), 0L, "Matching gas should be drained from the source handler");
        // A second gas goes into the next empty tank, so the DampNull keeps taking gas once its first tank is used.
        int secondSlot = refillInventory.findMatchingChemicalSlot(storedSecond);
        helper.assertTrue(secondSlot > 0, "The second gas goes into another tank, found slot " + secondSlot);
        DeepNullGameTestSupport.assertValueEqual(helper, refillInventory.getChemicalInSlot(secondSlot).amount(), 800L, "All of the second gas was taken");
        DeepNullGameTestSupport.assertValueEqual(helper, refillTarget.getChemicalInTank(0).getAmount(), 0L, "The second gas is drained from the source handler");
        // A DampNull with its empty gas tank selected fills that tank from a Mekanism tank.
        DeepNullInventory emptyInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        emptyInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
        emptyInventory = new DeepNullInventory(DeepNullTier.REDSTONE, emptyInventory.backingStack(), helper.getLevel().registryAccess(), null);
        emptyInventory.setSelectedSlot(0);
        IGasHandler fullTank = FakeGasHandler.create(1, 10_000L);
        fullTank.setChemicalInTank(0, firstGas.copy());
        helper.assertTrue(MekanismTransferCompat.moveChemicalsFromTarget(emptyInventory, fullTank), "The selected empty tank fills from the Mekanism tank");
        DeepNullGameTestSupport.assertValueEqual(helper, emptyInventory.getChemicalInSlot(0).amount(), 1_000L, "All 1000 of the gas went into the selected tank");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, templateNamespace = DeepNullReforged.MODID)
    public static void chemical_upgrade_installs_into_every_dampnull_tier(GameTestHelper helper) {
        for (DeepNullTier tier : DeepNullTier.values()) {
            net.minecraft.world.item.ItemStack dampNull = DeepNullGameTestSupport.dampNullInventory(helper, tier).backingStack();
            helper.assertTrue(dev.deepdaddyttv.deepnullreforged.inventory.UpgradeInstall.tryInstall(dampNull,
                            DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS), helper.getLevel().registryAccess(), false),
                    "The Gas Upgrade installs into the " + tier + " DampNull");
        }
        helper.succeed();
    }

    /** In game: crouch-right-click a Mekanism chemical tank with an empty DampNull fills its selected gas tank. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, templateNamespace = DeepNullReforged.MODID)
    public static void crouch_click_on_a_mekanism_chemical_tank_fills_an_empty_dampnull(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 4.5D)));
        var floorRel = new net.minecraft.core.BlockPos(2, 0, 2);
        helper.setBlock(floorRel, net.minecraft.world.level.block.Blocks.STONE);
        helper.setBlock(floorRel.above(), net.minecraft.world.level.block.Blocks.AIR);
        helper.setBlock(floorRel.above(2), net.minecraft.world.level.block.Blocks.AIR);
        helper.setBlock(floorRel.above(), net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
                new net.minecraft.resources.ResourceLocation("mekanism", "ultimate_chemical_tank")));
        var tankPos = helper.absolutePos(floorRel.above());
        var tile = level.getBlockEntity(tankPos);
        helper.assertTrue(tile != null, "The chemical tank is placed, found " + level.getBlockState(tankPos));
        mekanism.api.chemical.gas.IGasTank gasTank = MekanismCompat.chemicalTankGasTank(tile);
        helper.assertTrue(gasTank != null, "The chemical tank has a gas tank");
        gasTank.setStack(new GasStack(MekanismAPI.gasRegistry().getValue(new net.minecraft.resources.ResourceLocation("mekanism", "hydrogen")), 64_000L));
        DeepNullGameTestSupport.assertValueEqual(helper, gasTank.getStored(), 64_000L, "The tank holds 64,000 mB of hydrogen");

        var dampNull = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.GOLD).backingStack();
        helper.assertTrue(dev.deepdaddyttv.deepnullreforged.inventory.UpgradeInstall.tryInstall(dampNull,
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS), level.registryAccess(), false), "Gas Upgrade installed");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, dampNull);
        player.setShiftKeyDown(true);
        var result = player.gameMode.useItemOn(player, level, dampNull, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(tankPos).add(0, 0, 0.5D), net.minecraft.core.Direction.SOUTH, tankPos, false));
        player.setShiftKeyDown(false);
        var after = new DeepNullInventory(DeepNullTier.GOLD, player.getMainHandItem(), level.registryAccess(), null);
        helper.assertTrue(after.getChemicalInSlot(0).amount() > 0,
                "The empty DampNull's selected tank fills with hydrogen (result " + result + ", selected " + after.getSelectedSlot() + ")");
        helper.succeed();
    }

    /** Simple multi-tank gas handler standing in for a Mekanism machine or tank. */
    private static final class FakeGasHandler implements IGasHandler {
        private final GasStack[] tanks;
        private final long capacity;

        /**
         * Typed as the interface so this class never names FakeGasHandler in a place the verifier checks.
         * Forge loads every GameTest holder class, even when Mekanism is absent.
         */
        static IGasHandler create(int tanks, long capacity) {
            return new FakeGasHandler(tanks, capacity);
        }

        private FakeGasHandler(int tanks, long capacity) {
            this.tanks = new GasStack[tanks];
            this.capacity = capacity;
            for (int i = 0; i < tanks; i++) {
                this.tanks[i] = GasStack.EMPTY;
            }
        }

        @Override
        public int getTanks() {
            return tanks.length;
        }

        @Override
        public GasStack getChemicalInTank(int tank) {
            return tanks[tank];
        }

        @Override
        public void setChemicalInTank(int tank, GasStack stack) {
            tanks[tank] = stack.copy();
        }

        @Override
        public long getTankCapacity(int tank) {
            return capacity;
        }

        @Override
        public boolean isValid(int tank, GasStack stack) {
            return tanks[tank].isEmpty() || tanks[tank].isTypeEqual(stack);
        }

        @Override
        public GasStack insertChemical(int tank, GasStack stack, Action action) {
            if (stack.isEmpty() || !isValid(tank, stack)) {
                return stack;
            }
            long accepted = Math.min(stack.getAmount(), capacity - tanks[tank].getAmount());
            if (accepted <= 0L) {
                return stack;
            }
            if (action.execute()) {
                tanks[tank] = new GasStack(stack, tanks[tank].getAmount() + accepted);
            }
            return accepted == stack.getAmount() ? GasStack.EMPTY : new GasStack(stack, stack.getAmount() - accepted);
        }

        @Override
        public GasStack extractChemical(int tank, long amount, Action action) {
            GasStack current = tanks[tank];
            if (current.isEmpty() || amount <= 0L) {
                return GasStack.EMPTY;
            }
            long extracted = Math.min(amount, current.getAmount());
            if (action.execute()) {
                long left = current.getAmount() - extracted;
                tanks[tank] = left <= 0L ? GasStack.EMPTY : new GasStack(current, left);
            }
            return new GasStack(current, extracted);
        }
    }
}
