package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import net.minecraft.core.NonNullList;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack;

import java.util.List;
import java.util.Map;

/** A DampNull standing in for a filled bucket in shaped and shapeless crafting recipes. */
public final class DampNullRecipeGameTests implements ChunkLoadedGameTests {
    public DampNullRecipeGameTests() {
    }

    private static final Recipe.CommonInfo INFO = new Recipe.CommonInfo(false);
    private static final CraftingRecipe.CraftingBookInfo BOOK = new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, "");

    private static ShapelessRecipe mudRecipe() {
        return new ShapelessRecipe(INFO, BOOK, new ItemStackTemplate(Items.MUD, 2),
                List.of(Ingredient.of(Items.WATER_BUCKET), Ingredient.of(Items.DIRT), Ingredient.of(Items.DIRT)));
    }

    private static ShapedRecipe obsidianRecipe() {
        // L over W, like a lava bucket poured over a water bucket.
        return new ShapedRecipe(INFO, BOOK,
                ShapedRecipePattern.of(Map.of('L', Ingredient.of(Items.LAVA_BUCKET), 'W', Ingredient.of(Items.WATER_BUCKET)), "L", "W"),
                new ItemStackTemplate(Items.OBSIDIAN));
    }

    private static ItemStack dampNull(GameTestHelper helper, Fluid fluid, int amount) {
        ItemStack stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.GOLD);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.GOLD, stack, helper.getLevel().registryAccess(), null);
        if (amount > 0) {
            inventory.fillFluid(0, new FluidStack(fluid, amount), false);
        }
        inventory.setSelectedSlot(0);
        return stack;
    }

    private static int selectedAmount(GameTestHelper helper, ItemStack stack) {
        DeepNullInventory inventory = new DeepNullInventory(((DampNullItem) stack.getItem()).tier(), stack, helper.getLevel().registryAccess(), null);
        return inventory.getFluidInSlot(inventory.getSelectedSlot()).getAmount();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = 400)
    public void a_dampnull_with_a_bucket_of_water_matches_a_shapeless_water_bucket_recipe(GameTestHelper helper) {
        ItemStack damp = dampNull(helper, Fluids.WATER, 2500);
        CraftingInput input = CraftingInput.of(3, 1, List.of(new ItemStack(Items.DIRT), damp, new ItemStack(Items.DIRT)));
        ShapelessRecipe recipe = mudRecipe();
        helper.assertTrue(recipe.matches(input, helper.getLevel()), "The DampNull counts as a water bucket");

        NonNullList<ItemStack> remainders = recipe.getRemainingItems(input);
        ItemStack back = remainders.get(1);
        helper.assertTrue(back.getItem() instanceof DampNullItem, "The DampNull comes back, not an empty bucket");
        helper.assertValueEqual(selectedAmount(helper, back), 1500, "1000 mB is drained from the returned DampNull");
        helper.assertValueEqual(selectedAmount(helper, damp), 2500, "Working out the remainder leaves the grid DampNull alone");
        helper.assertTrue(remainders.get(0).isEmpty() && remainders.get(2).isEmpty(), "Other slots have no remainder");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = 400)
    public void a_dampnull_with_less_than_a_bucket_or_the_wrong_fluid_does_not_match(GameTestHelper helper) {
        ShapelessRecipe recipe = mudRecipe();
        for (ItemStack damp : List.of(dampNull(helper, Fluids.WATER, 999), dampNull(helper, Fluids.LAVA, 5000), dampNull(helper, Fluids.WATER, 0))) {
            CraftingInput input = CraftingInput.of(3, 1, List.of(new ItemStack(Items.DIRT), damp, new ItemStack(Items.DIRT)));
            helper.assertFalse(recipe.matches(input, helper.getLevel()), "Only a full bucket of the right fluid counts");
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = 400)
    public void two_dampnulls_stand_in_for_two_different_buckets_in_a_shaped_recipe(GameTestHelper helper) {
        ItemStack lava = dampNull(helper, Fluids.LAVA, 1000);
        ItemStack water = dampNull(helper, Fluids.WATER, 3000);
        ShapedRecipe recipe = obsidianRecipe();
        CraftingInput input = CraftingInput.of(1, 2, List.of(lava, water));
        helper.assertTrue(recipe.matches(input, helper.getLevel()), "Lava DampNull over water DampNull matches");
        CraftingInput swapped = CraftingInput.of(1, 2, List.of(water, lava));
        helper.assertFalse(recipe.matches(swapped, helper.getLevel()), "Each DampNull only counts as its own fluid's bucket");

        NonNullList<ItemStack> remainders = recipe.getRemainingItems(input);
        helper.assertValueEqual(selectedAmount(helper, remainders.get(0)), 0, "The lava DampNull is drained to empty");
        helper.assertValueEqual(selectedAmount(helper, remainders.get(1)), 2000, "The water DampNull loses 1000 mB");

        // A real bucket next to a DampNull still works, and still leaves an empty bucket behind.
        CraftingInput mixed = CraftingInput.of(1, 2, List.of(new ItemStack(Items.LAVA_BUCKET), water));
        helper.assertTrue(recipe.matches(mixed, helper.getLevel()), "A real bucket and a DampNull mix");
        helper.assertTrue(recipe.getRemainingItems(mixed).get(0).is(Items.BUCKET), "The real bucket leaves an empty bucket");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = 400)
    public void a_recipe_that_asks_for_the_dampnull_itself_does_not_drain_it(GameTestHelper helper) {
        ItemStack damp = dampNull(helper, Fluids.WATER, 4000);
        ShapelessRecipe recipe = new ShapelessRecipe(INFO, BOOK, new ItemStackTemplate(Items.DIAMOND),
                List.of(Ingredient.of(damp.getItem()), Ingredient.of(Items.DIRT)));
        CraftingInput input = CraftingInput.of(2, 1, List.of(damp, new ItemStack(Items.DIRT)));
        helper.assertTrue(recipe.matches(input, helper.getLevel()), "The DampNull matches as itself");
        helper.assertTrue(recipe.getRemainingItems(input).get(0).isEmpty(), "Used as itself, the DampNull is consumed as usual");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = 400)
    public void the_config_switch_turns_stand_ins_off(GameTestHelper helper) {
        ItemStack damp = dampNull(helper, Fluids.WATER, 2000);
        CraftingInput input = CraftingInput.of(3, 1, List.of(new ItemStack(Items.DIRT), damp, new ItemStack(Items.DIRT)));
        DeepNullConfig.setAllowDampNullInRecipesForTests(false);
        try {
            helper.assertFalse(mudRecipe().matches(input, helper.getLevel()), "With the option off, a DampNull is not a bucket");
        } finally {
            DeepNullConfig.setAllowDampNullInRecipesForTests(true);
        }
        helper.assertTrue(mudRecipe().matches(input, helper.getLevel()), "With the option on, it is");
        helper.assertFalse(Ingredient.of(Items.WATER_BUCKET).test(damp), "Outside crafting matches, ingredients never take a DampNull as a bucket");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = 400)
    public void shift_scroll_in_a_crafting_grid_switches_the_dampnull_fluid(GameTestHelper helper) {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        var menu = new net.minecraft.world.inventory.CraftingMenu(7, player.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.NULL);
        player.containerMenu = menu;
        ItemStack stack = dampNull(helper, Fluids.WATER, 1000);
        new DeepNullInventory(DeepNullTier.GOLD, stack, helper.getLevel().registryAccess(), null).fillFluid(1, new FluidStack(Fluids.LAVA, 1000), false);
        menu.getSlot(1).set(stack);
        helper.assertTrue(dev.deepdaddyttv.deepnullreforged.recipe.DampNullBucketStandIn.bucketFor(menu.getSlot(1).getItem()).is(Items.WATER_BUCKET), "It starts as a water bucket");
        dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads.handleCycleNullInSlot(
                new dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads.CycleNullInSlotPayload(7, 1, true), player);
        helper.assertTrue(dev.deepdaddyttv.deepnullreforged.recipe.DampNullBucketStandIn.bucketFor(menu.getSlot(1).getItem()).is(Items.LAVA_BUCKET),
                "Shift+scroll in the grid makes it a lava bucket");
        player.containerMenu = player.inventoryMenu;
        helper.succeed();
    }
}
