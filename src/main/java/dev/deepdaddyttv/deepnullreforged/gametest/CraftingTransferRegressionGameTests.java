package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.integration.craftingtweaks.CraftingTweaksCompat;
import dev.deepdaddyttv.deepnullreforged.integration.jei.DeepNullCraftingTransferSupport;
import dev.deepdaddyttv.deepnullreforged.integration.jei.ServerDeepNullJeiSession;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static net.minecraft.world.item.Items.OAK_PLANKS;

@GameTestHolder(DeepNullReforged.MODID)
@PrefixGameTestTemplate(false)
public final class CraftingTransferRegressionGameTests {
    private CraftingTransferRegressionGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_transfer_detects_carried_deepnull_in_main_inventory_slot(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(12, deepNullStack);

        var inventory = new dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory(
                dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE,
                deepNullStack,
                helper.getLevel().registryAccess(),
                null
        );
        inventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 4));
        inventory.setCustomExtractionMinimum(0, 0);

        InventoryMenu menu = player.inventoryMenu;
        CraftingRecipe recipe = recipe(helper.getLevel(), "minecraft:crafting_table");

        helper.assertTrue(DeepNullCraftingTransferSupport.planTransfer(menu, player, recipe, false) != null, "2x2 JEI transfer should detect a carried DeepNull from the main inventory");
        helper.assertTrue(DeepNullCraftingTransferSupport.executeTransfer(menu, player, recipe, false), "2x2 JEI transfer should pull ingredients from a carried DeepNull in the main inventory");

        int plankSlots = 0;
        for (int i = 0; i < menu.getCraftSlots().getContainerSize(); i++) {
            ItemStack stack = menu.getCraftSlots().getItem(i);
            if (stack.is(OAK_PLANKS)) {
                plankSlots++;
                DeepNullGameTestSupport.assertValueEqual(helper, stack.getCount(), 1, "Each 2x2 crafting slot should receive one plank from a carried DeepNull in the main inventory");
            }
        }
        DeepNullGameTestSupport.assertValueEqual(helper, plankSlots, 4, "All four 2x2 slots should be filled when the carried DeepNull is in the main inventory");
        assertSelectedResult(helper, menu, recipe);
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_transfer_handles_large_stored_counts_from_carried_deepnull(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(12, deepNullStack);

        var inventory = new dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory(
                dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE,
                deepNullStack,
                helper.getLevel().registryAccess(),
                null
        );
        inventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 196));
        inventory.setCustomExtractionMinimum(0, 0);

        CraftingMenu menu = new CraftingMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(net.minecraft.core.BlockPos.ZERO)));
        player.containerMenu = menu;
        CraftingRecipe recipe = recipe(helper.getLevel(), "minecraft:chest");

        DeepNullCraftingTransferSupport.TransferPlan plan = DeepNullCraftingTransferSupport.planTransfer(menu, player, recipe, true);
        helper.assertTrue(plan != null, "3x3 JEI transfer should handle large stored DeepNull counts");
        if (plan == null) {
            helper.fail("Expected a transfer plan for large stored DeepNull counts");
            return;
        }
        DeepNullGameTestSupport.assertValueEqual(helper, plan.craftCount(), 24, "Max-transfer planning should use the full large stored count from the carried DeepNull");

        helper.assertTrue(DeepNullCraftingTransferSupport.executeTransfer(menu, player, recipe, true), "3x3 JEI transfer should populate the crafting grid from a large stored DeepNull count");

        DeepNullCraftingTransferSupport.CraftingContext context = DeepNullCraftingTransferSupport.resolveContext(menu);
        helper.assertTrue(context != null, "3x3 crafting context should resolve after large-count JEI transfer");
        if (context == null) {
            helper.fail("3x3 crafting context did not resolve after large-count transfer");
            return;
        }
        int plankSlots = 0;
        for (int i = 0; i < context.craftMatrix().getContainerSize(); i++) {
            ItemStack stack = context.craftMatrix().getItem(i);
            if (stack.is(OAK_PLANKS)) {
                plankSlots++;
                DeepNullGameTestSupport.assertValueEqual(helper, stack.getCount(), 24, "Each required 3x3 slot should receive the planned large-count transfer amount");
            }
        }
        DeepNullGameTestSupport.assertValueEqual(helper, plankSlots, 8, "Eight 3x3 slots should be filled for the chest recipe using the large-count DeepNull");
        assertSelectedResult(helper, menu, recipe);
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_transfer_detects_carried_deepnull_in_crafting_table_three_by_three(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, deepNullStack);

        var inventory = new dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory(
                dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE,
                deepNullStack,
                helper.getLevel().registryAccess(),
                null
        );
        inventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 8));
        inventory.setCustomExtractionMinimum(0, 0);

        CraftingMenu menu = new CraftingMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(net.minecraft.core.BlockPos.ZERO)));
        player.containerMenu = menu;
        CraftingRecipe recipe = recipe(helper.getLevel(), "minecraft:chest");

        helper.assertTrue(DeepNullCraftingTransferSupport.planTransfer(menu, player, recipe, false) != null, "3x3 JEI transfer should detect carried DeepNull ingredients");
        helper.assertTrue(DeepNullCraftingTransferSupport.executeTransfer(menu, player, recipe, false), "3x3 JEI transfer should fill the crafting grid from the carried DeepNull");

        DeepNullCraftingTransferSupport.CraftingContext context = DeepNullCraftingTransferSupport.resolveContext(menu);
        helper.assertTrue(context != null, "3x3 crafting context should resolve after JEI transfer");
        if (context == null) {
            helper.fail("3x3 crafting context did not resolve");
            return;
        }
        int plankSlots = 0;
        for (int i = 0; i < context.craftMatrix().getContainerSize(); i++) {
            ItemStack stack = context.craftMatrix().getItem(i);
            if (stack.is(OAK_PLANKS)) {
                plankSlots++;
                DeepNullGameTestSupport.assertValueEqual(helper, stack.getCount(), 1, "Each 3x3 crafting slot should receive one plank");
            }
        }
        DeepNullGameTestSupport.assertValueEqual(helper, plankSlots, 8, "Eight 3x3 slots should be filled for the chest recipe");
        assertSelectedResult(helper, menu, recipe);
        helper.succeed();
    }

    /** A crafting block menu like Crafting Station's: a vanilla grid and result slot, a side chest, no recipe book. */
    private static final class StationLikeMenu extends AbstractContainerMenu {
        final net.minecraft.world.inventory.TransientCraftingContainer craftMatrix =
                new net.minecraft.world.inventory.TransientCraftingContainer(this, 3, 3);
        final net.minecraft.world.inventory.ResultContainer craftResult = new net.minecraft.world.inventory.ResultContainer();
        final net.minecraft.world.SimpleContainer sideChest = new net.minecraft.world.SimpleContainer(9);

        StationLikeMenu(net.minecraft.world.entity.player.Inventory playerInventory) {
            super(null, 0);
            addSlot(new net.minecraft.world.inventory.ResultSlot(playerInventory.player, craftMatrix, craftResult, 0, 124, 35));
            for (int index = 0; index < 9; index++) {
                addSlot(new net.minecraft.world.inventory.Slot(craftMatrix, index, 30 + index % 3 * 18, 17 + index / 3 * 18));
            }
            for (int index = 0; index < 9; index++) {
                addSlot(new net.minecraft.world.inventory.Slot(sideChest, index, -100, index * 18));
            }
            for (int index = 0; index < 36; index++) {
                addSlot(new net.minecraft.world.inventory.Slot(playerInventory, index, 8 + index % 9 * 18, 84 + index / 9 * 18));
            }
        }

        @Override
        public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(net.minecraft.world.entity.player.Player player) {
            return true;
        }
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_transfer_works_in_modded_crafting_grids_like_crafting_station(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(12, deepNullStack);
        var inventory = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE,
                deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 6));
        inventory.setCustomExtractionMinimum(0, 0);

        StationLikeMenu menu = new StationLikeMenu(player.getInventory());
        menu.sideChest.setItem(4, new ItemStack(OAK_PLANKS, 2));
        player.containerMenu = menu;
        CraftingRecipe recipe = recipe(helper.getLevel(), "minecraft:chest");

        helper.assertTrue(DeepNullCraftingTransferSupport.resolveContext(menu) != null,
                "A modded crafting grid without a recipe book should be recognised");
        helper.assertTrue(DeepNullCraftingTransferSupport.executeTransfer(menu, player, recipe, false),
                "JEI transfer should fill a modded crafting grid from the carried DeepNull and the side chest");
        int planks = 0;
        for (int index = 0; index < 9; index++) {
            planks += menu.craftMatrix.getItem(index).is(OAK_PLANKS) ? menu.craftMatrix.getItem(index).getCount() : 0;
        }
        DeepNullGameTestSupport.assertValueEqual(helper, planks, 8, "Eight planks should be in the grid");
        DeepNullGameTestSupport.assertValueEqual(helper, menu.sideChest.getItem(4).getCount(), 0,
                "Planks in the side chest should be used too");
        assertSelectedResult(helper, menu, recipe);
        helper.succeed();
    }

    private static net.minecraft.server.level.ServerPlayer craftingPlayer(GameTestHelper helper) {
        // A shared fake player's crafting matrix and JEI session otherwise survive between tests.
        return new net.minecraftforge.common.util.FakePlayer(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "DNCraftTest"));
    }

    private static void assertSelectedResult(GameTestHelper helper, AbstractContainerMenu menu,
                                             CraftingRecipe recipe) {
        var context = DeepNullCraftingTransferSupport.resolveContext(menu);
        var input = context.craftMatrix();
        helper.assertTrue(recipe.matches(input, helper.getLevel()), "Grid must match " + recipe.getId());
        ItemStack expected = recipe.assemble(input, helper.getLevel().registryAccess());
        ItemStack actual = menu.getSlot(context.resultSlotIndex()).getItem();
        helper.assertTrue(!expected.isEmpty() && ItemStack.matches(expected, actual),
                "Requested " + recipe.getId() + " should produce " + expected + ", got " + actual);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_uses_requested_result_for_ambiguous_grid(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        player.getInventory().setItem(0, new ItemStack(OAK_PLANKS, 4));
        // Same four planks as a crafting table, but the selected pack recipe has a distinct result.
        CraftingRecipe alternate = new ShapelessRecipe(
                new ResourceLocation("deepnullreforged:test_alternate_planks"), "", CraftingBookCategory.MISC, new ItemStack(Items.BOWL, 2),
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(OAK_PLANKS), Ingredient.of(OAK_PLANKS),
                        Ingredient.of(OAK_PLANKS), Ingredient.of(OAK_PLANKS)));
        helper.assertTrue(DeepNullCraftingTransferSupport.executeTransfer(player.inventoryMenu, player, alternate, false),
                "Transfer four planks for alternate recipe");
        assertSelectedResult(helper, player.inventoryMenu, alternate);
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_leftovers_return_to_matching_deepnull_slots_on_clear(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        ItemStack sourceDeepNull = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        ItemStack secondaryDeepNull = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, sourceDeepNull);
        player.getInventory().setItem(1, secondaryDeepNull);

        var sourceInventory = new dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory(
                dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE,
                sourceDeepNull,
                helper.getLevel().registryAccess(),
                null
        );
        sourceInventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 1));

        var secondaryInventory = new dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory(
                dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE,
                secondaryDeepNull,
                helper.getLevel().registryAccess(),
                null
        );
        secondaryInventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 10));

        InventoryMenu menu = player.inventoryMenu;
        for (int i = 0; i < menu.getCraftSlots().getContainerSize(); i++) {
            menu.getCraftSlots().setItem(i, new ItemStack(OAK_PLANKS, 1));
        }

        ServerDeepNullJeiSession.mark(player, menu, java.util.List.of(0));
        helper.assertTrue(DeepNullCraftingTransferSupport.returnCurrentCraftingContents(menu, player), "Clearing a JEI-filled grid should return items");
        for (int i = 0; i < menu.getCraftSlots().getContainerSize(); i++) {
            helper.assertTrue(menu.getCraftSlots().getItem(i).isEmpty(), "Crafting grid should be emptied when leftovers are returned");
        }
        DeepNullInventory reloadedSource = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        DeepNullInventory reloadedSecondary = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, secondaryDeepNull, helper.getLevel().registryAccess(), null);
        DeepNullGameTestSupport.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(reloadedSource, OAK_PLANKS), 5, "Returned crafting leftovers should prefer the original carried DeepNull source");
        DeepNullGameTestSupport.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(reloadedSecondary, OAK_PLANKS), 10, "Returned crafting leftovers should not spill into other DeepNulls first");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_leftovers_return_to_preferred_deepnull_even_when_source_stack_was_fully_drained(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        ItemStack sourceDeepNull = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, sourceDeepNull);

        InventoryMenu menu = player.inventoryMenu;
        for (int i = 0; i < menu.getCraftSlots().getContainerSize(); i++) {
            menu.getCraftSlots().setItem(i, new ItemStack(OAK_PLANKS, 1));
        }

        ServerDeepNullJeiSession.mark(player, menu, java.util.List.of(0));
        helper.assertTrue(DeepNullCraftingTransferSupport.returnCurrentCraftingContents(menu, player), "Clearing a JEI-filled grid should return items even when the preferred DeepNull no longer contains that item");
        for (int i = 0; i < menu.getCraftSlots().getContainerSize(); i++) {
            helper.assertTrue(menu.getCraftSlots().getItem(i).isEmpty(), "Crafting grid should be emptied when leftovers are returned to a fully drained preferred DeepNull");
        }

        DeepNullInventory reloadedSource = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        DeepNullGameTestSupport.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(reloadedSource, OAK_PLANKS), 4, "Returned crafting leftovers should repopulate the preferred DeepNull even if it was fully drained by the transfer");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_transfer_prefers_player_inventory_before_carried_deepnull_stock(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        ItemStack sourceDeepNull = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, sourceDeepNull);
        player.getInventory().setItem(9, new ItemStack(OAK_PLANKS, 4));

        DeepNullInventory sourceInventory = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        sourceInventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 8));

        InventoryMenu menu = player.inventoryMenu;
        CraftingRecipe recipe = recipe(helper.getLevel(), "minecraft:crafting_table");

        helper.assertTrue(DeepNullCraftingTransferSupport.executeTransfer(menu, player, recipe, false), "2x2 JEI transfer should succeed when both the DeepNull and player inventory contain matching items");

        DeepNullInventory reloadedSource = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        DeepNullGameTestSupport.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(reloadedSource, OAK_PLANKS), 8, "JEI transfer should leave the carried DeepNull untouched while player inventory has enough matching items");
        helper.assertTrue(player.getInventory().getItem(9).isEmpty(), "JEI transfer should consume matching player inventory items first");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_leftovers_return_to_partially_drained_source_deepnull(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        ItemStack sourceDeepNull = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, sourceDeepNull);

        DeepNullInventory sourceInventory = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        sourceInventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 8));

        InventoryMenu menu = player.inventoryMenu;
        CraftingRecipe recipe = recipe(helper.getLevel(), "minecraft:crafting_table");

        helper.assertTrue(DeepNullCraftingTransferSupport.executeTransfer(menu, player, recipe, false), "2x2 JEI transfer should succeed before leftovers are returned");
        helper.assertTrue(DeepNullCraftingTransferSupport.returnCurrentCraftingContents(menu, player), "Clearing a JEI-filled grid should return items to the partially drained source DeepNull");

        for (int i = 0; i < menu.getCraftSlots().getContainerSize(); i++) {
            helper.assertTrue(menu.getCraftSlots().getItem(i).isEmpty(), "Crafting grid should be emptied when leftovers are returned to the partially drained source DeepNull");
        }

        DeepNullInventory reloadedSource = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        DeepNullGameTestSupport.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(reloadedSource, OAK_PLANKS), 8, "Returned crafting leftovers should restore the partially drained source DeepNull");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_leftovers_prefer_matching_deepnull_even_when_player_inventory_was_used_first(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        ItemStack sourceDeepNull = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, sourceDeepNull);
        player.getInventory().setItem(9, new ItemStack(OAK_PLANKS, 4));

        DeepNullInventory sourceInventory = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        sourceInventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 8));

        InventoryMenu menu = player.inventoryMenu;
        CraftingRecipe recipe = recipe(helper.getLevel(), "minecraft:crafting_table");

        helper.assertTrue(DeepNullCraftingTransferSupport.executeTransfer(menu, player, recipe, false), "2x2 JEI transfer should succeed when player inventory provides the ingredients first");
        helper.assertTrue(DeepNullCraftingTransferSupport.returnCurrentCraftingContents(menu, player), "Clearing a JEI-filled grid should still return items to the matching DeepNull");

        for (int i = 0; i < menu.getCraftSlots().getContainerSize(); i++) {
            helper.assertTrue(menu.getCraftSlots().getItem(i).isEmpty(), "Crafting grid should be emptied when leftovers are returned after player-inventory-first transfer");
        }

        DeepNullInventory reloadedSource = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        DeepNullGameTestSupport.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(reloadedSource, OAK_PLANKS), 12, "Returned crafting leftovers should still prefer the matching carried DeepNull even when player inventory supplied the recipe");
        helper.assertTrue(player.getInventory().getItem(9).isEmpty(), "Returning leftovers should not dump them back into player inventory when a matching carried DeepNull can accept them");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_transfer_respects_deepnull_extraction_rules(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        ItemStack sourceDeepNull = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, sourceDeepNull);

        DeepNullInventory sourceInventory = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        sourceInventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 5));
        sourceInventory.setCustomExtractionMinimum(0, 1);

        InventoryMenu menu = player.inventoryMenu;
        CraftingRecipe recipe = recipe(helper.getLevel(), "minecraft:crafting_table");

        helper.assertTrue(DeepNullCraftingTransferSupport.executeTransfer(menu, player, recipe, false), "JEI transfer should use extractable DeepNull stock when extraction rules allow it");

        DeepNullInventory reloadedSource = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        DeepNullGameTestSupport.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(reloadedSource, OAK_PLANKS), 1, "JEI transfer should respect Keep 1 extraction rules instead of draining the slot fully");

        ItemStack blockedDeepNull = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(1, blockedDeepNull);
        DeepNullInventory blockedInventory = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, blockedDeepNull, helper.getLevel().registryAccess(), null);
        blockedInventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 4));
        blockedInventory.setCustomExtractionMinimum(0, 1);

        // The first transfer funded the grid. Consume it before testing a second transfer.
        var resultSlot = menu.getSlot(menu.getResultSlotIndex());
        resultSlot.onTake(player, resultSlot.remove(1));
        helper.assertTrue(DeepNullCraftingTransferSupport.planTransfer(menu, player, recipe, false) == null, "JEI transfer planning should fail when only non-extractable DeepNull stock remains");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_close_return_snapshot_reclaims_items_after_vanilla_moved_them_to_inventory(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        ItemStack sourceDeepNull = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, sourceDeepNull);

        DeepNullInventory sourceInventory = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        sourceInventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 8));
        sourceInventory.setCustomExtractionMinimum(0, 0);

        InventoryMenu menu = player.inventoryMenu;
        CraftingRecipe recipe = recipe(helper.getLevel(), "minecraft:crafting_table");

        helper.assertTrue(DeepNullCraftingTransferSupport.executeTransfer(menu, player, recipe, false), "JEI transfer should populate the crafting grid before close-return fallback is exercised");

        List<ItemStack> snapshot = new ArrayList<>();
        for (int i = 0; i < menu.getCraftSlots().getContainerSize(); i++) {
            ItemStack stack = menu.getCraftSlots().getItem(i).copy();
            snapshot.add(stack);
            if (!stack.isEmpty()) {
                player.getInventory().placeItemBackInInventory(stack.copy());
                menu.getCraftSlots().setItem(i, ItemStack.EMPTY);
            }
        }

        helper.assertTrue(DeepNullCraftingTransferSupport.returnCraftingSnapshotContents(menu, player, snapshot), "Snapshot fallback should return vanilla-cleared crafting leftovers to the preferred DeepNull");

        DeepNullInventory reloadedSource = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        DeepNullGameTestSupport.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(reloadedSource, OAK_PLANKS), 8, "Snapshot fallback should restore the DeepNull after vanilla already moved leftovers into player inventory");
        helper.assertFalse(player.getInventory().hasAnyOf(java.util.Set.of(OAK_PLANKS)), "Snapshot fallback should pull the returned planks back out of player inventory");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_close_return_payload_reclaims_items_after_menu_closed(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        ItemStack sourceDeepNull = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, sourceDeepNull);

        DeepNullInventory sourceInventory = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        sourceInventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 8));
        sourceInventory.setCustomExtractionMinimum(0, 0);

        CraftingMenu menu = new CraftingMenu(43, player.getInventory(),
                ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(net.minecraft.core.BlockPos.ZERO)));
        player.containerMenu = menu;
        var grid = DeepNullCraftingTransferSupport.resolveContext(menu).craftMatrix();
        CraftingRecipe recipe = recipe(helper.getLevel(), "minecraft:crafting_table");

        helper.assertTrue(DeepNullCraftingTransferSupport.executeTransfer(menu, player, recipe, false), "JEI transfer should populate the crafting grid before the close-return payload is exercised");

        List<ItemStack> snapshot = new ArrayList<>();
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack stack = grid.getItem(i).copy();
            snapshot.add(stack);
            if (!stack.isEmpty()) {
                player.getInventory().placeItemBackInInventory(stack.copy());
                grid.setItem(i, ItemStack.EMPTY);
            }
        }

        player.containerMenu = player.inventoryMenu;

        try {
            Method handleCraftingReturn = DeepNullPayloads.class.getDeclaredMethod(
                    "handleCraftingReturn",
                    DeepNullPayloads.CraftingReturnPayload.class,
                    net.minecraft.server.level.ServerPlayer.class
            );
            handleCraftingReturn.setAccessible(true);
            handleCraftingReturn.invoke(null, new DeepNullPayloads.CraftingReturnPayload(menu.containerId, snapshot), player);
        } catch (ReflectiveOperationException exception) {
            helper.fail("Unable to invoke crafting return payload handler: " + exception.getMessage());
            return;
        }

        DeepNullInventory reloadedSource = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        DeepNullGameTestSupport.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(reloadedSource, OAK_PLANKS), 8, "Close-return payload should restore the DeepNull even after the server swapped back to the inventory menu");
        helper.assertFalse(player.getInventory().hasAnyOf(java.util.Set.of(OAK_PLANKS)), "Close-return payload should reclaim the returned planks from player inventory");
        helper.assertFalse(ServerDeepNullJeiSession.shouldReturn(player, menu.containerId), "Close-return payload should clear the JEI return session after reclaiming leftovers");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void craftingtweaks_clear_handler_returns_jei_grid_to_deepnull_and_clears_session(GameTestHelper helper) {
        var player = craftingPlayer(helper);
        ItemStack sourceDeepNull = DeepNullGameTestSupport.deepNullStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, sourceDeepNull);

        DeepNullInventory sourceInventory = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        sourceInventory.setStackInSlot(0, new ItemStack(OAK_PLANKS, 4));
        sourceInventory.setCustomExtractionMinimum(0, 0);

        InventoryMenu menu = player.inventoryMenu;
        CraftingRecipe recipe = recipe(helper.getLevel(), "minecraft:crafting_table");

        helper.assertTrue(DeepNullCraftingTransferSupport.executeTransfer(menu, player, recipe, false), "JEI transfer should populate the crafting grid before the Crafting Tweaks clear handler runs");
        helper.assertTrue(ServerDeepNullJeiSession.shouldReturn(player, menu), "JEI transfer should mark a preferred return session before the Crafting Tweaks clear handler runs");
        helper.assertTrue(CraftingTweaksCompat.handleJeiAwareClear(menu, player), "Crafting Tweaks clear handling should return JEI ingredients to the DeepNull");

        for (int i = 0; i < menu.getCraftSlots().getContainerSize(); i++) {
            helper.assertTrue(menu.getCraftSlots().getItem(i).isEmpty(), "Crafting Tweaks clear handling should empty the crafting grid after returning items to the DeepNull");
        }

        DeepNullInventory reloadedSource = new DeepNullInventory(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.REDSTONE, sourceDeepNull, helper.getLevel().registryAccess(), null);
        DeepNullGameTestSupport.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(reloadedSource, OAK_PLANKS), 4, "Crafting Tweaks clear handling should restore the original stored DeepNull count");
        helper.assertFalse(ServerDeepNullJeiSession.shouldReturn(player, menu), "Crafting Tweaks clear handling should clear the active JEI return session");
        helper.succeed();
    }

    static CraftingRecipe recipe(Level level, String id) {
        return level.getRecipeManager()
                .byKey(new ResourceLocation(id))
                .filter(holder -> holder instanceof CraftingRecipe)
                .map(holder -> (CraftingRecipe) holder)
                .orElseThrow(() -> new AssertionError("Missing crafting recipe " + id));
    }
}
