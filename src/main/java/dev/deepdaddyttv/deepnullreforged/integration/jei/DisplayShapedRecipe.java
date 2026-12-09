package dev.deepdaddyttv.deepnullreforged.integration.jei;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the shaped recipes JEI shows for our crafts. Early JEI 19 builds that modpacks still ship have no
 * IVanillaRecipeFactory.createShapedRecipeBuilder, so the vanilla recipe is built here instead.
 */
final class DisplayShapedRecipe {
    private final CraftingBookCategory category;
    private final ItemStack result;
    private final List<String> pattern = new ArrayList<>();
    private final Map<Character, Ingredient> key = new LinkedHashMap<>();

    private DisplayShapedRecipe(CraftingBookCategory category, List<ItemStack> results) {
        this.category = category;
        this.result = results.isEmpty() ? ItemStack.EMPTY : results.getFirst().copy();
    }

    static DisplayShapedRecipe builder(CraftingBookCategory category, List<ItemStack> results) {
        return new DisplayShapedRecipe(category, results);
    }

    DisplayShapedRecipe pattern(String row) {
        pattern.add(row);
        return this;
    }

    DisplayShapedRecipe define(char symbol, Ingredient ingredient) {
        key.put(symbol, ingredient);
        return this;
    }

    ShapedRecipe build() {
        return new ShapedRecipe("", category, ShapedRecipePattern.of(key, pattern), result);
    }
}
