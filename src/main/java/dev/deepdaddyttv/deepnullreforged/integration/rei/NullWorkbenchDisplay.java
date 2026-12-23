package dev.deepdaddyttv.deepnullreforged.integration.rei;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipe;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** A Null Workbench recipe in REI. */
final class NullWorkbenchDisplay extends BasicDisplay {
    static final CategoryIdentifier<NullWorkbenchDisplay> CATEGORY = CategoryIdentifier.of(DeepNullReforged.id("null_workbench"));

    private final RecipeHolder<NullWorkbenchRecipe> holder;

    NullWorkbenchDisplay(RecipeHolder<NullWorkbenchRecipe> holder) {
        super(holder.value().ingredients().stream().map(NullWorkbenchDisplay::entries).toList(),
                List.of(EntryIngredients.of(holder.value().result())),
                Optional.of(holder.id().identifier()));
        this.holder = holder;
    }

    RecipeHolder<NullWorkbenchRecipe> holder() {
        return holder;
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
        return CATEGORY;
    }

    /** Built from the recipes the server synced, so REI has nothing to send or save. */
    @Override
    public @Nullable DisplaySerializer<? extends Display> getSerializer() {
        return null;
    }

    private static EntryIngredient entries(NullWorkbenchRecipe.CountedIngredient ingredient) {
        return EntryIngredients.ofItemStacks(ingredient.ingredient().items()
                .map(item -> new ItemStack(item, ingredient.count()))
                .toList());
    }
}
