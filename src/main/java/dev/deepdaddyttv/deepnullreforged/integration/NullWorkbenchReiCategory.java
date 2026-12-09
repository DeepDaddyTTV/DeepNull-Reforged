package dev.deepdaddyttv.deepnullreforged.integration;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.EntryStack;
import me.shedaniel.rei.api.RecipeCategory;
import me.shedaniel.rei.api.RecipeDisplay;
import me.shedaniel.rei.api.widgets.Widgets;
import me.shedaniel.rei.gui.widget.Widget;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** REI page for the Null Workbench's Craft tab: up to four counted inputs and one output. */
public final class NullWorkbenchReiCategory implements RecipeCategory<NullWorkbenchReiCategory.Display> {
    public static final ResourceLocation ID = DeepNullReforged.id("null_workbench");

    @Override
    public ResourceLocation getIdentifier() {
        return ID;
    }

    @Override
    public EntryStack getLogo() {
        return EntryStack.create(new ItemStack(ModContent.NULL_WORKBENCH_ITEM.get()));
    }

    @Override
    public String getCategoryName() {
        return I18n.get("container.deepnullreforged.null_workbench");
    }

    @Override
    public int getDisplayHeight() {
        return 36;
    }

    @Override
    public List<Widget> setupDisplay(Display display, Rectangle bounds) {
        List<Widget> widgets = new ArrayList<Widget>();
        widgets.add(Widgets.createRecipeBase(bounds));
        int x = bounds.getCenterX() - 64;
        int y = bounds.getCenterY() - 9;
        List<List<EntryStack>> inputs = display.getInputEntries();
        for (int i = 0; i < 4; i++) {
            widgets.add(Widgets.createSlot(new Point(x + i * 18, y)).entries(i < inputs.size() ? inputs.get(i) : Collections.<EntryStack>emptyList()).markInput());
        }
        widgets.add(Widgets.createArrow(new Point(x + 78, y)).animationDurationTicks(72));
        widgets.add(Widgets.createResultSlotBackground(new Point(x + 112, y)));
        widgets.add(Widgets.createSlot(new Point(x + 112, y)).entries(display.getResultingEntries().get(0)).disableBackground().markOutput());
        return widgets;
    }

    public static List<Display> displays() {
        List<Display> displays = new ArrayList<Display>();
        for (NullWorkbenchRecipes.CraftRecipe recipe : NullWorkbenchRecipes.all()) displays.add(new Display(recipe));
        return displays;
    }

    public static final class Display implements RecipeDisplay {
        private final List<List<EntryStack>> inputs = new ArrayList<List<EntryStack>>();
        private final List<List<EntryStack>> outputs;
        private final NullWorkbenchRecipes.CraftRecipe recipe;

        Display(NullWorkbenchRecipes.CraftRecipe recipe) {
            this.recipe = recipe;
            for (NullWorkbenchRecipes.IngredientCount ingredient : recipe.ingredients()) {
                inputs.add(Collections.singletonList(EntryStack.create(ingredient.stack().copy())));
            }
            outputs = Collections.singletonList(Collections.singletonList(EntryStack.create(recipe.result().copy())));
        }

        public NullWorkbenchRecipes.CraftRecipe recipe() {
            return recipe;
        }

        @Override
        public List<List<EntryStack>> getInputEntries() {
            return inputs;
        }

        @Override
        public List<List<EntryStack>> getResultingEntries() {
            return outputs;
        }

        @Override
        public ResourceLocation getRecipeCategory() {
            return ID;
        }
    }
}
