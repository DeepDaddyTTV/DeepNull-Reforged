package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Crafting Station (J/EMI Edition) has its own JEI + button, which only sees the player's inventory and the
 * station's side containers. This wraps it: when the station's own transfer can fill the grid it runs as before,
 * and when it can't, the DeepNull transfer fills the grid from carried Nulls instead. The mod's handler is built by
 * reflection, so nothing here loads its classes without it. Our mod sorts after it, so this handler is the one JEI
 * keeps for the station's menu.
 */
final class CraftingStationTransferCompat {
    static final String MOD_ID = "craftingstationjei";
    private static final String HANDLER_CLASS = "com.leclowndu93150.craftingstationjei.jei.CraftingStationTransferHandler";

    private CraftingStationTransferCompat() {
    }

    @SuppressWarnings("unchecked")
    static @Nullable IRecipeTransferHandler<AbstractContainerMenu, CraftingRecipe> create(IRecipeTransferHandlerHelper helper) {
        if (!ModList.get().isLoaded(MOD_ID)) {
            return null;
        }
        try {
            Object theirs = Class.forName(HANDLER_CLASS).getConstructor(IRecipeTransferHandlerHelper.class).newInstance(helper);
            return new Wrapper((IRecipeTransferHandler<AbstractContainerMenu, CraftingRecipe>) theirs, helper);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            DeepNullReforged.LOGGER.warn("Crafting Station JEI transfer from carried DeepNulls is unavailable: {}", e.toString());
            return null;
        }
    }

    private static final class Wrapper implements IRecipeTransferHandler<AbstractContainerMenu, CraftingRecipe> {
        private final IRecipeTransferHandler<AbstractContainerMenu, CraftingRecipe> theirs;
        private final DeepNullCraftingTransferHandler ours;

        private Wrapper(IRecipeTransferHandler<AbstractContainerMenu, CraftingRecipe> theirs, IRecipeTransferHandlerHelper helper) {
            this.theirs = theirs;
            this.ours = new DeepNullCraftingTransferHandler(helper, theirs.getContainerClass(), theirs.getMenuType());
        }

        @Override
        public Class<? extends AbstractContainerMenu> getContainerClass() {
            return theirs.getContainerClass();
        }

        @Override
        public Optional<MenuType<AbstractContainerMenu>> getMenuType() {
            return theirs.getMenuType();
        }

        @Override
        public RecipeType<CraftingRecipe> getRecipeType() {
            return RecipeTypes.CRAFTING;
        }

        @Override
        public @Nullable IRecipeTransferError transferRecipe(AbstractContainerMenu container, CraftingRecipe recipe,
                IRecipeSlotsView recipeSlots, Player player, boolean maxTransfer, boolean doTransfer) {
            IRecipeTransferError theirCheck = theirs.transferRecipe(container, recipe, recipeSlots, player, maxTransfer, false);
            if (allowsTransfer(theirCheck)) {
                // The station can do it from the inventory and its side containers: leave it to the station.
                return doTransfer ? theirs.transferRecipe(container, recipe, recipeSlots, player, maxTransfer, true) : theirCheck;
            }
            IRecipeTransferError ourCheck = ours.transferRecipe(container, recipe, recipeSlots, player, maxTransfer, false);
            if (ourCheck == null) {
                return doTransfer ? ours.transferRecipe(container, recipe, recipeSlots, player, maxTransfer, true) : null;
            }
            // Neither can: show the station's own message, which marks the missing ingredients.
            return theirCheck;
        }

        private static boolean allowsTransfer(@Nullable IRecipeTransferError error) {
            return error == null || error.getType() == IRecipeTransferError.Type.COSMETIC;
        }
    }
}
