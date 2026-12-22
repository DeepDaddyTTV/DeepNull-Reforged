package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismCompat;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import mekanism.api.Action;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;

// Loaded only by the optional Mekanism test, never by a base-only server.
final class MekanismCapabilityTestSupport {
    private MekanismCapabilityTestSupport() {
    }

    static void checkRetainedHandlers(GameTestHelper helper) {
        var stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        var inventory = new DeepNullInventory(DeepNullTier.REDSTONE, stack, helper.getLevel().registryAccess(), null);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
        var chemical = MekanismCompat.toChemicalStack(inventory,
                new StoredChemical("mekanism:hydrogen", 1_000L, "", 0xFFFFFFFF, "", true));
        helper.assertFalse(chemical.isEmpty(), "Mekanism hydrogen must be available");
        var first = stack.getCapability(Capabilities.CHEMICAL.item());
        var second = stack.getCapability(Capabilities.CHEMICAL.item());
        helper.assertTrue(first != null && second != null, "Gas-upgraded DampNull must expose chemical capabilities");
        first.insertChemical(0, chemical, Action.EXECUTE);
        second.insertChemical(0, chemical, Action.EXECUTE);
        inventory.reloadFromBacking();
        helper.assertValueEqual(inventory.getChemicalInSlot(0).amount(), 2_000L,
                "Retained chemical handlers must not overwrite another fill");
        first.extractChemical(0, 2_000, Action.EXECUTE);
        helper.assertTrue(second.extractChemical(0, 2_000, Action.EXECUTE).isEmpty(),
                "Retained chemical handlers must not duplicate drained contents");

        BlockPos relativePos = new BlockPos(1, 1, 1);
        BlockPos pos = helper.absolutePos(relativePos);
        helper.setBlock(relativePos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        dock.setStoredDeepNull(stack);
        var north = helper.getLevel().getCapability(Capabilities.CHEMICAL.block(), pos, Direction.NORTH);
        var south = helper.getLevel().getCapability(Capabilities.CHEMICAL.block(), pos, Direction.SOUTH);
        north.insertChemical(0, chemical, Action.EXECUTE);
        south.insertChemical(0, chemical, Action.EXECUTE);
        helper.assertValueEqual(dock.createInventory().getChemicalInSlot(0).amount(), 2_000L,
                "Different dock-side capabilities must share current storage");
        dock.removeStoredDeepNull();
        helper.assertTrue(north.extractChemical(0, 2_000, Action.EXECUTE).isEmpty(),
                "Retained dock handler must stop exposing a removed Null");
    }
}
