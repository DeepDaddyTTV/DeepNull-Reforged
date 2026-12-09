package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import dev.deepdaddyttv.deepnullreforged.compat.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class NullWorkbenchRecipeCategory implements IRecipeCategory<NullWorkbenchRecipes.CraftRecipe> {
    public static final RecipeType<NullWorkbenchRecipes.CraftRecipe> RECIPE_TYPE =
            RecipeType.create(DeepNullReforged.MODID, "null_workbench", NullWorkbenchRecipes.CraftRecipe.class);

    private static final ResourceLocation BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui.png");
    private static final ResourceLocation PROGRESS_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui_bar_progress.png");
    private static final int TEXTURE_SIZE = 256;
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
    private final IDrawable slot;
    private final IDrawableAnimated progress;

    public NullWorkbenchRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(BACKGROUND_TEXTURE, BACKGROUND_U, BACKGROUND_V, BACKGROUND_WIDTH, BACKGROUND_HEIGHT);
        // createDrawableItemLike and the addInputSlot/addOutputSlot helpers are missing from the JEI 11.x builds
        // that 1.19.2 packs ship; these calls work on every JEI 11.
        this.icon = guiHelper.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK, new net.minecraft.world.item.ItemStack(ModBlocks.NULL_WORKBENCH.get()));
        this.slot = guiHelper.getSlotDrawable();
        IDrawableStatic progressStatic = guiHelper.createDrawable(PROGRESS_TEXTURE, 61, 93, PROGRESS_WIDTH, PROGRESS_HEIGHT);
        this.progress = guiHelper.createAnimatedDrawable(progressStatic, 72, IDrawableAnimated.StartDirection.LEFT, false);
    }

    @Override
    public RecipeType<NullWorkbenchRecipes.CraftRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("container.deepnullreforged.null_workbench");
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
    public void setRecipe(IRecipeLayoutBuilder builder, NullWorkbenchRecipes.CraftRecipe recipe, IFocusGroup focuses) {
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            builder.addSlot(mezz.jei.api.recipe.RecipeIngredientRole.INPUT, INPUT_X + (i * INPUT_SPACING), INPUT_Y)
                    .addItemStack(recipe.ingredients().get(i).stack())
                    .setBackground(slot, -1, -1);
        }
        builder.addSlot(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT, OUTPUT_X, OUTPUT_Y)
                .addItemStack(recipe.result())
                .setBackground(slot, -1, -1);
    }

    @Override
    public void draw(NullWorkbenchRecipes.CraftRecipe recipe, mezz.jei.api.gui.ingredient.IRecipeSlotsView recipeSlotsView, com.mojang.blaze3d.vertex.PoseStack poseStack, double mouseX, double mouseY) {
        progress.draw(poseStack, PROGRESS_X, PROGRESS_Y);
    }
}
