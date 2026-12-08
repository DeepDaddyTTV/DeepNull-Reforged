package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * Builds shaped crafting recipes shown only in recipe viewers. JEI 15 (Minecraft 1.20.1) has no
 * shaped recipe builder in its vanilla recipe factory, so the recipe is assembled here.
 */
public final class ShapedDisplayRecipes {
    private static final AtomicInteger NEXT_ID = new AtomicInteger();

    private ShapedDisplayRecipes() {
    }

    public static Builder builder(List<ItemStack> outputs) {
        return new Builder(outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0));
    }

    public static final class Builder {
        private final ItemStack output;
        private final List<String> rows = new ArrayList<>();
        private final Map<Character, Ingredient> keys = new LinkedHashMap<>();

        private Builder(ItemStack output) {
            this.output = output;
        }

        public Builder pattern(String row) {
            rows.add(row);
            return this;
        }

        public Builder define(char key, Ingredient ingredient) {
            keys.put(key, ingredient);
            return this;
        }

        public CraftingRecipe build() {
            int width = rows.stream().mapToInt(String::length).max().orElse(0);
            int height = rows.size();
            NonNullList<Ingredient> ingredients = NonNullList.withSize(width * height, Ingredient.EMPTY);
            for (int y = 0; y < height; y++) {
                String row = rows.get(y);
                for (int x = 0; x < row.length(); x++) {
                    ingredients.set(x + y * width, keys.getOrDefault(row.charAt(x), Ingredient.EMPTY));
                }
            }
            return new ShapedRecipe(DeepNullReforged.id("jei/display_" + NEXT_ID.getAndIncrement()), "", net.minecraft.world.item.crafting.CraftingBookCategory.MISC, width, height, ingredients, output.copy());
        }
    }
}
