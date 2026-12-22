package dev.deepdaddyttv.deepnullreforged.regression;

import dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import mekanism.api.Action;
import mekanism.api.chemical.gas.Gas;
import mekanism.api.chemical.gas.GasStack;
import mekanism.api.chemical.gas.IGasHandler;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;

/** Runs only with Mekanism loaded (-PincludeMekanismRuntime=true); kept apart so the regressions load without it. */
final class MekanismGasRegression {
    private MekanismGasRegression() {
    }

    @SuppressWarnings("unchecked")
    static void run() {
        // Mekanism registers its capabilities in common setup, which data runs skip; use the handler directly then.
        Capability<IGasHandler> capability = (Capability<IGasHandler>) MekanismSupport.gasCapability();
        Gas hydrogen = Gas.getFromRegistry(new ResourceLocation("mekanism", "hydrogen"));
        check(hydrogen != null && !hydrogen.isEmptyType(), "hydrogen registered");
        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[4].get());
        IGasHandler gas = capability != null ? bag.getCapability(capability).orElseThrow(IllegalStateException::new)
                : (IGasHandler) MekanismSupport.createGasHandler(() -> bag, () -> { });
        check(gas.insertChemical(new GasStack(hydrogen, 400), Action.EXECUTE).getAmount() == 400, "no gas without the Chemical Upgrade");
        check(DeepNullUpgrades.install(bag, DeepNullUpgradeType.GAS), "Chemical Upgrade installs");
        check(gas.insertChemical(new GasStack(hydrogen, 400), Action.EXECUTE).isEmpty(), "gas goes in with the upgrade");
        check(gas.getChemicalInTank(0).isTypeEqual(hydrogen) && gas.getChemicalInTank(0).getAmount() == 400, "gas reads back");
        check("mekanism:hydrogen".equals(((DampNullItem) bag.getItem()).createHandler(bag).gasIn(0)), "stored by id");
        check(gas.extractChemical(0, 150, Action.EXECUTE).getAmount() == 150 && gas.getChemicalInTank(0).getAmount() == 250, "gas comes out");

        // Crouch-click pull from a Mekanism tank: a second gas goes into the next empty tank once the first is used.
        Gas oxygen = Gas.getFromRegistry(new ResourceLocation("mekanism", "oxygen"));
        ItemStack source = new ItemStack(ModContent.DAMP_NULLS[4].get());
        check(DeepNullUpgrades.install(source, DeepNullUpgradeType.GAS), "source Chemical Upgrade installs");
        IGasHandler tank = (IGasHandler) MekanismSupport.createGasHandler(() -> source, () -> { });
        check(tank.insertChemical(new GasStack(oxygen, 800), Action.EXECUTE).isEmpty(), "the source holds oxygen");
        net.minecraft.tileentity.TileEntity tile = org.mockito.Mockito.mock(net.minecraft.tileentity.TileEntity.class);
        org.mockito.Mockito.doReturn(net.minecraftforge.common.util.LazyOptional.of(() -> tank)).when(tile)
                .getCapability(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler storage = ((DampNullItem) bag.getItem()).createHandler(bag);
        int moved = MekanismSupport.shiftTransfer(tile, net.minecraft.util.Direction.UP, bag, storage,
                dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode.EXTRACT, dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode.ALL);
        dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler after = ((DampNullItem) bag.getItem()).createHandler(bag);
        check(moved == 1 && "mekanism:oxygen".equals(after.gasIn(1)) && after.gasAmount(1) == 800, "a second gas did not go into the next empty tank: moved=" + moved + " tank1=" + after.gasIn(1));
        check("mekanism:hydrogen".equals(after.gasIn(0)) && after.gasAmount(0) == 250, "the first gas tank changed");
        check(tank.getChemicalInTank(0).isEmpty(), "the oxygen was not drained from the source");
        twoUsersShareOneDampNull(hydrogen, oxygen);
    }

    /** Two pipes or machines holding their own handler on one DampNull never undo each other's changes. */
    private static void twoUsersShareOneDampNull(Gas hydrogen, Gas oxygen) {
        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[4].get());
        check(DeepNullUpgrades.install(bag, DeepNullUpgradeType.GAS), "shared Chemical Upgrade installs");
        IGasHandler first = (IGasHandler) MekanismSupport.createGasHandler(() -> bag, () -> { });
        IGasHandler second = (IGasHandler) MekanismSupport.createGasHandler(() -> bag, () -> { });
        check(first.getTanks() == second.getTanks() && first.getChemicalInTank(0).isEmpty() && second.getChemicalInTank(0).isEmpty(), "both start empty");
        check(first.insertChemical(new GasStack(hydrogen, 400), Action.EXECUTE).isEmpty(), "first user inserts");
        check(second.insertChemical(new GasStack(hydrogen, 300), Action.EXECUTE).isEmpty(), "second user inserts");
        check(second.insertChemical(new GasStack(oxygen, 200), Action.EXECUTE).isEmpty(), "second user starts another gas");
        check(first.getChemicalInTank(0).getAmount() == 700 && first.getChemicalInTank(1).getAmount() == 200, "one user's gas was overwritten");
        check(first.extractChemical(0, 700, Action.EXECUTE).getAmount() == 700, "first user drains");
        check(second.extractChemical(0, 700, Action.EXECUTE).isEmpty(), "drained gas could be drained twice");
        check(second.getChemicalInTank(1).getAmount() == 200, "the other gas was lost");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
