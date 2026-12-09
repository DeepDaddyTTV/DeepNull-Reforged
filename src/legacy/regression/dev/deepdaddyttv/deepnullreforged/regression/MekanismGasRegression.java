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
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
