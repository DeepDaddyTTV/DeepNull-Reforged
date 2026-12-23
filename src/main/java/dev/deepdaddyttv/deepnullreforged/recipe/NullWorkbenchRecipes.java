package dev.deepdaddyttv.deepnullreforged.recipe;

import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.registry.ModRecipeSerializers;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/** Looks up the Null Workbench recipes that data packs loaded. */
public final class NullWorkbenchRecipes {
    private static final Comparator<RecipeHolder<NullWorkbenchRecipe>> BIGGEST_FIRST = Comparator
            .<RecipeHolder<NullWorkbenchRecipe>>comparingInt(holder -> -holder.value().totalCount())
            .thenComparing(holder -> holder.id().identifier());

    /** The recipes the server sent, for recipe viewers. */
    private static volatile List<RecipeHolder<NullWorkbenchRecipe>> clientRecipes = List.of();

    private NullWorkbenchRecipes() {
    }

    public static List<RecipeHolder<NullWorkbenchRecipe>> all(ServerLevel level) {
        return level.recipeAccess().recipeMap().byType(ModRecipeSerializers.NULL_WORKBENCH_TYPE.get()).stream()
                .sorted(Comparator.comparing(holder -> holder.id().identifier()))
                .toList();
    }

    /** Every recipe the grid can make, the one that uses the most items first. */
    public static List<RecipeHolder<NullWorkbenchRecipe>> matching(ServerLevel level, NullWorkbenchRecipe.Input input) {
        if (input.isEmpty()) {
            return List.of();
        }
        return level.recipeAccess().recipeMap().getRecipesFor(ModRecipeSerializers.NULL_WORKBENCH_TYPE.get(), input, level)
                .sorted(BIGGEST_FIRST)
                .toList();
    }

    /** The recipe with this id, unless the server has turned its result off. */
    public static @Nullable NullWorkbenchRecipe byId(ServerLevel level, Identifier id) {
        RecipeHolder<?> holder = level.recipeAccess().recipeMap().byKey(ResourceKey.create(Registries.RECIPE, id));
        return holder != null && holder.value() instanceof NullWorkbenchRecipe recipe && !DisabledItems.isDisabled(recipe.resultItem())
                ? recipe
                : null;
    }

    public static List<RecipeHolder<NullWorkbenchRecipe>> clientRecipes() {
        return clientRecipes;
    }

    public static void setClientRecipes(RecipeMap recipes) {
        clientRecipes = recipes.byType(ModRecipeSerializers.NULL_WORKBENCH_TYPE.get()).stream()
                .sorted(Comparator.comparing(holder -> holder.id().identifier()))
                .toList();
    }
}
