package dev.deepdaddyttv.deepnullreforged.integration.emi;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipe;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

/** A Null Workbench recipe in EMI, laid out like the JEI page. */
final class NullWorkbenchEmiRecipe extends BasicEmiRecipe {
    static final EmiRecipeCategory CATEGORY = new Category();

    private static final ResourceLocation BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui.png");
    private static final ResourceLocation PROGRESS_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui_bar_progress.png");
    private static final int PROGRESS_MILLIS = 3600;

    private final NullWorkbenchRecipe recipe;

    NullWorkbenchEmiRecipe(RecipeHolder<NullWorkbenchRecipe> holder) {
        super(CATEGORY, holder.id(), 160, 80);
        this.recipe = holder.value();
        for (NullWorkbenchRecipe.CountedIngredient ingredient : recipe.ingredients()) {
            inputs.add(EmiIngredient.of(ingredient.ingredient(), ingredient.count()));
        }
        outputs.add(EmiStack.of(recipe.result()));
    }

    NullWorkbenchRecipe recipe() {
        return recipe;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addTexture(BACKGROUND_TEXTURE, 0, 0, width, height, 40, 48);
        widgets.addAnimatedTexture(PROGRESS_TEXTURE, 21, 45, 133, 26, 61, 93, PROGRESS_MILLIS, true, false, false);
        for (int i = 0; i < inputs.size(); i++) {
            widgets.addSlot(inputs.get(i), 14 + (i * 21), 24);
        }
        widgets.addSlot(outputs.getFirst(), 140, 24).recipeContext(this);
    }

    private static final class Category extends EmiRecipeCategory {
        private Category() {
            super(DeepNullReforged.id("null_workbench"), EmiStack.of(ModBlocks.NULL_WORKBENCH.get()));
        }

        @Override
        public Component getName() {
            return Component.translatable("container.deepnullreforged.null_workbench");
        }
    }
}
