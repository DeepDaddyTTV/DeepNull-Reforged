package dev.deepdaddyttv.deepnullreforged.integration;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import me.shedaniel.rei.api.BuiltinPlugin;
import me.shedaniel.rei.api.EntryStack;
import me.shedaniel.rei.api.RecipeHelper;
import me.shedaniel.rei.api.plugins.REIPluginV0;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import dev.deepdaddyttv.deepnullreforged.client.NullWorkbenchScreen;
import me.shedaniel.math.Rectangle;
import java.util.ArrayList;
import java.util.List;

/** REI information pages and the Null Workbench's Craft tab recipes. Loaded only when REI is installed. */
public final class DeepNullReiPlugin implements REIPluginV0 {
    @Override
    public ResourceLocation getPluginIdentifier() {
        return DeepNullReforged.id("rei");
    }

    @Override
    public void registerPluginCategories(RecipeHelper recipeHelper) {
        recipeHelper.registerCategory(new NullWorkbenchReiCategory());
    }

    @Override
    public void registerRecipeDisplays(RecipeHelper recipeHelper) {
        for (NullWorkbenchReiCategory.Display display : NullWorkbenchReiCategory.displays()) recipeHelper.registerDisplay(display);
        List<EntryStack> deepNulls = new ArrayList<EntryStack>();
        List<EntryStack> dampNulls = new ArrayList<EntryStack>();
        for (int i = 0; i < 7; i++) {
            deepNulls.add(EntryStack.create(new ItemStack(ModContent.DEEP_NULLS[i].get())));
            dampNulls.add(EntryStack.create(new ItemStack(ModContent.DAMP_NULLS[i].get())));
        }
        info(deepNulls, "jei.deepnullreforged.desc");
        // One page per tier with its slots and stack size (main line).
        for (int i = 0; i < 6; i++) {
            info(java.util.Collections.singletonList(EntryStack.create(new ItemStack(ModContent.DEEP_NULLS[i].get()))),
                    "jei.deepnullreforged.desc" + i);
        }
        for (net.minecraft.world.item.crafting.ShapedRecipe recipe : displayRecipes()) {
            recipeHelper.registerDisplay(new me.shedaniel.rei.plugin.crafting.DefaultShapedDisplay(recipe));
        }
        info(dampNulls, "dn.fluid_empty_hint.desc");
        List<EntryStack> dock = new ArrayList<EntryStack>();
        dock.add(EntryStack.create(new ItemStack(ModContent.DEEP_NULL_DOCK_ITEM.get())));
        info(dock, "jei.deepnull_dock.desc");
    }

    /**
     * Crafting pages for things REI can't read from the recipe files (main line): Null tier upgrades, which keep the
     * Null's contents, and what the generator and Stoneworks upgrades make.
     */
    private static List<net.minecraft.world.item.crafting.ShapedRecipe> displayRecipes() {
        List<net.minecraft.world.item.crafting.ShapedRecipe> recipes = new ArrayList<net.minecraft.world.item.crafting.ShapedRecipe>();
        for (dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier tier : dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.values()) {
            dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier next = tier.next();
            if (tier.creative() || next == tier || next.creative()) continue;
            Ingredient panel = Ingredient.of(ModContent.PANELS[next.id()].get());
            recipes.add(shaped("rei/deepnull_upgrade/" + tier.id(), new ItemStack(ModContent.DEEP_NULLS[next.id()].get()), 3, 3,
                    Ingredient.EMPTY, panel, Ingredient.EMPTY,
                    panel, Ingredient.of(ModContent.DEEP_NULLS[tier.id()].get()), panel,
                    Ingredient.EMPTY, panel, Ingredient.EMPTY));
            Ingredient bucket = Ingredient.of(Items.BUCKET);
            recipes.add(shaped("rei/dampnull_upgrade/" + tier.id(), new ItemStack(ModContent.DAMP_NULLS[next.id()].get()), 3, 3,
                    bucket, panel, bucket,
                    panel, Ingredient.of(ModContent.DAMP_NULLS[tier.id()].get()), panel,
                    bucket, panel, bucket));
        }
        Ingredient water = Ingredient.of(Items.WATER_BUCKET);
        Ingredient lava = Ingredient.of(Items.LAVA_BUCKET);
        Ingredient core = Ingredient.of(ModContent.UPGRADE_CORE.get());
        recipes.add(shaped("rei/stone_generator/cobblestone", new ItemStack(Items.COBBLESTONE), 2, 2,
                water, lava, Ingredient.of(upgrade("stone_generator_upgrade")), core));
        recipes.add(shaped("rei/obsidian_generator/obsidian", new ItemStack(Items.OBSIDIAN), 2, 2,
                water, lava, Ingredient.of(upgrade("obsidian_generator_upgrade")), core));
        Ingredient stoneworks = Ingredient.of(upgrade("stoneworks_upgrade"));
        recipes.add(shaped("rei/stoneworks/dirt", new ItemStack(Items.DIRT), 1, 2, stoneworks, Ingredient.of(Items.COBBLESTONE)));
        recipes.add(shaped("rei/stoneworks/gravel", new ItemStack(Items.GRAVEL), 1, 2, stoneworks, Ingredient.of(Items.DIRT)));
        recipes.add(shaped("rei/stoneworks/sand", new ItemStack(Items.SAND), 1, 2, stoneworks, Ingredient.of(Items.GRAVEL)));
        recipes.add(shaped("rei/stoneworks/clay", new ItemStack(Items.CLAY), 2, 2,
                stoneworks, water, Ingredient.of(Items.DIRT), Ingredient.EMPTY));
        recipes.add(shaped("rei/stoneworks/glass", new ItemStack(Items.GLASS), 2, 2,
                stoneworks, Ingredient.of(upgrade("auto_smelting_upgrade")), Ingredient.of(Items.SAND), Ingredient.EMPTY));
        for (Item item : Registry.ITEM) {
            ResourceLocation id = Registry.ITEM.getKey(item);
            if (item instanceof BlockItem && id.getPath().equalsIgnoreCase("dust")) {
                recipes.add(shaped("rei/stoneworks/dust_" + id.getNamespace(), new ItemStack(item), 1, 2, stoneworks, Ingredient.of(Items.SAND)));
            }
        }
        return recipes;
    }

    private static Item upgrade(String id) {
        return ModContent.UPGRADES.get(id).get();
    }

    private static net.minecraft.world.item.crafting.ShapedRecipe shaped(String path, ItemStack result, int width, int height, Ingredient... ingredients) {
        NonNullList<Ingredient> list = NonNullList.withSize(width * height, Ingredient.EMPTY);
        for (int i = 0; i < ingredients.length && i < list.size(); i++) list.set(i, ingredients[i]);
        return new net.minecraft.world.item.crafting.ShapedRecipe(DeepNullReforged.id(path), "", width, height, list, result);
    }

    private static void info(List<EntryStack> stacks, final String key) {
        BuiltinPlugin.getInstance().registerInformation(stacks, stacks.get(0).asFormattedText(), lines -> {
            lines.add(new TranslatableComponent(key));
            return lines;
        });
    }

    @Override
    public void registerOthers(RecipeHelper recipeHelper) {
        recipeHelper.registerWorkingStations(NullWorkbenchReiCategory.ID,
                EntryStack.create(new ItemStack(ModContent.NULL_WORKBENCH_ITEM.get())));
        // The Craft tab's progress bar opens the recipe list.
        recipeHelper.registerContainerClickArea(new Rectangle(61, 93, 133, 26), NullWorkbenchScreen.class, NullWorkbenchReiCategory.ID);
        recipeHelper.registerAutoCraftingHandler(new NullWorkbenchReiTransferHandler());
        // Keep REI's overlay off the storage screens' tabs, side panels and shortcut rail.
        me.shedaniel.rei.api.BaseBoundsHandler bounds = me.shedaniel.rei.api.BaseBoundsHandler.getInstance();
        bounds.registerExclusionZones(dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen.class, () -> zones(
                net.minecraft.client.Minecraft.getInstance().screen instanceof dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen
                        ? ((dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen) net.minecraft.client.Minecraft.getInstance().screen).getExclusionAreas()
                        : java.util.Collections.<net.minecraft.client.renderer.Rect2i>emptyList()));
        bounds.registerExclusionZones(dev.deepdaddyttv.deepnullreforged.client.DampNullScreen.class, () -> zones(
                net.minecraft.client.Minecraft.getInstance().screen instanceof dev.deepdaddyttv.deepnullreforged.client.DampNullScreen
                        ? ((dev.deepdaddyttv.deepnullreforged.client.DampNullScreen) net.minecraft.client.Minecraft.getInstance().screen).getExclusionAreas()
                        : java.util.Collections.<net.minecraft.client.renderer.Rect2i>emptyList()));
    }

    private static List<Rectangle> zones(List<net.minecraft.client.renderer.Rect2i> areas) {
        List<Rectangle> zones = new ArrayList<Rectangle>();
        for (net.minecraft.client.renderer.Rect2i area : areas) {
            zones.add(new Rectangle(area.getX(), area.getY(), area.getWidth(), area.getHeight()));
        }
        return zones;
    }
}
