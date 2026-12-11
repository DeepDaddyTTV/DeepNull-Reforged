package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.compat.GameTestAsserts;

import dev.deepdaddyttv.deepnullreforged.compat.Stacks;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import dev.deepdaddyttv.deepnullreforged.integration.jei.NullWorkbenchTransferSupport;
import dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(DeepNullReforged.MODID)
@PrefixGameTestTemplate(false)
public final class NullWorkbenchRegressionGameTests {
    private static final BlockPos WORKBENCH_POS = new BlockPos(1, 1, 1);

    private NullWorkbenchRegressionGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void null_workbench_recipe_catalog_stays_consistent(GameTestHelper helper) {
        List<NullWorkbenchRecipes.CraftRecipe> recipes = NullWorkbenchRecipes.all();
        GameTestAsserts.assertValueEqual(helper, recipes.size(), 18, "Null Workbench recipe count");

        for (DeepNullTier tier : DeepNullTier.values()) {
            if (tier.creative()) {
                continue;
            }

            NullWorkbenchRecipes.CraftRecipe deepRecipe = findRecipeByResult(DeepNullGameTestSupport.deepNullStack(tier), recipes);
            assertIngredient(helper, deepRecipe, tierItem(tier), 16, tier + " DeepNull tier ingredient");
            assertIngredient(helper, deepRecipe, Items.COAL_BLOCK, 10, tier + " DeepNull coal requirement");
            assertIngredient(helper, deepRecipe, Items.GLASS, 1, tier + " DeepNull glass requirement");
            assertIngredient(helper, deepRecipe, tierDye(tier), 1, tier + " DeepNull dye requirement");

            NullWorkbenchRecipes.CraftRecipe panelRecipe = findRecipeByResult(DeepNullGameTestSupport.panelStack(tier, 5), recipes);
            GameTestAsserts.assertValueEqual(helper, panelRecipe.result().getCount(), 5, tier + " panel output count");
            assertIngredient(helper, panelRecipe, tierItem(tier), 16, tier + " panel tier ingredient");
            assertIngredient(helper, panelRecipe, Items.COAL_BLOCK, 10, tier + " panel coal requirement");
            assertIngredient(helper, panelRecipe, Items.GLASS_PANE, 1, tier + " panel pane requirement");
            assertIngredient(helper, panelRecipe, tierDye(tier), 1, tier + " panel dye requirement");

            NullWorkbenchRecipes.CraftRecipe dampRecipe = findRecipeByResult(DeepNullGameTestSupport.dampNullStack(tier), recipes);
            assertIngredient(helper, dampRecipe, DeepNullGameTestSupport.deepNullStack(tier).getItem(), 1, tier + " DampNull DeepNull ingredient");
            assertIngredient(helper, dampRecipe, ModItems.FLUID_UPGRADE.get(), 1, tier + " DampNull fluid upgrade ingredient");
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void both_workbench_halves_expose_its_automation(GameTestHelper helper) {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        BlockPos base = new BlockPos(2, 1, 2);
        helper.setBlock(base, net.minecraft.world.level.block.Blocks.STONE);
        for (net.minecraft.core.Direction around : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            helper.setBlock(base.above().relative(around), net.minecraft.world.level.block.Blocks.AIR);
            helper.setBlock(base.relative(around), net.minecraft.world.level.block.Blocks.AIR);
        }
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 6.0D, 2.5D)));
        ItemStack stack = new ItemStack(ModItems.NULL_WORKBENCH.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        BlockPos absoluteBase = helper.absolutePos(base);
        stack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atBottomCenterOf(absoluteBase.above()),
                        net.minecraft.core.Direction.UP, absoluteBase, false)));
        BlockPos mainPos = base.above();
        var facing = helper.getBlockState(mainPos).getValue(dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.FACING);
        BlockPos extensionPos = mainPos.relative(facing.getCounterClockWise());
        var itemHandlerCap = net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER;
        for (BlockPos half : new BlockPos[]{mainPos, extensionPos}) {
            String name = half.equals(mainPos) ? "main" : "second";
            // Forge hoppers and pipes look capabilities up on the block entity, so the second half needs one too.
            var blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(half));
            GameTestAsserts.assertTrue(helper, blockEntity != null, "The " + name + " half has a block entity");
            for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
                GameTestAsserts.assertTrue(helper, blockEntity.getCapability(itemHandlerCap, side).isPresent(),
                        "The " + name + " half exposes the Workbench to automation from " + side);
                GameTestAsserts.assertTrue(helper, dev.deepdaddyttv.deepnullreforged.compat.Capabilities.block(helper.getLevel(),
                                itemHandlerCap, helper.absolutePos(half), side) != null,
                        "DeepNull's own lookup finds the Workbench through the " + name + " half from " + side);
            }
        }

        // A real hopper under the second half pulls from the Workbench.
        NullWorkbenchBlockEntity workbench = (NullWorkbenchBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(mainPos));
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 4));
        BlockPos hopperPos = extensionPos.below();
        helper.setBlock(hopperPos, net.minecraft.world.level.block.Blocks.HOPPER);
        helper.succeedWhen(() -> {
            var hopper = (net.minecraft.world.level.block.entity.HopperBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(hopperPos));
            int pulled = hopper.countItem(net.minecraft.world.item.Items.COBBLESTONE);
            GameTestAsserts.assertTrue(helper, pulled > 0, "A hopper under the second half pulls from the Workbench");
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void workbench_style_apply_and_reset_output_behave(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, DeepNullGameTestSupport.deepNullStack(DeepNullTier.DIAMOND));
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, new ItemStack(Items.CREEPER_HEAD));

        GameTestAsserts.assertTrue(helper, workbench.applyStyleColors(0x112233, 0x445566), "Workbench style apply should succeed");
        ItemStack styledOutput = workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT);
        GameTestAsserts.assertFalse(helper, styledOutput.isEmpty(), "Style apply should place the Null into the output slot");

        DeepNullInventory styledInventory = new DeepNullInventory(DeepNullTier.DIAMOND, styledOutput, helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, styledInventory.getFrameColor(), 0x112233, "Styled output frame color");
        GameTestAsserts.assertValueEqual(helper, styledInventory.getGlassColor(), 0x445566, "Styled output glass color");
        GameTestAsserts.assertValueEqual(helper, styledInventory.getStyleVariant(), StyleGlassVariant.CREEPER, "Styled output variant");
        GameTestAsserts.assertTrue(helper, workbench.getStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT).isEmpty(), "Style modifier should be consumed on apply");

        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, styledOutput);
        GameTestAsserts.assertTrue(helper, workbench.resetStyleColors(), "Workbench style reset should succeed");

        ItemStack resetOutput = workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT);
        DeepNullInventory resetInventory = new DeepNullInventory(DeepNullTier.DIAMOND, resetOutput, helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, resetInventory.getStyleVariant(), StyleGlassVariant.DEFAULT, "Style reset should clear the variant");
        GameTestAsserts.assertFalse(helper, DeepNullInventory.hasCustomStyle(resetOutput), "Style reset should restore the default look");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void workbench_style_reset_refunds_the_glass_item(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, DeepNullGameTestSupport.deepNullStack(DeepNullTier.DIAMOND));
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, new ItemStack(Items.CREEPER_HEAD));
        GameTestAsserts.assertTrue(helper, workbench.applyStyleColors(0x112233, 0x445566, player), "Apply with a creeper head");
        styledBackToInput(workbench);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, new ItemStack(Items.IRON_PICKAXE));
        GameTestAsserts.assertTrue(helper, workbench.applyStyleColors(0x112233, 0x445566, player), "Apply with a pickaxe over the creeper glass");
        styledBackToInput(workbench);
        GameTestAsserts.assertValueEqual(helper, countInInventory(player, Items.CREEPER_HEAD), 1, "Replacing a glass variant hands back the item it used");

        GameTestAsserts.assertTrue(helper, workbench.resetStyleColors(player), "Reset");
        ItemStack reset = styledBackToInput(workbench);
        GameTestAsserts.assertValueEqual(helper, DeepNullInventory.getStyleVariant(reset), StyleGlassVariant.DEFAULT, "Reset clears the glass variant");
        GameTestAsserts.assertValueEqual(helper, countInInventory(player, Items.IRON_PICKAXE), 1, "Reset hands back the pickaxe");
        GameTestAsserts.assertTrue(helper, workbench.getItemHandler().getStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT).isEmpty(), "The refund goes to the player, not the style slot");

        GameTestAsserts.assertTrue(helper, workbench.applyStyleColors(0x778899, 0x112233, player), "Apply right after Reset");
        ItemStack again = styledBackToInput(workbench);
        GameTestAsserts.assertValueEqual(helper, DeepNullInventory.getStyleVariant(again), StyleGlassVariant.DEFAULT, "No glass variant without a new item");
        GameTestAsserts.assertValueEqual(helper, countInInventory(player, Items.IRON_PICKAXE), 1, "Apply after Reset uses nothing");
        GameTestAsserts.assertTrue(helper, workbench.resetStyleColors(player), "A second Reset");
        GameTestAsserts.assertValueEqual(helper, countInInventory(player, Items.IRON_PICKAXE), 1, "A second Reset refunds nothing more");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void jei_transfer_moves_real_stacks_and_never_feeds_a_filled_null_to_the_dampnull_craft(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        NullWorkbenchMenu menu = new NullWorkbenchMenu(0, player.getInventory(), workbench);
        NullWorkbenchRecipes.CraftRecipe dampRecipe = NullWorkbenchTransferSupport.findRecipe(
                net.minecraft.core.Registry.ITEM.getKey(ModItems.REDSTONE_DAMP_NULL.get()));
        GameTestAsserts.assertTrue(helper, dampRecipe != null, "The DampNull recipe exists");

        // DeepPC's repro: the only Null holds 64 redstone. JEI must not move it in, and nothing may be lost.
        ItemStack filled = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        new DeepNullInventory(DeepNullTier.REDSTONE, filled, helper.getLevel().registryAccess(), null)
                .setStackInSlot(0, new ItemStack(Items.REDSTONE, 64));
        player.getInventory().setItem(0, filled);
        player.getInventory().setItem(1, new ItemStack(ModItems.FLUID_UPGRADE.get()));
        GameTestAsserts.assertFalse(helper, NullWorkbenchTransferSupport.canTransfer(menu, player, dampRecipe), "JEI won't offer a filled Null for a DampNull");
        GameTestAsserts.assertFalse(helper, NullWorkbenchTransferSupport.executeTransfer(menu, player, dampRecipe), "The transfer does nothing");
        GameTestAsserts.assertValueEqual(helper, new DeepNullInventory(DeepNullTier.REDSTONE, player.getInventory().getItem(0), helper.getLevel().registryAccess(), null)
                .getStackInSlot(0).getCount(), 64, "The Null still holds its redstone");
        GameTestAsserts.assertFalse(helper, player.getInventory().getItem(1).isEmpty(), "The upgrade stays with the player");

        // With an empty named Null as well, JEI takes that one, the real stack with its name.
        ItemStack empty = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        empty.setHoverName(net.minecraft.network.chat.Component.literal("Spare"));
        player.getInventory().setItem(2, empty);
        GameTestAsserts.assertTrue(helper, NullWorkbenchTransferSupport.executeTransfer(menu, player, dampRecipe), "The transfer runs");
        ItemStack moved = workbench.getStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START);
        GameTestAsserts.assertValueEqual(helper, moved.getHoverName().getString(), "Spare", "The real Null moved in, name and all");
        GameTestAsserts.assertFalse(helper, player.getInventory().getItem(0).isEmpty(), "The filled Null stayed with the player");
        GameTestAsserts.assertTrue(helper, player.getInventory().getItem(2).isEmpty(), "The empty Null left the inventory");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void workbench_shift_click_fills_the_open_tab(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        NullWorkbenchMenu menu = new NullWorkbenchMenu(0, player.getInventory(), workbench);
        int playerSlot = menu.slots.size() - 9; // first hotbar slot
        player.getInventory().setItem(0, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        menu.quickMoveStack(player, playerSlot);
        GameTestAsserts.assertTrue(helper, workbench.getItemHandler().getStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START).getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullItem,
                "On the Craft tab a Null goes into the Craft grid");
        GameTestAsserts.assertTrue(helper, workbench.getItemHandler().getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT).isEmpty(), "Not into the hidden Sync slot");

        GameTestAsserts.assertTrue(helper, menu.clickMenuButton(player, NullWorkbenchMenu.BUTTON_TAB_BASE + NullWorkbenchMenu.TAB_SYNC), "Switch to Sync");
        player.getInventory().setItem(0, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        menu.quickMoveStack(player, playerSlot);
        GameTestAsserts.assertFalse(helper, workbench.getItemHandler().getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT).isEmpty(), "On the Sync tab a Null goes into the Null slot");

        GameTestAsserts.assertTrue(helper, menu.clickMenuButton(player, NullWorkbenchMenu.BUTTON_TAB_BASE + NullWorkbenchMenu.TAB_STYLE), "Switch to Style");
        player.getInventory().setItem(0, new ItemStack(ModItems.SYNCHRONIZER.get()));
        menu.quickMoveStack(player, playerSlot);
        GameTestAsserts.assertTrue(helper, workbench.getItemHandler().getStackInSlot(NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT).isEmpty(), "The Style tab has no slot for a Synchronizer");
        GameTestAsserts.assertFalse(helper, player.getInventory().getItem(0).isEmpty(), "So it stays with the player");
        player.getInventory().setItem(0, new ItemStack(Items.CREEPER_HEAD));
        menu.quickMoveStack(player, playerSlot);
        GameTestAsserts.assertFalse(helper, workbench.getItemHandler().getStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT).isEmpty(), "A style item goes into the style slot");
        helper.succeed();
    }

    /** On this line Apply and Reset put the Null in the output slot; move it back so the next step can use it. */
    private static ItemStack styledBackToInput(NullWorkbenchBlockEntity workbench) {
        ItemStack styled = workbench.getItemHandler().getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, styled);
        return styled;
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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
        GameTestAsserts.assertTrue(helper, workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).isEmpty(), "No DampNull from a Null that holds items");
        ItemStack stillThere = workbench.getStackInSlot(nullSlot);
        GameTestAsserts.assertValueEqual(helper, new DeepNullInventory(DeepNullTier.IRON, stillThere, helper.getLevel().registryAccess(), null)
                .getStackInSlot(0).getCount(), 32, "The Null keeps its items");
        GameTestAsserts.assertFalse(helper, workbench.getStackInSlot(upgradeSlot).isEmpty(), "The Fluid Upgrade is not used");

        // An empty Null with no upgrades makes a DampNull.
        ItemStack named = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        named.setHoverName(net.minecraft.network.chat.Component.literal("Tank"));
        workbench.getItemHandler().setStackInSlot(nullSlot, named);
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, 80);
        ItemStack damp = workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT);
        GameTestAsserts.assertTrue(helper, damp.is(ModItems.IRON_DAMP_NULL.get()), "An empty Null becomes a DampNull");
        GameTestAsserts.assertValueEqual(helper, damp.getHoverName().getString(), "Tank", "The DampNull keeps the Null's name");
        GameTestAsserts.assertTrue(helper, workbench.getStackInSlot(nullSlot).isEmpty(), "The Null is used up");
        GameTestAsserts.assertTrue(helper, workbench.getStackInSlot(upgradeSlot).isEmpty(), "The Fluid Upgrade is used up");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void workbench_damp_null_craft_hands_back_upgrades_a_damp_null_cannot_hold(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var grid = workbench.getItemHandler();
        int start = NullWorkbenchBlockEntity.INPUT_SLOT_START;
        net.minecraft.world.item.Item[] installed = {
                ModItems.FILTER_UPGRADE.get(), ModItems.FLUID_UPGRADE.get(), ModItems.AUTO_FEEDING_UPGRADE.get(), ModItems.GAS_UPGRADE.get()
        };
        DeepNullUpgradeType[] types = {
                DeepNullUpgradeType.FILTER, DeepNullUpgradeType.FLUID, DeepNullUpgradeType.AUTO_FEEDING, DeepNullUpgradeType.GAS
        };
        ItemStack source = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        DeepNullInventory sourceInventory = new DeepNullInventory(DeepNullTier.IRON, source, helper.getLevel().registryAccess(), null);
        for (int i = 0; i < installed.length; i++) {
            sourceInventory.getUpgradeHandler().setStackInSlot(types[i].slot(), new ItemStack(installed[i]));
        }

        // The craft goes ahead, and the upgrades queue behind the output slot instead of landing in the grid.
        grid.setStackInSlot(start, source.copy());
        grid.setStackInSlot(start + 1, new ItemStack(ModItems.FLUID_UPGRADE.get()));
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, 80);
        ItemStack damp = workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).copy();
        GameTestAsserts.assertTrue(helper, damp.is(ModItems.IRON_DAMP_NULL.get()), "The Null becomes a DampNull");
        for (int slot = start; slot < start + NullWorkbenchBlockEntity.INPUT_SLOT_COUNT; slot++) {
            GameTestAsserts.assertTrue(helper, grid.getStackInSlot(slot).isEmpty(), "Nothing is handed back into the grid");
        }
        int queued = workbench.getQueuedOutputCount();
        GameTestAsserts.assertTrue(helper, queued > 0, "Upgrades the DampNull can't hold are queued");

        // A new craft can't start while the queue still has items.
        grid.setStackInSlot(start, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        grid.setStackInSlot(start + 1, new ItemStack(ModItems.FLUID_UPGRADE.get()));
        grid.setStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, 80);
        GameTestAsserts.assertFalse(helper, workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).is(ModItems.IRON_DAMP_NULL.get()), "No second DampNull while upgrades are queued");
        GameTestAsserts.assertFalse(helper, grid.getStackInSlot(start).isEmpty(), "The next Null waits in the grid");
        grid.setStackInSlot(start, ItemStack.EMPTY);
        grid.setStackInSlot(start + 1, ItemStack.EMPTY);
        List<ItemStack> handedBack = new java.util.ArrayList<>();
        handedBack.add(workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).copy());
        queued--;

        // Each take lets the next queued upgrade into the output slot, one at a time.
        grid.setStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
        for (int i = 0; i < queued; i++) {
            DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, 1);
            ItemStack next = workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT);
            GameTestAsserts.assertValueEqual(helper, next.getCount(), 1, "One queued upgrade comes out at a time");
            handedBack.add(next.copy());
            grid.setStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
        }
        GameTestAsserts.assertValueEqual(helper, workbench.getQueuedOutputCount(), 0, "The queue is empty once everything is taken");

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
            GameTestAsserts.assertValueEqual(helper, onDamp + fromQueue, 1, upgrade + " is kept exactly once");
        }
        GameTestAsserts.assertTrue(helper, handedBack.stream().anyMatch(stack -> stack.is(ModItems.FILTER_UPGRADE.get())), "The Filter Upgrade comes out after the DampNull");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void workbench_queued_upgrades_survive_a_reload_and_drop_when_broken(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var grid = workbench.getItemHandler();
        int start = NullWorkbenchBlockEntity.INPUT_SLOT_START;
        ItemStack source = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        new DeepNullInventory(DeepNullTier.IRON, source, helper.getLevel().registryAccess(), null)
                .getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), new ItemStack(ModItems.FILTER_UPGRADE.get()));
        grid.setStackInSlot(start, source);
        grid.setStackInSlot(start + 1, new ItemStack(ModItems.FLUID_UPGRADE.get()));
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, 80);
        GameTestAsserts.assertTrue(helper, workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).is(ModItems.IRON_DAMP_NULL.get()), "The DampNull is made");
        GameTestAsserts.assertValueEqual(helper, workbench.getQueuedOutputCount(), 1, "The Filter Upgrade is queued");

        // The queue is saved with the block.
        var saved = workbench.saveWithoutMetadata();
        NullWorkbenchBlockEntity reloaded = new NullWorkbenchBlockEntity(workbench.getBlockPos(), workbench.getBlockState());
        reloaded.load(saved);
        GameTestAsserts.assertValueEqual(helper, reloaded.getQueuedOutputCount(), 1, "The queue survives a save and load");

        // Breaking the Workbench drops the queued upgrade too.
        helper.destroyBlock(WORKBENCH_POS);
        helper.runAfterDelay(2, () -> {
            helper.assertItemEntityPresent(ModItems.FILTER_UPGRADE.get(), WORKBENCH_POS, 3.0);
            helper.assertItemEntityPresent(ModItems.IRON_DAMP_NULL.get(), WORKBENCH_POS, 3.0);
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void workbench_damp_null_craft_hands_back_a_linked_ender_card_on_its_channel(GameTestHelper helper) {
        BlockPos dockPos = new BlockPos(3, 1, 1);
        helper.setBlock(dockPos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(dockPos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        java.util.UUID channel = DeepNullInventory.linkDockedNull(dock, card);
        GameTestAsserts.assertTrue(helper, channel != null, "The card is linked to an item channel");

        ItemStack source = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        DeepNullInventory sourceInventory = new DeepNullInventory(DeepNullTier.IRON, source, helper.getLevel().registryAccess(), null);
        sourceInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), card);
        sourceInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), new ItemStack(ModItems.FILTER_UPGRADE.get()));

        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var grid = workbench.getItemHandler();
        grid.setStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START, source);
        grid.setStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START + 1, new ItemStack(ModItems.FLUID_UPGRADE.get()));
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, 80);
        ItemStack damp = workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).copy();
        GameTestAsserts.assertTrue(helper, damp.is(ModItems.IRON_DAMP_NULL.get()), "The Null becomes a DampNull");
        GameTestAsserts.assertTrue(helper, new DeepNullInventory(DeepNullTier.IRON, damp, helper.getLevel().registryAccess(), null)
                .getUpgradeHandler().getStackInSlot(DeepNullUpgradeType.ENDER.slot()).isEmpty(), "The item-channel card does not go on the DampNull");
        GameTestAsserts.assertValueEqual(helper, workbench.getQueuedOutputCount(), 2, "The Ender card and the Filter are queued");

        List<ItemStack> handedBack = new java.util.ArrayList<>();
        for (int i = 0; i < 2; i++) {
            grid.setStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
            DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, 1);
            handedBack.add(workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).copy());
        }
        GameTestAsserts.assertTrue(helper, handedBack.stream().anyMatch(stack -> stack.is(ModItems.FILTER_UPGRADE.get())), "The Filter comes back");
        GameTestAsserts.assertTrue(helper, handedBack.stream().anyMatch(stack -> stack.is(ModItems.ENDER_UPGRADE.get())
                && channel.equals(EnderUpgradeItem.getChannel(stack))), "The Ender card comes back still on its channel");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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
        GameTestAsserts.assertTrue(helper, workbench.startBackup(), "Workbench backup should start");
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, workbench.getSyncDuration());

        ItemStack backedUpNull = workbench.getStackInSlot(NullWorkbenchBlockEntity.SYNC_NULL_OUTPUT_SLOT);
        ItemStack backedUpSynchronizer = workbench.getStackInSlot(NullWorkbenchBlockEntity.SYNC_SYNCHRONIZER_OUTPUT_SLOT);
        GameTestAsserts.assertFalse(helper, backedUpNull.isEmpty(), "Backup should output the original Null");
        GameTestAsserts.assertTrue(helper, SynchronizerItem.hasConfiguration(backedUpSynchronizer), "Backup should output a configured Synchronizer");

        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.SYNC_NULL_OUTPUT_SLOT, ItemStack.EMPTY);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.SYNC_SYNCHRONIZER_OUTPUT_SLOT, ItemStack.EMPTY);
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD));
        workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT, backedUpSynchronizer);
        GameTestAsserts.assertTrue(helper, workbench.startRestore(), "Workbench restore should start");
        DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, workbench.getSyncDuration());

        ItemStack restoredNull = workbench.getStackInSlot(NullWorkbenchBlockEntity.SYNC_NULL_OUTPUT_SLOT);
        GameTestAsserts.assertFalse(helper, restoredNull.isEmpty(), "Restore should output the configured Null");
        DeepNullInventory restoredInventory = new DeepNullInventory(DeepNullTier.GOLD, restoredNull, helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertFalse(helper, restoredInventory.isAutoPickupEnabled(), "Restore should preserve auto-pickup state");
        GameTestAsserts.assertValueEqual(helper, restoredInventory.getFrameColor(), 0x223344, "Restore should preserve frame color");
        GameTestAsserts.assertValueEqual(helper, restoredInventory.getGlassColor(), 0x556677, "Restore should preserve glass color");
        GameTestAsserts.assertValueEqual(helper, restoredInventory.getStyleVariant(), StyleGlassVariant.PICKAXE, "Restore should preserve style variant");
        GameTestAsserts.assertValueEqual(helper, restoredInventory.getExtractionMode(0), ItemExtractionMode.KEEP_16, "Restore copies extraction modes exactly");
        GameTestAsserts.assertValueEqual(helper, restoredInventory.getExtractionMinimum(1), 5, "Restore copies a custom amount on a slot that is empty");
        GameTestAsserts.assertValueEqual(helper, restoredInventory.getExtractionMode(2), ItemExtractionMode.KEEP_ALL, "Restore copies a mode set on an empty slot");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void workbench_transfer_support_moves_recipe_inputs_from_player_inventory(GameTestHelper helper) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();

        NullWorkbenchMenu menu = new NullWorkbenchMenu(0, player.getInventory(), workbench);
        NullWorkbenchRecipes.CraftRecipe recipe = NullWorkbenchRecipes.all().stream()
                .filter(candidate -> candidate.result().is(ModItems.REDSTONE_PANEL.get()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing redstone panel workbench recipe"));

        player.getInventory().setItem(0, new ItemStack(Items.REDSTONE, 16));
        player.getInventory().setItem(1, new ItemStack(Items.COAL_BLOCK, 10));
        player.getInventory().setItem(2, new ItemStack(Items.GLASS_PANE, 1));
        player.getInventory().setItem(3, new ItemStack(Items.RED_DYE, 1));

        GameTestAsserts.assertTrue(helper, NullWorkbenchTransferSupport.canTransfer(menu, player, recipe), "Workbench JEI transfer support should detect available player ingredients");
        GameTestAsserts.assertTrue(helper, NullWorkbenchTransferSupport.executeTransfer(menu, player, recipe), "Workbench JEI transfer support should move items into the workbench");
        GameTestAsserts.assertValueEqual(helper, workbench.getStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START).getCount(), 16, "Workbench input 0 should receive the tier ingredient");
        GameTestAsserts.assertValueEqual(helper, workbench.getStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START + 1).getCount(), 10, "Workbench input 1 should receive coal blocks");
        GameTestAsserts.assertValueEqual(helper, workbench.getStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START + 2).getCount(), 1, "Workbench input 2 should receive the pane");
        GameTestAsserts.assertValueEqual(helper, workbench.getStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START + 3).getCount(), 1, "Workbench input 3 should receive the dye");
        GameTestAsserts.assertTrue(helper, player.getInventory().getItem(0).isEmpty(), "Workbench transfer should consume moved player ingredients");
        helper.succeed();
    }

    private static NullWorkbenchRecipes.CraftRecipe findRecipeByResult(ItemStack result, List<NullWorkbenchRecipes.CraftRecipe> recipes) {
        return recipes.stream()
                .filter(recipe -> Stacks.isSameItemSameComponents(recipe.result(), result) && recipe.result().getCount() == result.getCount())
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing workbench recipe for " + result));
    }

    private static void assertIngredient(GameTestHelper helper, NullWorkbenchRecipes.CraftRecipe recipe, Item item, int count, String label) {
        GameTestAsserts.assertTrue(helper, 
                recipe.ingredients().stream().anyMatch(ingredient -> ingredient.stack().is(item) && ingredient.stack().getCount() == count),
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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
        GameTestAsserts.assertTrue(helper, 
                DeepNullInventory.peekSelectedForRender(linkedNull, false, helper.getLevel().registryAccess()).itemStack().is(Items.COBBLESTONE),
                "Workbench Null mirror should begin stale before its refresh tick"
        );

        helper.runAfterDelay(6L, () -> {
            DeepNullInventory.SelectedRenderPreview refreshed = DeepNullInventory.peekSelectedForRender(
                    workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT),
                    false,
                    helper.getLevel().registryAccess()
            );
            GameTestAsserts.assertTrue(helper, refreshed.itemStack().is(Items.DIRT), "Workbench should refresh linked Null contents while it remains inserted");
            GameTestAsserts.assertValueEqual(helper, refreshed.itemStack().getCount(), 7, "Workbench linked preview should preserve the docked count");
            workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT, new ItemStack(ModItems.SYNCHRONIZER.get()));
            GameTestAsserts.assertTrue(helper, workbench.startBackup(), "Begin a backup of the linked Null");
            dock.createInventory().setStackInSlot(0, new ItemStack(Items.DIRT, 11));
            helper.runAfterDelay(6L, () -> {
                var preview = DeepNullInventory.peekSelectedForRender(workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT), false,
                        helper.getLevel().registryAccess());
                GameTestAsserts.assertValueEqual(helper, preview.itemStack().getCount(), 11, "Second dock edit must reach the workbench");
                GameTestAsserts.assertTrue(helper, workbench.isSyncing() && workbench.getSyncProgress() > 0, "Mirror refresh must not cancel backup");
                helper.succeed();
            });
        });
    }
}
