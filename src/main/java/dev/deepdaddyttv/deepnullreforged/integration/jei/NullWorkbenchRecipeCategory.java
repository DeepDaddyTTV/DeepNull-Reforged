package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipe;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.deepdaddyttv.deepnullreforged.registry.ModRecipeSerializers;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class NullWorkbenchRecipeCategory implements IRecipeCategory<RecipeHolder<NullWorkbenchRecipe>> {
    public static final IRecipeType<RecipeHolder<NullWorkbenchRecipe>> RECIPE_TYPE =
            IRecipeType.create(ModRecipeSerializers.NULL_WORKBENCH_TYPE.get());

    private static final Identifier BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui.png");
    private static final Identifier PROGRESS_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui_bar_progress.png");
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

    public NullWorkbenchRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(BACKGROUND_TEXTURE, BACKGROUND_U, BACKGROUND_V, BACKGROUND_WIDTH, BACKGROUND_HEIGHT);
        this.icon = guiHelper.createDrawableItemLike(ModBlocks.NULL_WORKBENCH.get());
        IDrawableStatic progressStatic = guiHelper.createDrawable(PROGRESS_TEXTURE, 61, 93, PROGRESS_WIDTH, PROGRESS_HEIGHT);
        this.progress = guiHelper.createAnimatedDrawable(progressStatic, 72, IDrawableAnimated.StartDirection.LEFT, false);
    }

    @Override
    public IRecipeType<RecipeHolder<NullWorkbenchRecipe>> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("container.deepnullreforged.null_workbench");
    }

    @Override
    public int getWidth() {
        return BACKGROUND_WIDTH;
    }

    @Override
    public int getHeight() {
        return BACKGROUND_HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<NullWorkbenchRecipe> holder, IFocusGroup focuses) {
        NullWorkbenchRecipe recipe = holder.value();
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            builder.addInputSlot(INPUT_X + (i * INPUT_SPACING), INPUT_Y)
                    .addItemStacks(stacks(recipe.ingredients().get(i)))
                    .setStandardSlotBackground();
        }
        builder.addOutputSlot(OUTPUT_X, OUTPUT_Y)
                .addItemStack(recipe.result())
                .setOutputSlotBackground();
    }

    private static List<ItemStack> stacks(NullWorkbenchRecipe.CountedIngredient ingredient) {
        return ingredient.ingredient().items().map(item -> new ItemStack(item, ingredient.count())).toList();
    }

    @Override
    public @Nullable Identifier getIdentifier(RecipeHolder<NullWorkbenchRecipe> holder) {
        return holder.id().identifier();
    }

    @Override
    public void draw(RecipeHolder<NullWorkbenchRecipe> holder, mezz.jei.api.gui.ingredient.IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        background.draw(guiGraphics);
        progress.draw(guiGraphics, PROGRESS_X, PROGRESS_Y);
    }
}
