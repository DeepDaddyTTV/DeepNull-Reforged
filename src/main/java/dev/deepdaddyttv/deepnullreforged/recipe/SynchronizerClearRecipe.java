package dev.deepdaddyttv.deepnullreforged.recipe;

import dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import dev.deepdaddyttv.deepnullreforged.registry.ModRecipeSerializers;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class SynchronizerClearRecipe extends CustomRecipe {
    public SynchronizerClearRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        CraftingInput input = new CraftingInput(container);
        ItemStack synchronizer = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (!stack.is(ModItems.SYNCHRONIZER.get()) || !synchronizer.isEmpty()) {
                return false;
            }
            synchronizer = stack;
        }
        return !synchronizer.isEmpty() && SynchronizerItem.hasConfiguration(synchronizer);
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registries) {
        CraftingInput input = new CraftingInput(container);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (!stack.is(ModItems.SYNCHRONIZER.get())) {
                continue;
            }
            ItemStack cleared = stack.copyWithCount(1);
            SynchronizerItem.clearConfiguration(cleared);
            return cleared;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.SYNCHRONIZER_CLEAR.get();
    }
}
