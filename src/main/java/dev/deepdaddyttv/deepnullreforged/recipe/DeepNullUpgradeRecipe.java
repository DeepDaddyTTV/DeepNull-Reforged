package dev.deepdaddyttv.deepnullreforged.recipe;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullPanelItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModRecipeSerializers;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class DeepNullUpgradeRecipe extends CustomRecipe {
    public DeepNullUpgradeRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        if (input.getWidth() < 3 || input.getHeight() < 3) {
            return false;
        }

        ItemStack center = input.getItem((1) + (1) * input.getWidth());
        if (!(center.getItem() instanceof DeepNullItem deepNullItem) || deepNullItem.tier().creative()) {
            return false;
        }

        DeepNullTier currentTier = deepNullItem.tier();
        DeepNullTier nextTier = currentTier.next();
        if (nextTier == currentTier) {
            return false;
        }

        return matchesPanel(input.getItem((1) + (0) * input.getWidth()), nextTier)
                && matchesPanel(input.getItem((0) + (1) * input.getWidth()), nextTier)
                && matchesPanel(input.getItem((2) + (1) * input.getWidth()), nextTier)
                && matchesPanel(input.getItem((1) + (2) * input.getWidth()), nextTier)
                && input.getItem((0) + (0) * input.getWidth()).isEmpty()
                && input.getItem((2) + (0) * input.getWidth()).isEmpty()
                && input.getItem((0) + (2) * input.getWidth()).isEmpty()
                && input.getItem((2) + (2) * input.getWidth()).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registryAccess) {
        ItemStack center = input.getItem((1) + (1) * input.getWidth());
        if (!(center.getItem() instanceof DeepNullItem deepNullItem)) {
            return ItemStack.EMPTY;
        }

        DeepNullTier nextTier = deepNullItem.tier().next();
        if (nextTier == deepNullItem.tier()) {
            return ItemStack.EMPTY;
        }
        ItemStack upgraded = center.transmuteCopy(switch (nextTier) {
            case LAPIS -> dev.deepdaddyttv.deepnullreforged.registry.ModItems.LAPIS_DEEP_NULL.get();
            case IRON -> dev.deepdaddyttv.deepnullreforged.registry.ModItems.IRON_DEEP_NULL.get();
            case GOLD -> dev.deepdaddyttv.deepnullreforged.registry.ModItems.GOLD_DEEP_NULL.get();
            case DIAMOND -> dev.deepdaddyttv.deepnullreforged.registry.ModItems.DIAMOND_DEEP_NULL.get();
            case EMERALD -> dev.deepdaddyttv.deepnullreforged.registry.ModItems.EMERALD_DEEP_NULL.get();
            default -> dev.deepdaddyttv.deepnullreforged.registry.ModItems.REDSTONE_DEEP_NULL.get();
        });
        upgraded.setCount(1);
        return upgraded;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.DEEP_NULL_UPGRADE.get();
    }

    private static boolean matchesPanel(ItemStack stack, DeepNullTier expectedTier) {
        return stack.getItem() instanceof DeepNullPanelItem panelItem && panelItem.tier() == expectedTier;
    }
}
