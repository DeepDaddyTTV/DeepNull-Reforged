package dev.deepdaddyttv.deepnullreforged.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullPanelItem;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipe;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.deepdaddyttv.deepnullreforged.registry.ModCreativeTabs;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/** Recipes and items that a modpack can change: Null Workbench recipes, tier upgrades and the disabledItems option. */
public final class PackRecipeGameTests implements ChunkLoadedGameTests {
    private static final BlockPos WORKBENCH_POS = new BlockPos(1, 1, 1);

    private static Recipe<?> parse(GameTestHelper helper, String json) {
        return Recipe.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(json))
                .getOrThrow(AssertionError::new);
    }

    private static NullWorkbenchRecipe.Input grid(ItemStack... stacks) {
        List<ItemStack> grid = new ArrayList<>(List.of(stacks));
        while (grid.size() < NullWorkbenchBlockEntity.INPUT_SLOT_COUNT) {
            grid.add(ItemStack.EMPTY);
        }
        return new NullWorkbenchRecipe.Input(grid);
    }

    private static NullWorkbenchBlockEntity fill(GameTestHelper helper, ItemStack... stacks) {
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        for (int i = 0; i < stacks.length; i++) {
            workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START + i, stacks[i]);
        }
        return workbench;
    }

    /** Takes everything out of the output slot, leftovers included. */
    private static List<ItemStack> craft(GameTestHelper helper, NullWorkbenchBlockEntity workbench) {
        List<ItemStack> made = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            DeepNullGameTestSupport.tickWorkbench(helper, WORKBENCH_POS, i == 0 ? 80 : 2);
            ItemStack output = workbench.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT);
            if (output.isEmpty()) {
                break;
            }
            made.add(output.copy());
            workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
        }
        return made;
    }

    private static Optional<RecipeHolder<CraftingRecipe>> craftingRecipe(GameTestHelper helper, CraftingInput input) {
        return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
    }

    private static CraftingInput tierUpgrade(ItemStack source, ItemStack panel, ItemStack corner) {
        return CraftingInput.of(3, 3, List.of(
                corner.copy(), panel.copy(), corner.copy(),
                panel.copy(), source, panel.copy(),
                corner.copy(), panel.copy(), corner.copy()));
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void workbench_recipes_load_from_json_and_survive_the_network(GameTestHelper helper) {
        Recipe<?> parsed = parse(helper, """
                {"type": "deepnullreforged:null_workbench",
                 "ingredients": [{"ingredient": "#minecraft:planks", "count": 40}, {"ingredient": ["minecraft:dirt", "minecraft:sand"]}],
                 "result": {"id": "minecraft:diamond", "count": 3}}""");
        helper.assertTrue(parsed instanceof NullWorkbenchRecipe, "It is a Null Workbench recipe");
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        Recipe.STREAM_CODEC.encode(buffer, parsed);
        NullWorkbenchRecipe recipe = (NullWorkbenchRecipe) Recipe.STREAM_CODEC.decode(buffer);
        helper.assertValueEqual(recipe.result().getCount(), 3, "Result count");
        ItemStack planks = new ItemStack(Items.BIRCH_PLANKS, 40);
        helper.assertTrue(recipe.matches(grid(new ItemStack(Items.SAND), planks), helper.getLevel()), "Any order, any item of the tag or list");
        helper.assertTrue(recipe.matches(grid(ItemStack.EMPTY, planks, ItemStack.EMPTY, new ItemStack(Items.DIRT, 5)), helper.getLevel()), "Any slot, more than enough");
        helper.assertFalse(recipe.matches(grid(new ItemStack(Items.SAND), planks.copyWithCount(39)), helper.getLevel()), "One plank short");
        helper.assertFalse(recipe.matches(grid(new ItemStack(Items.SAND), planks, new ItemStack(Items.STICK)), helper.getLevel()), "Something extra in the grid");
        for (String broken : List.of(
                "{\"type\": \"deepnullreforged:null_workbench\", \"ingredients\": [], \"result\": \"minecraft:diamond\"}",
                "{\"type\": \"deepnullreforged:null_workbench\", \"ingredients\": [{\"ingredient\": \"minecraft:dirt\", \"count\": 0}], \"result\": \"minecraft:diamond\"}",
                "{\"type\": \"deepnullreforged:null_upgrade\", \"pattern\": [\"a\"], \"key\": {\"a\": \"deepnullreforged:deep_null_0\"}, \"result\": {\"id\": \"minecraft:diamond\"}}")) {
            helper.assertTrue(Recipe.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(broken)).isError(),
                    "A broken recipe is reported: " + broken);
        }

        // Two ingredients that share an item: the order they are tried in must not matter.
        NullWorkbenchRecipe shared = (NullWorkbenchRecipe) parse(helper, """
                {"type": "deepnullreforged:null_workbench",
                 "ingredients": [{"ingredient": "#minecraft:planks"}, {"ingredient": "minecraft:oak_planks"}],
                 "result": {"id": "minecraft:diamond"}}""");
        helper.assertTrue(shared.matches(grid(new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.BIRCH_PLANKS)), helper.getLevel()), "Oak first");
        helper.assertTrue(shared.matches(grid(new ItemStack(Items.BIRCH_PLANKS), new ItemStack(Items.OAK_PLANKS)), helper.getLevel()), "Birch first");

        NullWorkbenchRecipes.setClientRecipes(List.of(
                new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, DeepNullReforged.id("test")), shared)));
        helper.assertValueEqual(NullWorkbenchRecipes.clientRecipes().size(), 1, "Recipe viewers see what the server sent");
        NullWorkbenchRecipes.setClientRecipes(List.of());
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void every_workbench_recipe_makes_its_own_result(GameTestHelper helper) {
        List<RecipeHolder<NullWorkbenchRecipe>> recipes = NullWorkbenchRecipes.all(helper.getLevel());
        helper.assertFalse(recipes.isEmpty(), "The recipes loaded");
        helper.assertFalse(recipes.stream().anyMatch(holder -> holder.value().resultItem() == ModItems.UNLIMITED_WATER_UPGRADE.get()
                || holder.value().resultItem() == ModItems.UNLIMITED_LAVA_UPGRADE.get()), "The Unlimited upgrades are crafting table only");
        for (RecipeHolder<NullWorkbenchRecipe> holder : recipes) {
            List<ItemStack> stacks = new ArrayList<>();
            for (NullWorkbenchRecipe.CountedIngredient ingredient : holder.value().ingredients()) {
                ItemStack stack = new ItemStack(ingredient.ingredient().items().findFirst().orElseThrow(() -> new AssertionError("Empty ingredient in " + holder.id())));
                helper.assertTrue(stack.getMaxStackSize() >= ingredient.count(), holder.id() + " asks for more " + stack + " than fits in a slot");
                stacks.add(stack.copyWithCount(ingredient.count()));
            }
            for (boolean reversed : new boolean[]{false, true}) {
                if (reversed) {
                    Collections.reverse(stacks);
                }
                var matching = NullWorkbenchRecipes.matching(helper.getLevel(), grid(stacks.toArray(ItemStack[]::new)));
                helper.assertFalse(matching.isEmpty(), holder.id() + " matches its own ingredients");
                helper.assertValueEqual(matching.getFirst().id().toString(), holder.id().toString(), "The recipe the grid makes");
                helper.assertValueEqual(matching.size(), 1, holder.id() + " shares its ingredients with no other recipe");
            }
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void workbench_returns_buckets_and_refuses_filled_nulls(GameTestHelper helper) {
        var holder = NullWorkbenchRecipes.all(helper.getLevel()).stream()
                .filter(candidate -> candidate.value().ingredients().stream().anyMatch(ingredient -> ingredient.accepts(new ItemStack(Items.WATER_BUCKET))))
                .findFirst().orElseThrow(() -> new AssertionError("No recipe takes a water bucket"));
        ItemStack[] stacks = holder.value().ingredients().stream()
                .map(ingredient -> new ItemStack(ingredient.ingredient().items().findFirst().orElseThrow(), ingredient.count()))
                .toArray(ItemStack[]::new);
        NullWorkbenchBlockEntity workbench = fill(helper, stacks);
        List<ItemStack> made = craft(helper, workbench);
        helper.assertTrue(made.getFirst().is(holder.value().resultItem()), "The result comes out first: " + made);
        helper.assertTrue(made.stream().skip(1).anyMatch(stack -> stack.is(Items.BUCKET)), "The empty bucket comes back: " + made);
        for (int slot = 0; slot < NullWorkbenchBlockEntity.INPUT_SLOT_COUNT; slot++) {
            helper.assertTrue(workbench.getStackInSlot(slot).isEmpty(), "The ingredients are used up");
        }

        // A pack's recipe that uses up DampNulls must never eat a filled one.
        NullWorkbenchRecipe eater = (NullWorkbenchRecipe) parse(helper, """
                {"type": "deepnullreforged:null_workbench",
                 "ingredients": [{"ingredient": "deepnullreforged:damp_null_5"}, {"ingredient": "deepnullreforged:damp_null_5"}],
                 "result": {"id": "minecraft:diamond"}}""");
        ItemStack damp = DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD);
        var input = grid(damp, DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD));
        new DeepNullInventory(DeepNullTier.EMERALD, damp, helper.getLevel().registryAccess(), null)
                .fillFluid(0, new dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 1000), false);
        helper.assertTrue(workbench.previewCraft(eater, input).isEmpty(), "A DampNull that holds lava is not used up");
        new DeepNullInventory(DeepNullTier.EMERALD, damp, helper.getLevel().registryAccess(), null).drainFluid(0, 1000, false);
        helper.assertTrue(workbench.previewCraft(eater, input).is(Items.DIAMOND), "Empty ones are");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void tier_upgrades_keep_everything_and_can_be_disabled(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        ItemStack source = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        source.set(DataComponents.CUSTOM_NAME, Component.literal("Ores"));
        DeepNullInventory before = new DeepNullInventory(DeepNullTier.IRON, source, registries, null);
        before.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 500));
        before.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));

        CraftingInput input = tierUpgrade(source, DeepNullGameTestSupport.panelStack(DeepNullTier.GOLD, 1), ItemStack.EMPTY);
        ItemStack upgraded = craftingRecipe(helper, input).orElseThrow(() -> new AssertionError("No recipe for the gold tier")).value().assemble(input);
        helper.assertTrue(upgraded.is(ModItems.GOLD_DEEP_NULL.get()) && upgraded.getCount() == 1, "Iron becomes gold");
        helper.assertValueEqual(upgraded.getHoverName().getString(), "Ores", "Name");
        DeepNullInventory after = new DeepNullInventory(DeepNullTier.GOLD, upgraded, registries, null);
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(after, Items.COBBLESTONE), 500, "Contents");
        helper.assertTrue(after.hasUpgrade(DeepNullUpgradeType.FILTER), "Upgrades");

        ItemStack damp = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        CraftingInput dampInput = tierUpgrade(damp, DeepNullGameTestSupport.panelStack(DeepNullTier.LAPIS, 1), new ItemStack(Items.BUCKET));
        helper.assertTrue(craftingRecipe(helper, dampInput).orElseThrow().value().assemble(dampInput).is(ModItems.LAPIS_DAMP_NULL.get()), "DampNulls too");
        CraftingInput wrongPanel = tierUpgrade(source, DeepNullGameTestSupport.panelStack(DeepNullTier.DIAMOND, 1), ItemStack.EMPTY);
        helper.assertTrue(craftingRecipe(helper, wrongPanel).isEmpty(), "No skipping a tier");

        // A pack's recipe that goes down a tier, or to the other kind, must not cut the contents down.
        for (String result : List.of("deep_null_1", "damp_null_5")) {
            CraftingRecipe wrong = (CraftingRecipe) parse(helper, """
                    {"type": "deepnullreforged:null_upgrade", "pattern": ["ab"],
                     "key": {"a": "deepnullreforged:deep_null_2", "b": "minecraft:dirt"},
                     "result": {"id": "deepnullreforged:%s"}}""".formatted(result));
            helper.assertFalse(wrong.matches(CraftingInput.of(2, 1, List.of(source, new ItemStack(Items.DIRT))), helper.getLevel()), "Never matches: " + result);
        }

        try {
            DeepNullConfig.setDisabledItemsForTests("deep_null_3");
            helper.assertTrue(craftingRecipe(helper, input).isEmpty(), "A disabled tier can't be crafted");
        } finally {
            DeepNullConfig.setDisabledItemsForTests();
        }
        helper.assertTrue(craftingRecipe(helper, input).isPresent(), "Until it is allowed again");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void workbench_tier_recipe_keeps_contents(GameTestHelper helper) {
        // A pack may move the tier upgrades to the Workbench. The shared rules decide what is kept.
        ItemStack source = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        new DeepNullInventory(DeepNullTier.IRON, source, helper.getLevel().registryAccess(), null).setStackInSlot(0, new ItemStack(Items.DIRT, 70));
        NullWorkbenchRecipe upgrade = (NullWorkbenchRecipe) parse(helper, """
                {"type": "deepnullreforged:null_workbench",
                 "ingredients": [{"ingredient": "deepnullreforged:deep_null_2"}, {"ingredient": "minecraft:sponge", "count": 3}],
                 "result": {"id": "deepnullreforged:deep_null_5"}}""");
        NullWorkbenchRecipe twins = (NullWorkbenchRecipe) parse(helper, """
                {"type": "deepnullreforged:null_workbench",
                 "ingredients": [{"ingredient": "deepnullreforged:deep_null_2"}, {"ingredient": "minecraft:sponge", "count": 3}],
                 "result": {"id": "deepnullreforged:deep_null_5", "count": 2}}""");
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var input = grid(new ItemStack(Items.SPONGE, 3), source);
        ItemStack made = workbench.previewCraft(upgrade, input);
        helper.assertTrue(made.is(ModItems.EMERALD_DEEP_NULL.get()), "Made: " + made);
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(
                new DeepNullInventory(DeepNullTier.EMERALD, made, helper.getLevel().registryAccess(), null), Items.DIRT), 70, "Contents are kept");
        helper.assertTrue(workbench.previewCraft(twins, input).isEmpty(), "Two results would copy the contents, so a filled Null is refused");
        helper.succeed();
    }

    /** The name of a Null moves over to an add-on's Null made from it, and its upgrades come back. */
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void workbench_add_on_nulls_keep_the_name(GameTestHelper helper) {
        ItemStack source = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        source.set(DataComponents.CUSTOM_NAME, Component.literal("Ores"));
        new DeepNullInventory(DeepNullTier.IRON, source, helper.getLevel().registryAccess(), null).getUpgradeHandler()
                .setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
        String json = """
                {"type": "deepnullreforged:null_workbench",
                 "ingredients": [{"ingredient": "deepnullreforged:deep_null_2"}, {"ingredient": "minecraft:sponge"}],
                 "result": {"id": "%s", "count": %d}}""";
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, WORKBENCH_POS);
        var input = grid(source, new ItemStack(Items.SPONGE));
        ItemStack made = workbench.previewCraft((NullWorkbenchRecipe) parse(helper, json.formatted(DockableNullGameTests.ADD_ON, 1)), input);
        helper.assertValueEqual(made.getHoverName().getString(), "Ores", "Name");
        ItemStack unnamed = workbench.previewCraft((NullWorkbenchRecipe) parse(helper, json.formatted(DockableNullGameTests.ADD_ON, 1)),
                grid(DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON), new ItemStack(Items.SPONGE)));
        helper.assertFalse(unnamed.has(DataComponents.CUSTOM_NAME), "No name without one");
        ItemStack diamond = workbench.previewCraft((NullWorkbenchRecipe) parse(helper, json.formatted("minecraft:diamond", 1)), input);
        helper.assertTrue(diamond.is(Items.DIAMOND) && !diamond.has(DataComponents.CUSTOM_NAME), "Only a Null takes the name");
        helper.succeed();
    }

    /** A linked card can be the only way back to the items on its channel, so no recipe uses one up. */
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void linked_ender_cards_are_never_ingredients(GameTestHelper helper) {
        BlockPos dockPos = new BlockPos(3, 1, 1);
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        ItemStack blank = card.copy();
        helper.setBlock(dockPos, ModBlocks.DEEP_NULL_DOCK.get());
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(dockPos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        helper.assertTrue(DeepNullInventory.linkDockedNull(dock, card, null) != null, "The card is linked");

        NullWorkbenchRecipe recipe = NullWorkbenchRecipes.byId(helper.getLevel(), DeepNullReforged.id("null_workbench/controller_ender_upgrade"));
        for (ItemStack ender : List.of(blank, card)) {
            boolean allowed = ender == blank;
            ItemStack[] stacks = recipe.ingredients().stream()
                    .map(ingredient -> ingredient.accepts(blank) ? ender : new ItemStack(ingredient.ingredient().items().findFirst().orElseThrow(), ingredient.count()))
                    .toArray(ItemStack[]::new);
            helper.assertValueEqual(recipe.matches(grid(stacks), helper.getLevel()), allowed, "Workbench takes the card, linked = " + !allowed);

            ItemStack block = new ItemStack(Items.NETHERITE_BLOCK);
            ItemStack pearl = new ItemStack(Items.ENDER_PEARL);
            ItemStack star = new ItemStack(Items.NETHER_STAR);
            CraftingInput table = CraftingInput.of(3, 3, List.of(block, pearl, block, star, ender, star, block, pearl, block));
            helper.assertValueEqual(craftingRecipe(helper, table).isPresent(), allowed, "Crafting table takes the card, linked = " + !allowed);

            CraftingRecipe shapeless = (CraftingRecipe) parse(helper, """
                    {"type": "minecraft:crafting_shapeless", "ingredients": ["deepnullreforged:ender_upgrade", "minecraft:dirt"],
                     "result": {"id": "minecraft:diamond"}}""");
            helper.assertValueEqual(shapeless.matches(CraftingInput.of(2, 1, List.of(ender, new ItemStack(Items.DIRT))), helper.getLevel()), allowed,
                    "Shapeless recipe takes the card, linked = " + !allowed);
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void disabled_items_stay_out_of_chests_and_the_creative_tab(GameTestHelper helper) {
        var level = helper.getLevel();
        var dungeon = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.SIMPLE_DUNGEON);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
                .create(LootContextParamSets.CHEST);
        Predicate<ItemStack> isMk1 = stack -> stack.is(ModItems.REDSTONE_DEEP_NULL.get()) || stack.is(ModItems.REDSTONE_DAMP_NULL.get());
        Predicate<ItemStack> isPanel = stack -> stack.getItem() instanceof DeepNullPanelItem;
        CreativeModeTab tab = ModCreativeTabs.DEEP_NULL_TAB.get();
        var display = new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess());
        try {
            DeepNullConfig.setLootForTests(true, 100.0D);
            List<ItemStack> loot = dungeon.getRandomItems(params);
            helper.assertTrue(loot.stream().anyMatch(isMk1) && loot.stream().anyMatch(isPanel), "A dungeon chest has an MK I Null and a panel at full chance: " + loot);
            tab.buildContents(display);
            helper.assertTrue(tab.getDisplayItems().stream().anyMatch(isMk1) && tab.getDisplayItems().stream().anyMatch(isPanel), "The tab has both");

            DeepNullConfig.setDisabledItemsForTests("deep_null_0", "damp_null_0", "deep_null_panel_0", "deep_null_panel_1", "deep_null_panel_2");
            for (int i = 0; i < 20; i++) {
                loot = dungeon.getRandomItems(params);
                helper.assertFalse(loot.stream().anyMatch(isMk1) || loot.stream().anyMatch(isPanel), "Neither is found once disabled: " + loot);
            }
            tab.buildContents(display);
            helper.assertFalse(tab.getDisplayItems().stream().anyMatch(isMk1), "The tab leaves the disabled Nulls out");
            helper.assertTrue(tab.getDisplayItems().stream().anyMatch(stack -> stack.is(ModItems.LAPIS_DEEP_NULL.get())), "and keeps the next tier");
        } finally {
            DeepNullConfig.setDisabledItemsForTests();
            DeepNullConfig.setLootForTests(true, 1.0D);
            tab.buildContents(display);
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void disabled_items_cannot_be_made_or_used(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        ItemStack stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.EMERALD, stack, registries, null);
        DeepNullUpgradeType lava = DeepNullUpgradeType.UNLIMITED_LAVA;
        inventory.getUpgradeHandler().setStackInSlot(lava.slot(), DeepNullGameTestSupport.upgradeStack(lava));
        inventory.fillFluid(0, new dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 3000), false);
        helper.assertTrue(inventory.hasUpgrade(lava), "Unlimited Lava works by default");
        var recipe = NullWorkbenchRecipes.byId(helper.getLevel(), DeepNullReforged.id("null_workbench/stoneworks_upgrade"));
        ItemStack[] parts = recipe.ingredients().stream()
                .map(ingredient -> new ItemStack(ingredient.ingredient().items().findFirst().orElseThrow(), ingredient.count()))
                .toArray(ItemStack[]::new);
        try {
            DeepNullConfig.setDisabledItemsForTests("unlimited_lava_upgrade", "deepnullreforged:stoneworks_upgrade");
            DeepNullInventory reopened = new DeepNullInventory(DeepNullTier.EMERALD, stack, registries, null);
            helper.assertFalse(reopened.hasUpgrade(lava), "An installed one stops working");
            helper.assertFalse(reopened.tickUnlimitedFill(), "No lava is made");
            helper.assertFalse(reopened.getUpgradeHandler().getStackInSlot(lava.slot()).isEmpty(), "It stays in the DampNull");
            helper.assertValueEqual(reopened.getFluidInSlot(0).getAmount(), 3000, "The lava stays too");
            reopened.drainFluid(0, 500, false);
            DeepNullInventory empty = new DeepNullInventory(DeepNullTier.EMERALD, DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD), registries, null);
            helper.assertFalse(empty.getUpgradeHandler().insertItem(lava.slot(), DeepNullGameTestSupport.upgradeStack(lava), false).isEmpty(), "A new one can't be installed");
            helper.assertTrue(NullWorkbenchRecipes.matching(helper.getLevel(), grid(parts)).isEmpty(), "The Workbench doesn't make it");
            helper.assertTrue(NullWorkbenchRecipes.byId(helper.getLevel(), DeepNullReforged.id("null_workbench/stoneworks_upgrade")) == null, "Nor does JEI's transfer button");
        } finally {
            DeepNullConfig.setDisabledItemsForTests();
        }
        helper.assertTrue(new DeepNullInventory(DeepNullTier.EMERALD, stack, registries, null).hasUpgrade(lava), "Allowed again, it works again");
        helper.succeed();
    }

    /** The server's list replaces the client's own, and leaving the server brings the client's own back. */
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = DeepNullGameTestSupport.MAX_TICKS)
    public void clients_go_by_the_servers_disabled_items(GameTestHelper helper) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        var sent = new DeepNullPayloads.DisabledItemsPayload(Set.of(DeepNullReforged.id("balloon_upgrade"), DeepNullReforged.id("deep_null_5")));
        DeepNullPayloads.DisabledItemsPayload.STREAM_CODEC.encode(buffer, sent);
        var received = DeepNullPayloads.DisabledItemsPayload.STREAM_CODEC.decode(buffer);
        helper.assertValueEqual(received, sent, "What the client receives");
        try {
            DeepNullConfig.useServerDisabledItems(received.items());
            helper.assertTrue(DisabledItems.isDisabled(ModItems.BALLOON_UPGRADE.get()) && DisabledItems.isDisabled(ModItems.EMERALD_DEEP_NULL.get()), "The server's list is used");
            helper.assertFalse(DisabledItems.isDisabled(ModItems.FILTER_UPGRADE.get()), "Nothing else is turned off");
        } finally {
            DeepNullConfig.useOwnDisabledItems();
        }
        helper.assertFalse(DisabledItems.isDisabled(ModItems.BALLOON_UPGRADE.get()), "The own config turns nothing off");
        helper.succeed();
    }
}
