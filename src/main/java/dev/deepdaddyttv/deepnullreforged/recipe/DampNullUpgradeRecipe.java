package dev.deepdaddyttv.deepnullreforged.recipe;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullPanelItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import dev.deepdaddyttv.deepnullreforged.registry.ModRecipeSerializers;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class DampNullUpgradeRecipe extends CustomRecipe {
    public DampNullUpgradeRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        if (input.getWidth() < 3 || input.getHeight() < 3) {
            return false;
        }

        ItemStack center = input.getItem((1) + (1) * input.getWidth());
        if (!(center.getItem() instanceof DampNullItem dampNullItem) || dampNullItem.tier().creative()) {
            return false;
        }

        DeepNullTier currentTier = dampNullItem.tier();
        DeepNullTier nextTier = currentTier.next();
        if (nextTier == currentTier) {
            return false;
        }

        return matchesBucket(input.getItem((0) + (0) * input.getWidth()))
                && matchesBucket(input.getItem((2) + (0) * input.getWidth()))
                && matchesBucket(input.getItem((0) + (2) * input.getWidth()))
                && matchesBucket(input.getItem((2) + (2) * input.getWidth()))
                && matchesPanel(input.getItem((1) + (0) * input.getWidth()), nextTier)
                && matchesPanel(input.getItem((0) + (1) * input.getWidth()), nextTier)
                && matchesPanel(input.getItem((2) + (1) * input.getWidth()), nextTier)
                && matchesPanel(input.getItem((1) + (2) * input.getWidth()), nextTier);
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registryAccess) {
        ItemStack center = input.getItem((1) + (1) * input.getWidth());
        if (!(center.getItem() instanceof DampNullItem dampNullItem)) {
            return ItemStack.EMPTY;
        }

        DeepNullTier nextTier = dampNullItem.tier().next();
        if (nextTier == dampNullItem.tier()) {
            return ItemStack.EMPTY;
        }

        ItemStack upgraded = center.transmuteCopy(switch (nextTier) {
            case LAPIS -> ModItems.LAPIS_DAMP_NULL.get();
            case IRON -> ModItems.IRON_DAMP_NULL.get();
            case GOLD -> ModItems.GOLD_DAMP_NULL.get();
            case DIAMOND -> ModItems.DIAMOND_DAMP_NULL.get();
            case EMERALD -> ModItems.EMERALD_DAMP_NULL.get();
            default -> ModItems.REDSTONE_DAMP_NULL.get();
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
        return ModRecipeSerializers.DAMP_NULL_UPGRADE.get();
    }

    private static boolean matchesPanel(ItemStack stack, DeepNullTier expectedTier) {
        return stack.getItem() instanceof DeepNullPanelItem panelItem && panelItem.tier() == expectedTier;
    }

    private static boolean matchesBucket(ItemStack stack) {
        return stack.is(Items.BUCKET);
    }
}
