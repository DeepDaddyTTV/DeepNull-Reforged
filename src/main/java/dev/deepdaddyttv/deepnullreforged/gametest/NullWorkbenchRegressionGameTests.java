package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart;
import dev.deepdaddyttv.deepnullreforged.inventory.NullTrimPattern;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import dev.deepdaddyttv.deepnullreforged.integration.jei.NullWorkbenchTransferSupport;
import dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipe;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import net.minecraft.world.item.Items;

import java.util.List;

public final class NullWorkbenchRegressionGameTests implements ChunkLoadedGameTest {
    private static final BlockPos WORKBENCH_POS = new BlockPos(1, 1, 1);

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void null_workbench_recipe_catalog_stays_consistent(GameTestHelper helper) {
        List<NullWorkbenchRecipe> recipes = NullWorkbenchRecipes.all(helper.getLevel()).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
        helper.assertTrue(recipes.size() >= 18, "Null Workbench recipe count: " + recipes.size());

        for (DeepNullTier tier : DeepNullTier.values()) {
            if (tier.creative()) {
                continue;
            }

            NullWorkbenchRecipe deepRecipe = findRecipeByResult(DeepNullGameTestSupport.deepNullStack(tier), recipes);
            assertIngredient(helper, deepRecipe, tierItem(tier), 16, tier + " DeepNull tier ingredient");
            assertIngredient(helper, deepRecipe, Items.COAL_BLOCK, 10, tier + " DeepNull coal requirement");
            assertIngredient(helper, deepRecipe, Items.GLASS, 1, tier + " DeepNull glass requirement");
            assertIngredient(helper, deepRecipe, tierDye(tier), 1, tier + " DeepNull dye requirement");

            NullWorkbenchRecipe panelRecipe = findRecipeByResult(DeepNullGameTestSupport.panelStack(tier, 5), recipes);
            helper.assertValueEqual(panelRecipe.result().getCount(), 5, tier + " panel output count");
            assertIngredient(helper, panelRecipe, tierItem(tier), 16, tier + " panel tier ingredient");
            assertIngredient(helper, panelRecipe, Items.COAL_BLOCK, 10, tier + " panel coal requirement");
            assertIngredient(helper, panelRecipe, Items.GLASS_PANE, 1, tier + " panel pane requirement");
            assertIngredient(helper, panelRecipe, tierDye(tier), 1, tier + " panel dye requirement");

            NullWorkbenchRecipe dampRecipe = findRecipeByResult(DeepNullGameTestSupport.dampNullStack(tier), recipes);
            assertIngredient(helper, dampRecipe, DeepNullGameTestSupport.deepNullStack(tier).getItem(), 1, tier + " DampNull DeepNull ingredient");
            assertIngredient(helper, dampRecipe, ModItems.FLUID_UPGRADE.get(), 1, tier + " DampNull fluid upgrade ingredient");
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void both_workbench_halves_expose_its_automation(GameTestHelper helper) {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        BlockPos base = new BlockPos(2, 1, 2);
        helper.setBlock(base, net.minecraft.world.level.block.Blocks.STONE);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 6.0D, 2.5D)));
        ItemStack stack = new ItemStack(ModItems.NULL_WORKBENCH.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        BlockPos absoluteBase = helper.absolutePos(base);
        stack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atBottomCenterOf(absoluteBase.above()),
                        net.minecraft.core.Direction.UP, absoluteBase, false)));
        // The clicked block is the left half; the main half sits on the placer's right.
        BlockPos extensionPos = base.above();
        var facing = helper.getBlockState(extensionPos).getValue(NullWorkbenchBlock.FACING);
        BlockPos mainPos = extensionPos.relative(facing.getClockWise());
        for (BlockPos half : new BlockPos[]{mainPos, extensionPos}) {
            for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
                helper.assertTrue(net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(half), side) != null,
                        "The " + (half.equals(mainPos) ? "main" : "second") + " half exposes the Workbench to automation from " + side);
            }
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_style_apply_and_reset_stay_in_null_slot(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, DeepNullGameTestSupport.deepNullStack(DeepNullTier.DIAMOND));
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, new ItemStack(Items.CREEPER_HEAD));

        helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566), "Workbench style apply should succeed");
        ItemStack styledOutput = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
        helper.assertFalse(styledOutput.isEmpty(), "Style apply should keep the Null in its input slot");
        helper.assertTrue(workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).isEmpty(), "Style apply should not use the crafting output slot");

        DeepNullInventory styledInventory = new DeepNullInventory(DeepNullTier.DIAMOND, styledOutput, helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(styledInventory.getFrameColor(), 0x112233, "Styled output frame color");
        helper.assertValueEqual(styledInventory.getGlassColor(), 0x445566, "Styled output glass color");
        helper.assertValueEqual(styledInventory.getStyleVariant(), StyleGlassVariant.CREEPER, "Styled output variant");
        helper.assertTrue(workbench.getStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT).isEmpty(), "Style modifier should be consumed on apply");

        helper.assertTrue(workbench.resetStyleColors(), "Workbench style reset should succeed");

        ItemStack resetOutput = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
        DeepNullInventory resetInventory = new DeepNullInventory(DeepNullTier.DIAMOND, resetOutput, helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(resetInventory.getStyleVariant(), StyleGlassVariant.DEFAULT, "Style reset should clear the variant");
        helper.assertFalse(DeepNullInventory.hasCustomStyle(resetOutput), "Style reset should restore the default look");
        helper.assertTrue(workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).isEmpty(), "Style reset should leave the crafting output slot empty");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void glass_designs_come_from_their_items_and_rare_ones_name_the_null(GameTestHelper helper) {
        java.util.Map<net.minecraft.world.item.Item, StyleGlassVariant> designs = new java.util.LinkedHashMap<>();
        designs.put(Items.SKELETON_SKULL, StyleGlassVariant.SKULL);
        designs.put(Items.GOLDEN_APPLE, StyleGlassVariant.HEART);
        designs.put(Items.LIGHTNING_ROD, StyleGlassVariant.LIGHTNING);
        designs.put(Items.GHAST_TEAR, StyleGlassVariant.GHAST);
        designs.put(Items.SLIME_BALL, StyleGlassVariant.SLIME);
        designs.put(Items.CLOCK, StyleGlassVariant.MOON);
        designs.put(Items.NOTE_BLOCK, StyleGlassVariant.NOTE);
        designs.put(Items.DIAMOND, StyleGlassVariant.GEM);
        designs.put(Items.HEART_OF_THE_SEA, StyleGlassVariant.ANCHOR);
        designs.put(Items.DAYLIGHT_DETECTOR, StyleGlassVariant.SUN);
        // The rare Nulls are loot only: their old unlock items do nothing in the Workbench.
        designs.put(Items.FLINT_AND_STEEL, StyleGlassVariant.DEFAULT);
        designs.put(Items.DRAGON_EGG, StyleGlassVariant.DEFAULT);
        designs.put(Items.CAKE, StyleGlassVariant.DEFAULT);
        designs.forEach((item, variant) -> {
            helper.assertValueEqual(StyleGlassVariant.fromModifier(false, new ItemStack(item)), variant, item + " design");
            helper.assertValueEqual(StyleGlassVariant.fromModifier(true, new ItemStack(item)), StyleGlassVariant.DEFAULT, item + " is not a DampNull design");
        });

        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack rare = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
        new DeepNullInventory(DeepNullTier.GOLD, rare, helper.getLevel().registryAccess(), null).setStyleVariant(StyleGlassVariant.CAKE);
        rare.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("CakeNull"));
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, rare);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, new ItemStack(Items.SKELETON_SKULL));
        helper.assertFalse(workbench.applyStyleColors(0x112233, 0x445566, player), "A rare Null can't be restyled");
        helper.assertFalse(workbench.resetStyleColors(player), "A rare Null without a trim can't be reset");
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, ItemStack.EMPTY);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT, new ItemStack(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE));
        helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, 0xCB2B18, player), "A rare Null can take a trim");
        ItemStack kept = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
        helper.assertValueEqual(DeepNullInventory.getTrimPattern(kept), dev.deepdaddyttv.deepnullreforged.inventory.NullTrimPattern.SENTRY, "The trim goes on");
        helper.assertValueEqual(DeepNullInventory.getStyleVariant(kept), StyleGlassVariant.CAKE, "The rare design stays");
        helper.assertValueEqual(kept.getHoverName().getString(), "CakeNull", "The rare name stays");
        helper.assertTrue(workbench.resetStyleColors(player), "Reset takes the trim off a rare Null");
        kept = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
        helper.assertValueEqual(DeepNullInventory.getTrimPattern(kept), dev.deepdaddyttv.deepnullreforged.inventory.NullTrimPattern.NONE, "Trim gone");
        helper.assertValueEqual(DeepNullInventory.getStyleVariant(kept), StyleGlassVariant.CAKE, "The rare design survives Reset");

        // enableRareNullCrafting brings the Workbench recipes back.
        try {
            dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setRareNullCraftingForTests(true);
            helper.assertValueEqual(StyleGlassVariant.fromModifier(false, new ItemStack(Items.CAKE)), StyleGlassVariant.CAKE, "Cake makes a CakeNull when enabled");
            helper.assertValueEqual(StyleGlassVariant.fromModifier(false, new ItemStack(Items.FLINT_AND_STEEL)), StyleGlassVariant.NETHER, "Flint and steel when enabled");
            helper.assertValueEqual(StyleGlassVariant.fromModifier(false, new ItemStack(Items.DRAGON_EGG)), StyleGlassVariant.ENDER, "Dragon egg when enabled");
            var itemName = net.minecraft.core.component.DataComponents.ITEM_NAME;
            var epic = net.minecraft.world.item.Rarity.EPIC;
            // Network Nulls (AE2 / RS lanes): the mod's controller makes them in the Workbench, named and Epic.
            for (String[] mod : new String[][]{{"ae2", "ae2:controller", "AENull"}, {"refinedstorage", "refinedstorage:controller", "RSNull"}}) {
                if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(mod[0])) continue;
                ItemStack controller = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(mod[1])));
                StyleGlassVariant expected = mod[0].equals("ae2") ? StyleGlassVariant.AE2 : StyleGlassVariant.RS;
                helper.assertValueEqual(StyleGlassVariant.fromModifier(false, controller), expected, mod[1] + " makes " + mod[2]);
                workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD));
                workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, controller);
                helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, player), "Apply " + mod[1]);
                ItemStack made = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
                helper.assertValueEqual(DeepNullInventory.getStyleVariant(made), expected, mod[2] + " design");
                helper.assertValueEqual(made.getHoverName().getString(), mod[2], mod[2] + " name");
                helper.assertValueEqual(made.getRarity(), epic, mod[2] + " is Epic");
                helper.assertTrue(workbench.resetStyleColors(player), "Reset " + mod[2]);
                dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setRareNullCraftingForTests(false);
                helper.assertValueEqual(StyleGlassVariant.fromModifier(false, controller), StyleGlassVariant.DEFAULT, mod[1] + " does nothing with crafting off");
                dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setRareNullCraftingForTests(true);
            }
            // Restyling a found rare Null takes its rare marks off.
            workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, new ItemStack(Items.SKELETON_SKULL));
            helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, player), "Enabled: a rare Null can be restyled");
            ItemStack plain = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
            assertPlainNullMarks(helper, plain, "after restyle");
            // A crafted rare Null gets the same marks as loot: item name (not an anvil name) and Epic.
            workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, new ItemStack(Items.CAKE));
            helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, player), "Enabled: cake makes a CakeNull");
            ItemStack crafted = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
            helper.assertValueEqual(crafted.getHoverName().getString(), "CakeNull", "Crafted CakeNull name");
            helper.assertFalse(crafted.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME), "Crafted name is the item name");
            helper.assertValueEqual(crafted.getRarity(), epic, "Crafted CakeNull is Epic");
            helper.assertTrue(workbench.resetStyleColors(player), "Enabled: reset");
            ItemStack reset = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
            assertPlainNullMarks(helper, reset, "after reset");
            // A Null blanked by an older build ("!item_name" / "!rarity" markers) is repaired.
            ItemStack blanked = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
            blanked.remove(itemName);
            blanked.remove(net.minecraft.core.component.DataComponents.RARITY);
            helper.assertTrue(StyleGlassVariant.repairRemovedDefaults(blanked), "Markers found on a blanked Null");
            assertPlainNullMarks(helper, blanked, "after repair");
            // A player's own name survives.
            ItemStack named = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
            named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Ores"));
            workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, named);
            workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, new ItemStack(Items.DRAGON_EGG));
            helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, player), "Enabled: dragon egg");
            helper.assertTrue(workbench.resetStyleColors(player), "Enabled: reset the EnderNull");
            helper.assertValueEqual(workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT).getHoverName().getString(), "Ores", "The player's name stays");
        } finally {
            dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setRareNullCraftingForTests(false);
        }
        helper.succeed();
    }

    /** Same name and rarity as a fresh Gold Null, with no item_name / rarity entry left in the stack's patch. */
    private static void assertPlainNullMarks(GameTestHelper helper, ItemStack stack, String when) {
        ItemStack fresh = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
        helper.assertValueEqual(stack.getHoverName().getString(), fresh.getHoverName().getString(), "Normal name " + when);
        helper.assertValueEqual(stack.getRarity(), fresh.getRarity(), "Normal rarity " + when);
        helper.assertTrue(stack.getComponentsPatch().get(net.minecraft.core.component.DataComponents.ITEM_NAME) == null
                && stack.getComponentsPatch().get(net.minecraft.core.component.DataComponents.RARITY) == null, "No name/rarity override or marker " + when);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_style_reset_refunds_the_glass_item(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, DeepNullGameTestSupport.deepNullStack(DeepNullTier.DIAMOND));
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, new ItemStack(Items.CREEPER_HEAD));
        helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, player), "Apply with a creeper head");
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, new ItemStack(Items.IRON_PICKAXE));
        helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, player), "Apply with a pickaxe over the creeper glass");
        helper.assertValueEqual(countInInventory(player, Items.CREEPER_HEAD), 1, "Replacing a glass variant hands back the item it used");

        helper.assertTrue(workbench.resetStyleColors(player), "Reset");
        ItemStack reset = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
        helper.assertValueEqual(DeepNullInventory.getStyleVariant(reset), StyleGlassVariant.DEFAULT, "Reset clears the glass variant");
        helper.assertValueEqual(countInInventory(player, Items.IRON_PICKAXE), 1, "Reset hands back the pickaxe");
        helper.assertTrue(workbench.getStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT).isEmpty(), "The refund goes to the player, not the style slot");

        helper.assertTrue(workbench.applyStyleColors(0x778899, 0x112233, player), "Apply right after Reset");
        ItemStack again = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
        helper.assertValueEqual(DeepNullInventory.getStyleVariant(again), StyleGlassVariant.DEFAULT, "No glass variant without a new item");
        helper.assertValueEqual(countInInventory(player, Items.IRON_PICKAXE), 1, "Apply after Reset uses nothing");
        helper.assertTrue(workbench.resetStyleColors(player), "A second Reset");
        helper.assertValueEqual(countInInventory(player, Items.IRON_PICKAXE), 1, "A second Reset refunds nothing more");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void jei_transfer_moves_real_stacks_and_never_feeds_a_filled_null_to_the_dampnull_craft(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        NullWorkbenchMenu menu = new NullWorkbenchMenu(0, player.getInventory(), workbench);
        NullWorkbenchRecipe dampRecipe = NullWorkbenchRecipes.byId(helper.getLevel(), DeepNullReforged.id("null_workbench/damp_null_0"));
        helper.assertTrue(dampRecipe != null, "The DampNull recipe exists");

        // DeepPC's repro: the only Null holds 64 redstone. JEI must not move it in, and nothing may be lost.
        ItemStack filled = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        new DeepNullInventory(DeepNullTier.REDSTONE, filled, helper.getLevel().registryAccess(), null)
                .setStackInSlot(0, new ItemStack(Items.REDSTONE, 64));
        player.getInventory().setItem(0, filled);
        player.getInventory().setItem(1, new ItemStack(ModItems.FLUID_UPGRADE.get()));
        helper.assertFalse(NullWorkbenchTransferSupport.canTransfer(menu, player, dampRecipe), "JEI won't offer a filled Null for a DampNull");
        helper.assertFalse(NullWorkbenchTransferSupport.executeTransfer(menu, player, dampRecipe), "The transfer does nothing");
        helper.assertValueEqual(new DeepNullInventory(DeepNullTier.REDSTONE, player.getInventory().getItem(0), helper.getLevel().registryAccess(), null)
                .getStackInSlot(0).getCount(), 64, "The Null still holds its redstone");
        helper.assertFalse(player.getInventory().getItem(1).isEmpty(), "The upgrade stays with the player");

        // With an empty named Null as well, JEI takes that one, the real stack with its name.
        ItemStack empty = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        empty.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Spare"));
        player.getInventory().setItem(2, empty);
        helper.assertTrue(NullWorkbenchTransferSupport.executeTransfer(menu, player, dampRecipe), "The transfer runs");
        ItemStack moved = workbench.getStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START);
        helper.assertValueEqual(moved.getHoverName().getString(), "Spare", "The real Null moved in, name and all");
        helper.assertFalse(player.getInventory().getItem(0).isEmpty(), "The filled Null stayed with the player");
        helper.assertTrue(player.getInventory().getItem(2).isEmpty(), "The empty Null left the inventory");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_shift_click_fills_the_open_tab(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        NullWorkbenchMenu menu = new NullWorkbenchMenu(0, player.getInventory(), workbench);
        int playerSlot = menu.slots.size() - 9; // first hotbar slot
        player.getInventory().setItem(0, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        menu.quickMoveStack(player, playerSlot);
        helper.assertTrue(workbench.getStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START).getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullItem,
                "On the Craft tab a Null goes into the Craft grid");
        helper.assertTrue(workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT).isEmpty(), "Not into the hidden Sync slot");

        helper.assertTrue(menu.clickMenuButton(player, NullWorkbenchMenu.BUTTON_TAB_BASE + NullWorkbenchMenu.TAB_SYNC), "Switch to Sync");
        player.getInventory().setItem(0, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        menu.quickMoveStack(player, playerSlot);
        helper.assertFalse(workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT).isEmpty(), "On the Sync tab a Null goes into the Null slot");

        helper.assertTrue(menu.clickMenuButton(player, NullWorkbenchMenu.BUTTON_TAB_BASE + NullWorkbenchMenu.TAB_STYLE), "Switch to Style");
        player.getInventory().setItem(0, new ItemStack(ModItems.SYNCHRONIZER.get()));
        menu.quickMoveStack(player, playerSlot);
        helper.assertTrue(workbench.getStackInSlot(NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT).isEmpty(), "The Style tab has no slot for a Synchronizer");
        helper.assertFalse(player.getInventory().getItem(0).isEmpty(), "So it stays with the player");
        player.getInventory().setItem(0, new ItemStack(Items.CREEPER_HEAD));
        menu.quickMoveStack(player, playerSlot);
        helper.assertFalse(workbench.getStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT).isEmpty(), "A style item goes into the style slot");
        helper.succeed();
    }

    private static int countInInventory(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.Item item) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(item)) {
                count += player.getInventory().getItem(slot).getCount();
            }
        }
        return count;
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_damp_null_craft_refuses_held_items_and_keeps_name(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        int nullSlot = NullWorkbenchBlockEntity.INPUT_SLOT_START;
        int upgradeSlot = NullWorkbenchBlockEntity.INPUT_SLOT_START + 1;

        // A Null that still holds items is refused, so nothing is wiped.
        ItemStack filled = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        new DeepNullInventory(DeepNullTier.IRON, filled, helper.getLevel().registryAccess(), null)
                .setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 32));
        workbench.getItemHandler().setStackInSlot(nullSlot, filled);
        workbench.getItemHandler().setStackInSlot(upgradeSlot, new ItemStack(ModItems.FLUID_UPGRADE.get()));
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, 80);
        helper.assertTrue(workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).isEmpty(), "No DampNull from a Null that holds items");
        ItemStack stillThere = workbench.getStackInSlot(nullSlot);
        helper.assertValueEqual(new DeepNullInventory(DeepNullTier.IRON, stillThere, helper.getLevel().registryAccess(), null)
                .getStackInSlot(0).getCount(), 32, "The Null keeps its items");
        helper.assertFalse(workbench.getStackInSlot(upgradeSlot).isEmpty(), "The Fluid Upgrade is not used");

        // An empty Null with no upgrades makes a DampNull.
        ItemStack named = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Tank"));
        workbench.getItemHandler().setStackInSlot(nullSlot, named);
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, 80);
        ItemStack damp = workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT);
        helper.assertTrue(damp.is(ModItems.IRON_DAMP_NULL.get()), "An empty Null becomes a DampNull");
        helper.assertValueEqual(damp.getHoverName().getString(), "Tank", "The DampNull keeps the Null's name");
        helper.assertTrue(workbench.getStackInSlot(nullSlot).isEmpty(), "The Null is used up");
        helper.assertTrue(workbench.getStackInSlot(upgradeSlot).isEmpty(), "The Fluid Upgrade is used up");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_damp_null_craft_hands_back_upgrades_a_damp_null_cannot_hold(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var grid = workbench.getItemHandler();
        int start = NullWorkbenchBlockEntity.INPUT_SLOT_START;
        net.minecraft.world.item.Item[] installed = {
                ModItems.FILTER_UPGRADE.get(), ModItems.FLUID_UPGRADE.get(), ModItems.AUTO_FEEDING_UPGRADE.get(), ModItems.AUTO_SMELTING_UPGRADE.get(), ModItems.GAS_UPGRADE.get()
        };
        DeepNullUpgradeType[] types = {
                DeepNullUpgradeType.FILTER, DeepNullUpgradeType.FLUID, DeepNullUpgradeType.AUTO_FEEDING, DeepNullUpgradeType.AUTO_SMELTING, DeepNullUpgradeType.GAS
        };
        ItemStack source = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        DeepNullInventory sourceInventory = new DeepNullInventory(DeepNullTier.IRON, source, helper.getLevel().registryAccess(), null);
        for (int i = 0; i < installed.length; i++) {
            sourceInventory.getUpgradeHandler().setStackInSlot(types[i].slot(), new ItemStack(installed[i]));
        }
        sourceInventory.setFilterOthersAllowed(false);

        // The craft goes ahead, and the upgrades queue behind the output slot instead of landing in the grid.
        grid.setStackInSlot(start, source.copy());
        grid.setStackInSlot(start + 1, new ItemStack(ModItems.FLUID_UPGRADE.get()));
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, 80);
        ItemStack damp = workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).copy();
        helper.assertTrue(damp.is(ModItems.IRON_DAMP_NULL.get()), "The Null becomes a DampNull");
        for (int slot = start; slot < start + NullWorkbenchBlockEntity.INPUT_SLOT_COUNT; slot++) {
            helper.assertTrue(grid.getStackInSlot(slot).isEmpty(), "Nothing is handed back into the grid");
        }
        int queued = workbench.getQueuedOutputCount();
        helper.assertTrue(queued > 0, "Upgrades the DampNull can't hold are queued");

        // A new craft can't start while the queue still has items.
        grid.setStackInSlot(start, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        grid.setStackInSlot(start + 1, new ItemStack(ModItems.FLUID_UPGRADE.get()));
        grid.setStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, 80);
        helper.assertFalse(workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).is(ModItems.IRON_DAMP_NULL.get()), "No second DampNull while upgrades are queued");
        helper.assertFalse(grid.getStackInSlot(start).isEmpty(), "The next Null waits in the grid");
        grid.setStackInSlot(start, ItemStack.EMPTY);
        grid.setStackInSlot(start + 1, ItemStack.EMPTY);
        List<ItemStack> handedBack = new ArrayList<>();
        handedBack.add(workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).copy());
        queued--;

        // Each take lets the next queued upgrade into the output slot, one at a time.
        grid.setStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
        for (int i = 0; i < queued; i++) {
            DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, 1);
            ItemStack next = workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT);
            helper.assertValueEqual(next.getCount(), 1, "One queued upgrade comes out at a time");
            handedBack.add(next.copy());
            grid.setStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
        }
        helper.assertValueEqual(workbench.getQueuedOutputCount(), 0, "The queue is empty once everything is taken");

        var dampUpgrades = new DeepNullInventory(DeepNullTier.IRON, damp, helper.getLevel().registryAccess(), null).getUpgradeHandler();
        var sourceUpgrades = new DeepNullInventory(DeepNullTier.IRON, source, helper.getLevel().registryAccess(), null).getUpgradeHandler();
        for (net.minecraft.world.item.Item upgrade : installed) {
            int wasInstalled = 0;
            for (int slot = 0; slot < sourceUpgrades.getSlots(); slot++) {
                if (sourceUpgrades.getStackInSlot(slot).is(upgrade)) {
                    wasInstalled++;
                }
            }
            if (wasInstalled == 0) {
                continue; // this Null can't hold it here (Gas needs Mekanism)
            }
            int onDamp = 0;
            for (int slot = 0; slot < dampUpgrades.getSlots(); slot++) {
                if (dampUpgrades.getStackInSlot(slot).is(upgrade)) {
                    onDamp += dampUpgrades.getStackInSlot(slot).getCount();
                }
            }
            int fromQueue = 0;
            for (ItemStack stack : handedBack) {
                if (stack.is(upgrade)) {
                    fromQueue += stack.getCount();
                }
            }
            helper.assertValueEqual(onDamp + fromQueue, 1, upgrade + " is kept exactly once");
        }
        helper.assertTrue(handedBack.stream().anyMatch(stack -> stack.is(ModItems.AUTO_SMELTING_UPGRADE.get())), "The Auto-Smelting Upgrade comes out after the DampNull");
        helper.assertTrue(dampUpgrades.getStackInSlot(DeepNullUpgradeType.FILTER.slot()).is(ModItems.FILTER_UPGRADE.get()), "The Filter Upgrade stays installed");
        helper.assertTrue(new DeepNullInventory(DeepNullTier.IRON, damp, helper.getLevel().registryAccess(), null).getFilter().othersAllowed(), "The DeepNull's item filter doesn't block the DampNull's fluids");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_queued_upgrades_survive_a_reload_and_drop_when_broken(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var grid = workbench.getItemHandler();
        int start = NullWorkbenchBlockEntity.INPUT_SLOT_START;
        ItemStack source = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        new DeepNullInventory(DeepNullTier.IRON, source, helper.getLevel().registryAccess(), null)
                .getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.AUTO_SMELTING.slot(), new ItemStack(ModItems.AUTO_SMELTING_UPGRADE.get()));
        grid.setStackInSlot(start, source);
        grid.setStackInSlot(start + 1, new ItemStack(ModItems.FLUID_UPGRADE.get()));
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, 80);
        helper.assertTrue(workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).is(ModItems.IRON_DAMP_NULL.get()), "The DampNull is made");
        helper.assertValueEqual(workbench.getQueuedOutputCount(), 1, "The Auto-Smelting Upgrade is queued");

        // The queue is saved with the block.
        var saved = workbench.saveWithoutMetadata(helper.getLevel().registryAccess());
        NullWorkbenchBlockEntity reloaded = new NullWorkbenchBlockEntity(workbench.getBlockPos(), workbench.getBlockState());
        reloaded.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertValueEqual(reloaded.getQueuedOutputCount(), 1, "The queue survives a save and load");

        // Breaking the Workbench drops the queued upgrade too.
        helper.destroyBlock(WORKBENCH_POS);
        helper.runAfterDelay(2, () -> {
            helper.assertItemEntityPresent(ModItems.AUTO_SMELTING_UPGRADE.get(), WORKBENCH_POS, 3.0);
            helper.assertItemEntityPresent(ModItems.IRON_DAMP_NULL.get(), WORKBENCH_POS, 3.0);
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_backup_and_restore_round_trip(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        ItemStack sourceNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
        DeepNullInventory sourceInventory = new DeepNullInventory(DeepNullTier.GOLD, sourceNull, helper.getLevel().registryAccess(), null);
        sourceInventory.setAutoPickupEnabled(false);
        sourceInventory.setStyle(0x223344, 0x556677, StyleGlassVariant.PICKAXE);
        sourceInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 32));
        sourceInventory.setExtractionMode(0, ItemExtractionMode.KEEP_16);
        sourceInventory.setStackInSlot(1, new ItemStack(Items.DIRT, 32));
        sourceInventory.setCustomExtractionMinimum(1, 5);
        sourceInventory.setStackInSlot(1, ItemStack.EMPTY);
        sourceInventory.setExtractionMode(2, ItemExtractionMode.KEEP_ALL);

        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, sourceNull);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT, new ItemStack(ModItems.SYNCHRONIZER.get()));
        helper.assertTrue(workbench.startBackup(), "Workbench backup should start");
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, workbench.getSyncDuration());

        ItemStack backedUpNull = workbench.getStackInSlot(NullWorkbenchBlockEntity.SYNC_NULL_OUTPUT_SLOT);
        ItemStack backedUpSynchronizer = workbench.getStackInSlot(NullWorkbenchBlockEntity.SYNC_SYNCHRONIZER_OUTPUT_SLOT);
        helper.assertFalse(backedUpNull.isEmpty(), "Backup should output the original Null");
        helper.assertTrue(SynchronizerItem.hasConfiguration(backedUpSynchronizer), "Backup should output a configured Synchronizer");

        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.SYNC_NULL_OUTPUT_SLOT, ItemStack.EMPTY);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.SYNC_SYNCHRONIZER_OUTPUT_SLOT, ItemStack.EMPTY);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD));
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT, backedUpSynchronizer);
        helper.assertTrue(workbench.startRestore(), "Workbench restore should start");
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, workbench.getSyncDuration());

        ItemStack restoredNull = workbench.getStackInSlot(NullWorkbenchBlockEntity.SYNC_NULL_OUTPUT_SLOT);
        helper.assertFalse(restoredNull.isEmpty(), "Restore should output the configured Null");
        DeepNullInventory restoredInventory = new DeepNullInventory(DeepNullTier.GOLD, restoredNull, helper.getLevel().registryAccess(), null);
        helper.assertFalse(restoredInventory.isAutoPickupEnabled(), "Restore should preserve auto-pickup state");
        helper.assertValueEqual(restoredInventory.getFrameColor(), 0x223344, "Restore should preserve frame color");
        helper.assertValueEqual(restoredInventory.getGlassColor(), 0x556677, "Restore should preserve glass color");
        helper.assertValueEqual(restoredInventory.getStyleVariant(), StyleGlassVariant.PICKAXE, "Restore should preserve style variant");
        helper.assertValueEqual(restoredInventory.getExtractionMode(0), ItemExtractionMode.KEEP_16, "Restore copies extraction modes exactly");
        helper.assertValueEqual(restoredInventory.getExtractionMinimum(1), 5, "Restore copies a custom amount on a slot that is empty");
        helper.assertValueEqual(restoredInventory.getExtractionMode(2), ItemExtractionMode.KEEP_ALL, "Restore copies a mode set on an empty slot");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_transfer_support_moves_recipe_inputs_from_player_inventory(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();

        NullWorkbenchMenu menu = new NullWorkbenchMenu(0, player.getInventory(), workbench);
        NullWorkbenchRecipe recipe = NullWorkbenchRecipes.all(helper.getLevel()).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList().stream()
                .filter(candidate -> candidate.result().is(ModItems.REDSTONE_PANEL.get()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing redstone panel workbench recipe"));

        player.getInventory().setItem(0, new ItemStack(Items.REDSTONE, 16));
        player.getInventory().setItem(1, new ItemStack(Items.COAL_BLOCK, 10));
        player.getInventory().setItem(2, new ItemStack(Items.GLASS_PANE, 1));
        player.getInventory().setItem(3, new ItemStack(Items.RED_DYE, 1));

        helper.assertTrue(NullWorkbenchTransferSupport.canTransfer(menu, player, recipe), "Workbench JEI transfer support should detect available player ingredients");
        helper.assertTrue(NullWorkbenchTransferSupport.executeTransfer(menu, player, recipe), "Workbench JEI transfer support should move items into the workbench");
        helper.assertValueEqual(workbench.getStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START).getCount(), 16, "Workbench input 0 should receive the tier ingredient");
        helper.assertValueEqual(workbench.getStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START + 1).getCount(), 10, "Workbench input 1 should receive coal blocks");
        helper.assertValueEqual(workbench.getStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START + 2).getCount(), 1, "Workbench input 2 should receive the pane");
        helper.assertValueEqual(workbench.getStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START + 3).getCount(), 1, "Workbench input 3 should receive the dye");
        helper.assertTrue(player.getInventory().getItem(0).isEmpty(), "Workbench transfer should consume moved player ingredients");
        helper.succeed();
    }

    private static NullWorkbenchRecipe findRecipeByResult(ItemStack result, List<NullWorkbenchRecipe> recipes) {
        return recipes.stream()
                .filter(recipe -> ItemStack.isSameItemSameComponents(recipe.result(), result) && recipe.result().getCount() == result.getCount())
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing workbench recipe for " + result));
    }

    private static void assertIngredient(GameTestHelper helper, NullWorkbenchRecipe recipe, Item item, int count, String label) {
        helper.assertTrue(
                recipe.ingredients().stream().anyMatch(ingredient -> ingredient.accepts(new ItemStack(item)) && ingredient.count() == count),
                "Missing ingredient for " + label
        );
    }

    private static Item tierItem(DeepNullTier tier) {
        return switch (tier) {
            case REDSTONE -> Items.REDSTONE;
            case LAPIS -> Items.LAPIS_LAZULI;
            case IRON -> Items.IRON_INGOT;
            case GOLD -> Items.GOLD_INGOT;
            case DIAMOND -> Items.DIAMOND;
            case EMERALD -> Items.EMERALD;
            case CREATIVE -> throw new IllegalArgumentException("Creative tier has no crafting recipe");
        };
    }

    private static Item tierDye(DeepNullTier tier) {
        return switch (tier) {
            case REDSTONE -> Items.RED_DYE;
            case LAPIS -> Items.BLUE_DYE;
            case IRON -> Items.WHITE_DYE;
            case GOLD -> Items.YELLOW_DYE;
            case DIAMOND -> Items.CYAN_DYE;
            case EMERALD -> Items.GREEN_DYE;
            case CREATIVE -> throw new IllegalArgumentException("Creative tier has no crafting recipe");
        };
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_refreshes_an_inserted_ender_linked_null(GameTestHelper helper) {
        BlockPos relativeDockPos = new BlockPos(3, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(absoluteDockPos) instanceof DeepNullDockBlockEntity dock)) {
            helper.fail("Expected DeepNull Dock block entity at " + relativeDockPos);
            return;
        }

        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory dockInventory = dock.createInventory();
        if (dockInventory == null) {
            helper.fail("Docked DeepNull inventory was not created");
            return;
        }
        dockInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 4));
        dockInventory.setSelectedSlot(0);

        ItemStack linkedNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory linkedInventory = new DeepNullInventory(DeepNullTier.REDSTONE, linkedNull, helper.getLevel().registryAccess(), null);
        linkedInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE));
        linkedInventory.setSelectedSlot(0);
        ItemStack enderUpgrade = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(enderUpgrade, helper.getLevel().dimension(), absoluteDockPos, false, DeepNullTier.REDSTONE);
        linkedInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), enderUpgrade);

        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, linkedNull);
        DeepNullInventory changedDock = dock.createInventory();
        changedDock.setStackInSlot(0, new ItemStack(Items.DIRT, 7));
        changedDock.setSelectedSlot(0);
        helper.assertTrue(
                DeepNullInventory.peekSelectedForRender(linkedNull, false, helper.getLevel().registryAccess()).itemStack().is(Items.COBBLESTONE),
                "Workbench Null mirror should begin stale before its refresh tick"
        );

        helper.runAfterDelay(6L, () -> {
            DeepNullInventory.SelectedRenderPreview refreshed = DeepNullInventory.peekSelectedForRender(
                    workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT),
                    false,
                    helper.getLevel().registryAccess()
            );
            helper.assertTrue(refreshed.itemStack().is(Items.DIRT), "Workbench should refresh linked Null contents while it remains inserted");
            helper.assertValueEqual(refreshed.itemStack().getCount(), 7, "Workbench linked preview should preserve the docked count");
            workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT, new ItemStack(ModItems.SYNCHRONIZER.get()));
            helper.assertTrue(workbench.startBackup(), "Begin a backup of the linked Null");
            dock.createInventory().setStackInSlot(0, new ItemStack(Items.DIRT, 11));
            helper.runAfterDelay(6L, () -> {
                var preview = DeepNullInventory.peekSelectedForRender(workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT), false,
                        helper.getLevel().registryAccess());
                helper.assertValueEqual(preview.itemStack().getCount(), 11, "Second dock edit must reach the workbench");
                helper.assertTrue(workbench.isSyncing() && workbench.getSyncProgress() > 0, "Mirror refresh must not cancel backup");
                helper.succeed();
            });
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void placed_workbench_has_both_halves_for_every_facing_and_breaks_as_one(GameTestHelper helper) {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        BlockPos base = new BlockPos(2, 1, 2);
        BlockPos mainPos = base.above();
        float[] yaws = {0.0F, 90.0F, 180.0F, 270.0F};
        for (float yaw : yaws) {
            helper.setBlock(base, net.minecraft.world.level.block.Blocks.STONE);
            player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 6.0D, 2.5D)));
            player.setYRot(yaw);
            player.setYHeadRot(yaw);
            ItemStack stack = new ItemStack(ModItems.NULL_WORKBENCH.get());
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
            BlockPos absoluteBase = helper.absolutePos(base);
            var hit = new net.minecraft.world.phys.BlockHitResult(
                    net.minecraft.world.phys.Vec3.atBottomCenterOf(absoluteBase.above()),
                    net.minecraft.core.Direction.UP, absoluteBase, false);
            stack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));

            // The clicked block is the left half (extension) and the main half is added on the player's right.
            var look = net.minecraft.core.Direction.fromYRot(yaw);
            BlockPos extensionPos = mainPos;
            var extensionState = helper.getBlockState(extensionPos);
            helper.assertTrue(extensionState.is(ModBlocks.NULL_WORKBENCH.get()), "The Workbench is placed (yaw " + yaw + ")");
            helper.assertValueEqual(extensionState.getValue(NullWorkbenchBlock.PART), NullWorkbenchPart.EXTENSION, "The clicked block is the left half");
            var facing = extensionState.getValue(NullWorkbenchBlock.FACING);
            helper.assertValueEqual(facing, look, "The Workbench faces the way the player looks (yaw " + yaw + ")");
            BlockPos realMainPos = extensionPos.relative(look.getClockWise());
            var mainState = helper.getBlockState(realMainPos);
            helper.assertTrue(mainState.is(ModBlocks.NULL_WORKBENCH.get()), "The main half is on the player's right, facing " + facing);
            helper.assertValueEqual(mainState.getValue(NullWorkbenchBlock.PART), NullWorkbenchPart.MAIN, "The right half is the main half, facing " + facing);
            helper.assertValueEqual(mainState.getValue(NullWorkbenchBlock.FACING), facing, "Both halves face the same way");
            helper.assertValueEqual(realMainPos.relative(facing.getCounterClockWise()), extensionPos, "The halves join the way the model expects");

            helper.getLevel().destroyBlock(helper.absolutePos(extensionPos), false);
            helper.assertBlockNotPresent(ModBlocks.NULL_WORKBENCH.get(), realMainPos);
            helper.assertBlockNotPresent(ModBlocks.NULL_WORKBENCH.get(), extensionPos);
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void breaking_either_workbench_half_drops_one_workbench(GameTestHelper helper) {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        BlockPos base = new BlockPos(2, 1, 2);
        for (boolean breakMain : new boolean[]{true, false}) {
            helper.setBlock(base, net.minecraft.world.level.block.Blocks.STONE);
            player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 3.0D, 0.5D)));
            ItemStack stack = new ItemStack(ModItems.NULL_WORKBENCH.get());
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
            BlockPos absoluteBase = helper.absolutePos(base);
            stack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atBottomCenterOf(absoluteBase.above()),
                            net.minecraft.core.Direction.UP, absoluteBase, false)));
            // The clicked block is the left half; the main half sits on the placer's right.
            BlockPos extensionPos = base.above();
            var facing = helper.getBlockState(extensionPos).getValue(NullWorkbenchBlock.FACING);
            BlockPos mainPos = extensionPos.relative(facing.getClockWise());
            helper.assertTrue(helper.getBlockState(mainPos).is(ModBlocks.NULL_WORKBENCH.get()), "Both halves are placed");
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
            player.gameMode.destroyBlock(helper.absolutePos(breakMain ? mainPos : extensionPos));
            helper.assertBlockNotPresent(ModBlocks.NULL_WORKBENCH.get(), mainPos);
            helper.assertBlockNotPresent(ModBlocks.NULL_WORKBENCH.get(), extensionPos);
            // Stay near this test's own blocks and only touch Workbench drops: tests run side by side, and a
            // wide sweep that discards every item entity can remove another test's drops.
            var area = new net.minecraft.world.phys.AABB(helper.absolutePos(base)).inflate(3.0D);
            int dropped = 0;
            for (var entity : helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area)) {
                if (entity.getItem().is(ModItems.NULL_WORKBENCH.get())) {
                    dropped += entity.getItem().getCount();
                    entity.discard();
                }
            }
            helper.assertValueEqual(dropped, 1, "Breaking the " + (breakMain ? "main" : "second") + " half drops one Workbench");
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_trim_template_sets_pattern_and_reset_refunds_it(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        var handler = workbench.getItemHandler();
        helper.assertFalse(handler.isItemValid(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT, new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)),
                "The Netherite upgrade template is not a trim");
        helper.assertTrue(handler.isItemValid(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT, new ItemStack(Items.EYE_ARMOR_TRIM_SMITHING_TEMPLATE)),
                "The Eye template is accepted");
        helper.assertFalse(handler.isItemValid(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT, new ItemStack(Items.CREEPER_HEAD)),
                "Only smithing templates go in the Template slot");
        helper.assertTrue(handler.isItemValid(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT, new ItemStack(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE)),
                "The Sentry template is accepted");

        handler.setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD));
        handler.setStackInSlot(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT, new ItemStack(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, 2));
        helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, 0xCB2B18, player), "Apply with a Sentry template");
        styledBackToNullSlot(workbench);
        ItemStack trimmed = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
        DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(trimmed, DeepNullTier.GOLD, false);
        helper.assertValueEqual(style.trimPattern(), NullTrimPattern.SENTRY, "The template sets the trim pattern");
        helper.assertValueEqual(style.trimColor(), 0xCB2B18, "The trim colour is applied");
        helper.assertValueEqual(workbench.getStackInSlot(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT).getCount(), 1, "One template is used");

        // Recolouring alone keeps the pattern and uses no template.
        handler.setStackInSlot(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT, ItemStack.EMPTY);
        helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, 0x3C68C7, player), "Recolour the trim");
        styledBackToNullSlot(workbench);
        style = DeepNullInventory.readStyleRenderData(workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT), DeepNullTier.GOLD, false);
        helper.assertValueEqual(style.trimPattern(), NullTrimPattern.SENTRY, "Recolouring keeps the pattern");
        helper.assertValueEqual(style.trimColor(), 0x3C68C7, "Recolouring changes the trim colour");

        // A new pattern hands back the template it replaces.
        handler.setStackInSlot(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT, new ItemStack(Items.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE));
        helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, 0x3C68C7, player), "Apply with a Bolt template");
        styledBackToNullSlot(workbench);
        helper.assertValueEqual(DeepNullInventory.getTrimPattern(workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT)), NullTrimPattern.BOLT, "Bolt replaces Sentry");
        helper.assertValueEqual(countInInventory(player, Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE), 1, "The Sentry template comes back");

        helper.assertTrue(workbench.resetStyleColors(player), "Reset");

        styledBackToNullSlot(workbench);
        ItemStack reset = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
        helper.assertValueEqual(DeepNullInventory.getTrimPattern(reset), NullTrimPattern.NONE, "Reset clears the trim");
        helper.assertFalse(DeepNullInventory.hasCustomStyle(reset), "Reset restores the default look");
        helper.assertValueEqual(countInInventory(player, Items.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE), 1, "Reset hands back the Bolt template");
        helper.assertTrue(workbench.resetStyleColors(player), "A second Reset");
        styledBackToNullSlot(workbench);
        helper.assertValueEqual(countInInventory(player, Items.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE), 1, "A second Reset refunds nothing more");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_saved_before_the_template_slot_loads_and_keeps_items(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        // A 4.3.x Workbench saved 10 slots.
        var old = new net.neoforged.neoforge.items.ItemStackHandler(10);
        old.setStackInSlot(0, new ItemStack(Items.DIAMOND, 5));
        old.setStackInSlot(9, new ItemStack(Items.EMERALD, 3));
        var saved = old.serializeNBT(helper.getLevel().registryAccess());
        workbench.getItemHandler().deserializeNBT(helper.getLevel().registryAccess(), saved);
        helper.assertValueEqual(workbench.getItemHandler().getSlots(), NullWorkbenchBlockEntity.SLOT_COUNT, "Old Workbench grows to the current slot count");
        helper.assertValueEqual(workbench.getItemHandler().getStackInSlot(0).getCount(), 5, "Slot 0 keeps its items");
        helper.assertValueEqual(workbench.getItemHandler().getStackInSlot(9).getCount(), 3, "Slot 9 keeps its items");
        helper.assertTrue(workbench.getItemHandler().getStackInSlot(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT).isEmpty(), "The new Template slot is empty and readable");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void every_vanilla_trim_template_has_its_own_null_trim(GameTestHelper helper) {
        for (NullTrimPattern pattern : NullTrimPattern.values()) {
            if (pattern == NullTrimPattern.NONE || pattern == NullTrimPattern.GENERIC) {
                continue;
            }
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace(pattern.id() + "_armor_trim_smithing_template"));
            helper.assertValueEqual(NullTrimPattern.fromTemplate(new ItemStack(item)), pattern, pattern.id() + " template");
        }
        helper.assertValueEqual(NullTrimPattern.values().length, 20, "NONE, 18 vanilla trims and the generic fallback");
        helper.assertValueEqual(NullTrimPattern.fromTemplate(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)), NullTrimPattern.NONE,
                "The Netherite upgrade is not a trim");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_trim_works_on_a_dampnull(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var handler = workbench.getItemHandler();
        handler.setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        handler.setStackInSlot(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT, new ItemStack(Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE));
        helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, 0x534B4D), "Apply a trim to a DampNull");
        styledBackToNullSlot(workbench);
        ItemStack trimmed = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
        helper.assertValueEqual(DeepNullInventory.getTrimPattern(trimmed), NullTrimPattern.SILENCE, "DampNulls take trims too");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void bundled_resource_packs_load_on_this_minecraft_version(GameTestHelper helper) {
        // replaceBlocksWithLegacy turns on the bundled legacy_blocks pack; a pack.mcmeta this version can't read crashes startup.
        int clientFormat = net.minecraft.SharedConstants.getCurrentVersion().getPackVersion(net.minecraft.server.packs.PackType.CLIENT_RESOURCES);
        for (String path : java.util.List.of("pack.mcmeta", "resourcepacks/legacy_blocks/pack.mcmeta")) {
            // Read through DeepNull's own mod container: the class loader can hand back another mod's pack.mcmeta.
            var file = net.fabricmc.loader.api.FabricLoader.getInstance()
                    .getModContainer(dev.deepdaddyttv.deepnullreforged.DeepNullReforged.MODID)
                    .flatMap(container -> container.findPath(path));
            helper.assertTrue(file.isPresent(), path + " is bundled");
            try (var stream = java.nio.file.Files.newInputStream(file.get())) {
                var json = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                var section = net.minecraft.server.packs.metadata.pack.PackMetadataSection.TYPE.fromJson(json.getAsJsonObject("pack"));
                var range = section.supportedFormats().orElse(new net.minecraft.util.InclusiveRange<>(section.packFormat(), section.packFormat()));
                helper.assertTrue(range.isValueInRange(clientFormat), path + " supports resource pack format " + clientFormat);
            } catch (RuntimeException | java.io.IOException exception) {
                helper.fail(path + " can't be read on this version: " + exception);
            }
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void legacy_block_recipes_stay_off_by_default(GameTestHelper helper) {
        var recipes = helper.getLevel().getServer().getRecipeManager();
        java.util.function.Predicate<String> present = id -> recipes.byKey(net.minecraft.resources.ResourceLocation.parse(id)).isPresent();
        helper.assertFalse(dev.deepdaddyttv.deepnullreforged.DeepNullConfig.replaceBlocksWithLegacy(), "replaceBlocksWithLegacy defaults to false");
        helper.assertTrue(present.test("deepnullreforged:deepnull_dock"), "The 5.0.0 Dock recipe is loaded");
        helper.assertTrue(present.test("deepnullreforged:null_workbench"), "The 5.0.0 Workbench recipe is loaded");
        helper.assertFalse(present.test("deepnullreforged:deepnull_dock_legacy"), "The original Dock recipe stays off");
        helper.assertFalse(present.test("deepnullreforged:null_workbench_legacy"), "The original Workbench recipe stays off");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void a_saved_workbench_keeps_its_layout_and_one_saved_before_5_0_0_turns(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        BlockPos main = new BlockPos(2, 2, 2);
        var facing = net.minecraft.core.Direction.SOUTH;
        BlockPos extension = main.relative(facing.getCounterClockWise());
        var state = ModBlocks.NULL_WORKBENCH.get().defaultBlockState().setValue(NullWorkbenchBlock.FACING, facing);
        helper.setBlock(extension, state.setValue(NullWorkbenchBlock.PART, dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart.EXTENSION));
        helper.setBlock(main, state.setValue(NullWorkbenchBlock.PART, dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart.MAIN));
        var bench = (NullWorkbenchBlockEntity) helper.getBlockEntity(main);

        // A 5.0.0 save reloads as 5.0.0: the Layout tag is read back, not left at the constructor's value.
        bench.setLayout(NullWorkbenchBlockEntity.LAYOUT_ORIGINAL);
        net.minecraft.nbt.CompoundTag original = bench.saveWithoutMetadata(registries);
        bench.setLayout(NullWorkbenchBlockEntity.LAYOUT_4_4);
        bench.loadWithComponents(original, registries);
        helper.assertValueEqual(bench.layout(), NullWorkbenchBlockEntity.LAYOUT_ORIGINAL, "A saved Layout is read back");

        // A pre-5.0.0 save has no Layout tag at all.
        bench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD));
        bench.setLayout(NullWorkbenchBlockEntity.LAYOUT_4_4);
        net.minecraft.nbt.CompoundTag legacy = bench.saveWithoutMetadata(registries);
        legacy.remove("Layout");
        bench.loadWithComponents(legacy, registries);
        helper.assertValueEqual(bench.layout(), NullWorkbenchBlockEntity.LAYOUT_ORIGINAL, "No Layout tag means the original placement");
        helper.runAfterDelay(2, () -> {
            helper.assertValueEqual(helper.getBlockState(extension).getValue(NullWorkbenchBlock.PART), dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart.MAIN,
                    "The reloaded pre-5.0.0 bench turns to the 5.0.0 placement");
            var moved = (NullWorkbenchBlockEntity) helper.getBlockEntity(extension);
            helper.assertFalse(moved.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT).isEmpty(), "Its contents moved with it");
            helper.assertValueEqual(moved.layout(), NullWorkbenchBlockEntity.LAYOUT_4_4, "Converted once");
            net.minecraft.nbt.CompoundTag resaved = moved.saveWithoutMetadata(registries);
            helper.assertValueEqual(resaved.getInt("Layout"), NullWorkbenchBlockEntity.LAYOUT_4_4, "The turned bench saves its new layout");
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void an_original_workbench_turns_round_to_keep_facing_its_placer(GameTestHelper helper) {
        // A pre-5.0.0 bench: facing points at the player who placed it, main half clicked, extension on its left.
        BlockPos main = new BlockPos(2, 2, 2);
        var facing = net.minecraft.core.Direction.SOUTH;
        BlockPos extension = main.relative(facing.getCounterClockWise());
        var state = ModBlocks.NULL_WORKBENCH.get().defaultBlockState().setValue(NullWorkbenchBlock.FACING, facing);
        helper.setBlock(extension, state.setValue(NullWorkbenchBlock.PART, dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart.EXTENSION));
        helper.setBlock(main, state.setValue(NullWorkbenchBlock.PART, dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart.MAIN));
        var old = (NullWorkbenchBlockEntity) helper.getBlockEntity(main);
        old.setLayout(NullWorkbenchBlockEntity.LAYOUT_ORIGINAL);
        old.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD));
        int before = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(main)).inflate(4)).size();
        helper.runAfterDelay(2, () -> {
            var newMain = helper.getBlockState(extension);
            helper.assertValueEqual(newMain.getValue(NullWorkbenchBlock.PART), dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart.MAIN, "The halves swap roles");
            helper.assertValueEqual(newMain.getValue(NullWorkbenchBlock.FACING), facing.getOpposite(), "Facing follows the 5.0.0 placement");
            helper.assertValueEqual(helper.getBlockState(main).getValue(NullWorkbenchBlock.PART), dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart.EXTENSION, "The old main half is now the extension");
            var moved = (NullWorkbenchBlockEntity) helper.getBlockEntity(extension);
            helper.assertFalse(moved.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT).isEmpty(), "The bench's contents moved with it");
            helper.assertValueEqual(moved.layout(), NullWorkbenchBlockEntity.LAYOUT_4_4, "Converted once");
            int after = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(main)).inflate(4)).size();
            helper.assertValueEqual(after, before, "Nothing dropped");
            helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(main)) == null, "The turned bench's new extension has no block entity of its own");
            var handler = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(main), net.minecraft.core.Direction.UP);
            helper.assertTrue(handler != null, "The new extension still exposes the bench");
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void a_stray_block_entity_on_the_extension_hands_its_items_to_the_bench(GameTestHelper helper) {
        BlockPos main = new BlockPos(2, 2, 2);
        var facing = net.minecraft.core.Direction.NORTH;
        BlockPos extension = main.relative(facing.getCounterClockWise());
        var state = ModBlocks.NULL_WORKBENCH.get().defaultBlockState().setValue(NullWorkbenchBlock.FACING, facing);
        var extensionState = state.setValue(NullWorkbenchBlock.PART, dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart.EXTENSION);
        helper.setBlock(extension, extensionState);
        helper.setBlock(main, state.setValue(NullWorkbenchBlock.PART, dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart.MAIN));
        // What 110f2ad left behind: a block entity on the extension holding items hoppers fed it.
        var stray = new NullWorkbenchBlockEntity(helper.absolutePos(extension), extensionState);
        helper.getLevel().setBlockEntity(stray);
        stray.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(extension)) == null, "The stray block entity is gone");
            var bench = (NullWorkbenchBlockEntity) helper.getBlockEntity(main);
            helper.assertFalse(bench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT).isEmpty(), "Its items are in the real bench");
            helper.succeed();
        });
    }

    /** On 1.21.1 Style Apply and Reset hand the Null out through the output slot; put it back to style it again. */
    private static void styledBackToNullSlot(NullWorkbenchBlockEntity workbench) {
        var handler = workbench.getItemHandler();
        ItemStack output = handler.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT);
        if (!output.isEmpty()) {
            handler.setStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
            handler.setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, output);
        }
    }
}
