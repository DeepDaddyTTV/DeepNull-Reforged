package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** DampNull Unlimited Water and Unlimited Lava upgrades. */
public final class UnlimitedFluidGameTests implements ChunkLoadedGameTest {
    private static final int BUCKET = 1000;

    public UnlimitedFluidGameTests() {
    }

    private static DeepNullInventory dampNull(GameTestHelper helper, DeepNullTier tier) {
        return new DeepNullInventory(tier, DeepNullGameTestSupport.dampNullStack(tier), helper.getLevel().registryAccess(), null);
    }

    private static boolean install(DeepNullInventory inventory, DeepNullUpgradeType type) {
        var stack = DeepNullGameTestSupport.upgradeStack(type);
        return inventory.getUpgradeHandler().insertItem(type.slot(), stack, false).isEmpty();
    }

    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void unlimited_water_keeps_a_two_bucket_tank_full(GameTestHelper helper) {
        var stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, stack, helper.getLevel().registryAccess(), null);
        helper.assertTrue(install(inventory, DeepNullUpgradeType.UNLIMITED_WATER), "Unlimited Water goes into a DampNull");
        int capacity = inventory.getFluidCapacity();
        inventory.fillFluid(0, new FluidStack(Fluids.WATER, BUCKET), false);
        helper.assertFalse(inventory.tickUnlimitedFill(), "One bucket doesn't start filling");
        helper.assertValueEqual(inventory.drainFluid(0, 500, false).getAmount(), 500, "One bucket drains normally");
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), 500, "Below two buckets the tank runs down");
        inventory.fillFluid(0, new FluidStack(Fluids.WATER, 1500), false);
        helper.assertTrue(inventory.tickUnlimitedFill(), "At two buckets it starts filling");
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), 3 * BUCKET, "One bucket per second");
        inventory.drainFluid(0, BUCKET, false);
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), 2 * BUCKET, "While filling, it still drains");
        int seconds = 0;
        while (inventory.tickUnlimitedFill()) {
            seconds++;
        }
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), capacity, "It fills up to full");
        helper.assertValueEqual(seconds, (capacity - 2 * BUCKET) / BUCKET, "At one bucket a second");
        helper.assertValueEqual(inventory.drainFluid(0, BUCKET, false).getAmount(), BUCKET, "Full, it hands out a bucket");
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), capacity, "And stays full");
        helper.assertValueEqual(inventory.drainFluid(new FluidStack(Fluids.WATER, capacity), false).getAmount(), capacity, "Even a full tank's worth");
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), capacity, "Still full");

        inventory.fillFluid(1, new FluidStack(Fluids.LAVA, 3 * BUCKET), false);
        inventory.drainFluid(1, BUCKET, false);
        helper.assertValueEqual(inventory.getFluidInSlot(1).getAmount(), 2 * BUCKET, "Lava isn't covered by Unlimited Water");

        DeepNullInventory reloaded = new DeepNullInventory(DeepNullTier.IRON, stack, helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(reloaded.getFluidInSlot(0).getAmount(), capacity, "The full tank is saved");
        helper.succeed();
    }

    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void unlimited_lava_is_emerald_only_and_needs_a_full_tank(GameTestHelper helper) {
        DeepNullInventory gold = dampNull(helper, DeepNullTier.GOLD);
        helper.assertFalse(install(gold, DeepNullUpgradeType.UNLIMITED_LAVA), "A Gold DampNull refuses Unlimited Lava");
        helper.assertFalse(install(dampNull(helper, DeepNullTier.EMERALD), DeepNullUpgradeType.FUZZY), "DeepNull upgrades stay out of a DampNull");

        DeepNullInventory inventory = dampNull(helper, DeepNullTier.EMERALD);
        helper.assertTrue(install(inventory, DeepNullUpgradeType.UNLIMITED_LAVA), "An Emerald DampNull takes Unlimited Lava");
        int capacity = inventory.getFluidCapacity();
        inventory.fillFluid(0, new FluidStack(Fluids.LAVA, capacity - BUCKET), false);
        inventory.drainFluid(0, BUCKET, false);
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), capacity - 2 * BUCKET, "Short of full, lava runs down");
        inventory.fillFluid(0, new FluidStack(Fluids.LAVA, 2 * BUCKET), false);
        helper.assertValueEqual(inventory.drainFluid(0, BUCKET, false).getAmount(), BUCKET, "A full tank hands out a bucket");
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), capacity, "And stays full");

        inventory.fillFluid(1, new FluidStack(Fluids.WATER, capacity), false);
        inventory.drainFluid(1, BUCKET, false);
        helper.assertValueEqual(inventory.getFluidInSlot(1).getAmount(), capacity - BUCKET, "Water isn't covered by Unlimited Lava");
        helper.succeed();
    }

    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void unlimited_upgrade_recipes_load(GameTestHelper helper) {
        var recipes = helper.getLevel().getServer().getRecipeManager();
        for (String id : new String[]{"unlimited_water_upgrade", "unlimited_lava_upgrade"}) {
            helper.assertTrue(recipes.byKey(DeepNullReforged.id(id)).isPresent(), id + " recipe loads");
        }
        helper.succeed();
    }
}
