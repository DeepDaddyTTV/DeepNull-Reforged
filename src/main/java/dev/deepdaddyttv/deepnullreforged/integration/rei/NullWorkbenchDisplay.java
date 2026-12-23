package dev.deepdaddyttv.deepnullreforged.integration.rei;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipe;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** A Null Workbench recipe in REI. */
final class NullWorkbenchDisplay extends BasicDisplay {
    static final CategoryIdentifier<NullWorkbenchDisplay> CATEGORY = CategoryIdentifier.of(DeepNullReforged.id("null_workbench"));

    private final RecipeHolder<NullWorkbenchRecipe> holder;

    NullWorkbenchDisplay(RecipeHolder<NullWorkbenchRecipe> holder) {
        super(holder.value().ingredients().stream().map(NullWorkbenchDisplay::entries).toList(),
                List.of(EntryIngredients.of(holder.value().result())),
                Optional.of(holder.id()));
        this.holder = holder;
    }

    RecipeHolder<NullWorkbenchRecipe> holder() {
        return holder;
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
        return CATEGORY;
    }

    private static EntryIngredient entries(NullWorkbenchRecipe.CountedIngredient ingredient) {
        return EntryIngredients.ofItemStacks(Stream.of(ingredient.ingredient().getItems())
                .map(stack -> stack.copyWithCount(ingredient.count()))
                .toList());
    }
}
