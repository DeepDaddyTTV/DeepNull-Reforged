package dev.deepdaddyttv.deepnullreforged.recipe;

import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.registry.ModRecipeSerializers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/** Looks up the Null Workbench recipes that data packs loaded. Works on both sides, as clients are sent every recipe. */
public final class NullWorkbenchRecipes {
    private static final Comparator<RecipeHolder<NullWorkbenchRecipe>> BIGGEST_FIRST = Comparator
            .<RecipeHolder<NullWorkbenchRecipe>>comparingInt(holder -> -holder.value().totalCount())
            .thenComparing(RecipeHolder::id);

    private NullWorkbenchRecipes() {
    }

    public static List<RecipeHolder<NullWorkbenchRecipe>> all(Level level) {
        return all(level.getRecipeManager());
    }

    public static List<RecipeHolder<NullWorkbenchRecipe>> all(RecipeManager recipes) {
        return recipes.getAllRecipesFor(ModRecipeSerializers.NULL_WORKBENCH_TYPE.get()).stream()
                .sorted(Comparator.comparing(RecipeHolder::id))
                .toList();
    }

    /** Every recipe the grid can make, the one that uses the most items first. */
    public static List<RecipeHolder<NullWorkbenchRecipe>> matching(Level level, NullWorkbenchRecipe.Input input) {
        if (input.isEmpty()) {
            return List.of();
        }
        return level.getRecipeManager().getRecipesFor(ModRecipeSerializers.NULL_WORKBENCH_TYPE.get(), input, level).stream()
                .sorted(BIGGEST_FIRST)
                .toList();
    }

    /** The recipe with this id, unless the server has turned its result off. */
    public static @Nullable NullWorkbenchRecipe byId(Level level, ResourceLocation id) {
        return level.getRecipeManager().byKey(id).orElse(null) instanceof RecipeHolder<?> holder
                && holder.value() instanceof NullWorkbenchRecipe recipe && !DisabledItems.isDisabled(recipe.resultItem())
                ? recipe
                : null;
    }
}
