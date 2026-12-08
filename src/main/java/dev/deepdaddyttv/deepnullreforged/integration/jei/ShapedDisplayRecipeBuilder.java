package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** JEI 9 has no vanilla shaped-recipe builder, so display-only shaped recipes are built here. */
final class ShapedDisplayRecipeBuilder {
    private static int nextId;

    private final ItemStack output;
    private final List<String> rows = new ArrayList<>();
    private final Map<Character, Ingredient> keys = new HashMap<>();

    ShapedDisplayRecipeBuilder(List<ItemStack> outputs) {
        this.output = outputs.get(0);
    }

    ShapedDisplayRecipeBuilder pattern(String row) {
        rows.add(row);
        return this;
    }

    ShapedDisplayRecipeBuilder define(char key, Ingredient ingredient) {
        keys.put(key, ingredient);
        return this;
    }

    CraftingRecipe build() {
        int height = rows.size();
        int width = rows.isEmpty() ? 0 : rows.get(0).length();
        NonNullList<Ingredient> ingredients = NonNullList.withSize(width * height, Ingredient.EMPTY);
        for (int y = 0; y < height; y++) {
            String row = rows.get(y);
            for (int x = 0; x < width; x++) {
                char key = x < row.length() ? row.charAt(x) : ' ';
                ingredients.set(y * width + x, keys.getOrDefault(key, Ingredient.EMPTY));
            }
        }
        return new ShapedRecipe(DeepNullReforged.id("jei_display/" + nextId++), "", width, height, ingredients, output.copy());
    }
}
