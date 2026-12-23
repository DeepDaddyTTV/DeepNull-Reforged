package dev.deepdaddyttv.deepnullreforged.integration.emi;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.registry.EmiRecipeFiller;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import java.util.ArrayList;
import java.util.List;

/**
 * EMI support: the crafting-grid recipe fill (the "+" button) can take ingredients from carried DeepNulls, like the
 * JEI transfer. Off when enableJeiCraftingTransfer is false. Items in the disabledItems option are hidden.
 */
public final class DeepNullEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        hideDisabledItems(registry);
        if (!DeepNullConfig.enableJeiCraftingTransfer()) {
            return;
        }
        // The player inventory screen is filed under no menu type.
        install(null);
        install(MenuType.CRAFTING);
    }

    /** Leaves out the items this server has turned off and the recipes that would make them. */
    private static void hideDisabledItems(EmiRegistry registry) {
        registry.removeEmiStacks(stack -> DisabledItems.isDisabled(stack.getItemStack()));
        registry.removeRecipes(recipe -> !recipe.getOutputs().isEmpty()
                && recipe.getOutputs().stream().allMatch(stack -> DisabledItems.isDisabled(stack.getItemStack())));
    }

    /**
     * EMI asks the handlers of a menu in order and uses the first that supports a recipe, and its own plugin always
     * registers first. Put the Null handler in front and hand it EMI's handlers, which it falls back to for every
     * fill it does not take over.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T extends AbstractContainerMenu> void install(MenuType<T> menuType) {
        List handlers = EmiRecipeFiller.handlers.computeIfAbsent(menuType, key -> new ArrayList<>());
        List<EmiRecipeHandler<T>> fallbacks = new ArrayList<>(handlers);
        handlers.add(0, new DeepNullEmiCraftingHandler<>(fallbacks));
    }
}
