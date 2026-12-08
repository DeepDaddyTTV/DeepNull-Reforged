package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;

/** Stand-in for the 1.20.2+ RecipeHolder: a recipe paired with its id. */
public record RecipeHolder<T extends Recipe<?>>(ResourceLocation id, T value) {
    public static <T extends Recipe<?>> RecipeHolder<T> of(T recipe) {
        return new RecipeHolder<>(recipe.getId(), recipe);
    }
}
