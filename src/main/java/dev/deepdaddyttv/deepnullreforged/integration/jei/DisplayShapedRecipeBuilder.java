package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Builds display-only shaped recipes for JEI; JEI 15 has no shaped recipe builder of its own. */
final class DisplayShapedRecipeBuilder {
    private final CraftingBookCategory category;
    private final ItemStack output;
    private final List<String> pattern = new ArrayList<>();
    private final Map<Character, Ingredient> keys = new HashMap<>();

    DisplayShapedRecipeBuilder(CraftingBookCategory category, List<ItemStack> outputs) {
        this.category = category;
        this.output = outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0);
    }

    DisplayShapedRecipeBuilder pattern(String row) {
        pattern.add(row);
        return this;
    }

    DisplayShapedRecipeBuilder define(char key, Ingredient ingredient) {
        keys.put(key, ingredient);
        return this;
    }

    CraftingRecipe build() {
        return build(DeepNullReforged.id("jei/display"));
    }

    CraftingRecipe build(ResourceLocation id) {
        int width = pattern.stream().mapToInt(String::length).max().orElse(0);
        int height = pattern.size();
        NonNullList<Ingredient> ingredients = NonNullList.withSize(width * height, Ingredient.EMPTY);
        for (int y = 0; y < height; y++) {
            String row = pattern.get(y);
            for (int x = 0; x < row.length(); x++) {
                Ingredient ingredient = keys.get(row.charAt(x));
                if (ingredient != null) {
                    ingredients.set(x + y * width, ingredient);
                }
            }
        }
        return new ShapedRecipe(id, "", category, width, height, ingredients, output.copy());
    }

    /** Copies a display recipe under its own id, standing in for the newer recipe holder. */
    static CraftingRecipe withId(ResourceLocation id, CraftingRecipe recipe) {
        if (recipe instanceof ShapedRecipe shaped) {
            return new ShapedRecipe(id, shaped.getGroup(), shaped.category(), shaped.getWidth(), shaped.getHeight(), shaped.getIngredients(), shaped.getResultItem(null).copy());
        }
        return recipe;
    }
}
