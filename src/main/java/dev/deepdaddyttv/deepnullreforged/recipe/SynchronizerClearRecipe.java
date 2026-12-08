package dev.deepdaddyttv.deepnullreforged.recipe;

import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public class SynchronizerClearRecipe extends CustomRecipe {
    public SynchronizerClearRecipe(ResourceLocation id) { super(id); }

    @Override
    public boolean matches(CraftingContainer input, Level world) {
        ItemStack found = ItemStack.EMPTY;
        for (int i = 0; i < input.getContainerSize(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() != ModContent.SYNCHRONIZER.get() || !found.isEmpty()) return false;
            found = stack;
        }
        return !found.isEmpty() && found.hasTag();
    }

    @Override
    public ItemStack assemble(CraftingContainer input) {
        for (int i = 0; i < input.getContainerSize(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.getItem() == ModContent.SYNCHRONIZER.get()) return new ItemStack(ModContent.SYNCHRONIZER.get());
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) { return width * height >= 1; }

    @Override
    public RecipeSerializer<?> getSerializer() { return ModContent.SYNCHRONIZER_CLEAR_RECIPE.get(); }
}
