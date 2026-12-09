package dev.deepdaddyttv.deepnullreforged.integration;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IGuiItemStackGroup;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The Null Workbench's Craft tab recipes as a JEI page (main line). */
public final class NullWorkbenchRecipeCategory implements IRecipeCategory<NullWorkbenchRecipes.CraftRecipe> {
    public static final ResourceLocation UID = DeepNullReforged.id("null_workbench");

    private static final ResourceLocation BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui.png");
    private static final ResourceLocation PROGRESS_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui_bar_progress.png");
    private static final int BACKGROUND_U = 40;
    private static final int BACKGROUND_V = 48;
    private static final int BACKGROUND_WIDTH = 160;
    private static final int BACKGROUND_HEIGHT = 80;
    private static final int INPUT_X = 14;
    private static final int INPUT_Y = 24;
    private static final int INPUT_SPACING = 21;
    private static final int OUTPUT_X = 140;
    private static final int OUTPUT_Y = 24;
    private static final int PROGRESS_X = 21;
    private static final int PROGRESS_Y = 45;
    private static final int PROGRESS_WIDTH = 133;
    private static final int PROGRESS_HEIGHT = 26;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawableAnimated progress;
    private final IDrawableStatic slot;

    public NullWorkbenchRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(BACKGROUND_TEXTURE, BACKGROUND_U, BACKGROUND_V, BACKGROUND_WIDTH, BACKGROUND_HEIGHT);
        this.icon = guiHelper.createDrawableIngredient(new ItemStack(ModContent.NULL_WORKBENCH_ITEM.get()));
        IDrawableStatic progressStatic = guiHelper.createDrawable(PROGRESS_TEXTURE, 61, 93, PROGRESS_WIDTH, PROGRESS_HEIGHT);
        this.progress = guiHelper.createAnimatedDrawable(progressStatic, 72, IDrawableAnimated.StartDirection.LEFT, false);
        this.slot = guiHelper.getSlotDrawable();
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public Class<? extends NullWorkbenchRecipes.CraftRecipe> getRecipeClass() {
        return NullWorkbenchRecipes.CraftRecipe.class;
    }

    // JEI before 7.7 only has getTitle(); later builds also call getTitleAsTextComponent().
    @Override
    @SuppressWarnings("deprecation")
    public String getTitle() {
        return getTitleAsTextComponent().getString();
    }

    public ITextComponent getTitleAsTextComponent() {
        return new TranslationTextComponent("container.deepnullreforged.null_workbench");
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setIngredients(NullWorkbenchRecipes.CraftRecipe recipe, IIngredients ingredients) {
        List<List<ItemStack>> inputs = new ArrayList<List<ItemStack>>();
        for (NullWorkbenchRecipes.IngredientCount ingredient : recipe.ingredients()) {
            inputs.add(Collections.singletonList(ingredient.stack()));
        }
        ingredients.setInputLists(VanillaTypes.ITEM, inputs);
        ingredients.setOutput(VanillaTypes.ITEM, recipe.result());
    }

    @Override
    public void setRecipe(IRecipeLayout recipeLayout, NullWorkbenchRecipes.CraftRecipe recipe, IIngredients ingredients) {
        IGuiItemStackGroup stacks = recipeLayout.getItemStacks();
        // JEI 7 draws a slot's item one pixel in from the given corner.
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            stacks.init(i, true, INPUT_X + i * INPUT_SPACING - 1, INPUT_Y - 1);
            stacks.set(i, recipe.ingredients().get(i).stack());
        }
        int output = recipe.ingredients().size();
        stacks.init(output, false, OUTPUT_X - 1, OUTPUT_Y - 1);
        stacks.set(output, recipe.result());
    }

    @Override
    public void draw(NullWorkbenchRecipes.CraftRecipe recipe, MatrixStack matrixStack, double mouseX, double mouseY) {
        for (int i = 0; i < recipe.ingredients().size(); i++) slot.draw(matrixStack, INPUT_X + i * INPUT_SPACING - 1, INPUT_Y - 1);
        slot.draw(matrixStack, OUTPUT_X - 1, OUTPUT_Y - 1);
        progress.draw(matrixStack, PROGRESS_X, PROGRESS_Y);
    }
}
