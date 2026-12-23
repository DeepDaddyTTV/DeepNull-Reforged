package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipe;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;
import java.util.stream.Stream;

public final class NullWorkbenchRecipeCategory implements IRecipeCategory<RecipeHolder<NullWorkbenchRecipe>> {
    public static final RecipeType<RecipeHolder<NullWorkbenchRecipe>> RECIPE_TYPE = recipeType();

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
    private final IDrawableAnimated progress;
    // Early JEI 19 builds have no addInputSlot or setStandardSlotBackground, so use the calls every 19.x has.
    private final IDrawable slot;

    public NullWorkbenchRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(BACKGROUND_TEXTURE, BACKGROUND_U, BACKGROUND_V, BACKGROUND_WIDTH, BACKGROUND_HEIGHT);
        this.icon = guiHelper.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK, new ItemStack(ModBlocks.NULL_WORKBENCH.get()));
        this.slot = guiHelper.getSlotDrawable();
        IDrawableStatic progressStatic = guiHelper.createDrawable(PROGRESS_TEXTURE, 61, 93, PROGRESS_WIDTH, PROGRESS_HEIGHT);
        this.progress = guiHelper.createAnimatedDrawable(progressStatic, 72, IDrawableAnimated.StartDirection.LEFT, false);
    }

    @Override
    public RecipeType<RecipeHolder<NullWorkbenchRecipe>> getRecipeType() {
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
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<NullWorkbenchRecipe> holder, IFocusGroup focuses) {
        NullWorkbenchRecipe recipe = holder.value();
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            builder.addSlot(mezz.jei.api.recipe.RecipeIngredientRole.INPUT, INPUT_X + (i * INPUT_SPACING), INPUT_Y)
                    .addItemStacks(stacks(recipe.ingredients().get(i)))
                    .setBackground(slot, -1, -1);
        }
        builder.addSlot(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT, OUTPUT_X, OUTPUT_Y)
                .addItemStack(recipe.result())
                .setBackground(slot, -1, -1);
    }

    /** The type JEI's createFromVanilla would make, without needing the recipe type to be registered first. */
    @SuppressWarnings("unchecked")
    private static RecipeType<RecipeHolder<NullWorkbenchRecipe>> recipeType() {
        return new RecipeType<>(DeepNullReforged.id("null_workbench"), (Class<RecipeHolder<NullWorkbenchRecipe>>) (Class<?>) RecipeHolder.class);
    }

    private static List<ItemStack> stacks(NullWorkbenchRecipe.CountedIngredient ingredient) {
        return Stream.of(ingredient.ingredient().getItems()).map(stack -> stack.copyWithCount(ingredient.count())).toList();
    }

    @Override
    public ResourceLocation getRegistryName(RecipeHolder<NullWorkbenchRecipe> holder) {
        return holder.id();
    }

    @Override
    public void draw(RecipeHolder<NullWorkbenchRecipe> holder, mezz.jei.api.gui.ingredient.IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        progress.draw(guiGraphics, PROGRESS_X, PROGRESS_Y);
    }
}
