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

    static final String TFAR_MOD_ID = "craftingstation";
    private static final String[] TFAR_MENU_CLASSES = {
            "tfar.craftingstation.menu.CraftingStationMenu",
            "tfar.craftingstation.CraftingStationMenu",
            "tfar.craftingstation.CraftingStationContainer"
    };

    /**
     * Tfar's Crafting Station registers JEI's basic + handler for its menu. This builds the same basic handler
     * (grid from the station's own slots, ingredients from every other slot: side containers and the player's
     * inventory) and wraps it the same way, so carried Nulls fill in what the station can't.
     */
    @SuppressWarnings("unchecked")
    static @Nullable IRecipeTransferHandler<AbstractContainerMenu, CraftingRecipe> createTfar(IRecipeTransferHandlerHelper helper) {
        if (!ModList.get().isLoaded(TFAR_MOD_ID)) {
            return null;
        }
        Class<? extends AbstractContainerMenu> menuClass = null;
        for (String name : TFAR_MENU_CLASSES) {
            try {
                Class<?> found = Class.forName(name);
                if (AbstractContainerMenu.class.isAssignableFrom(found)) {
                    menuClass = (Class<? extends AbstractContainerMenu>) found;
                    break;
                }
            } catch (ClassNotFoundException | LinkageError ignored) {
                // Try the next known name.
            }
        }
        if (menuClass == null) {
            DeepNullReforged.LOGGER.warn("Crafting Station is loaded but its menu class wasn't found; JEI + from carried DeepNulls is off there");
            return null;
        }
        MenuType<?> menuType = null;
        for (MenuType<?> type : net.minecraftforge.registries.ForgeRegistries.MENU_TYPES.getValues()) {
            var key = net.minecraftforge.registries.ForgeRegistries.MENU_TYPES.getKey(type);
            if (key != null && key.getNamespace().equals(TFAR_MOD_ID)) {
                menuType = type;
                break;
            }
        }
        Optional<MenuType<AbstractContainerMenu>> optionalType = Optional.ofNullable((MenuType<AbstractContainerMenu>) menuType);
        Class<? extends AbstractContainerMenu> containerClass = menuClass;
        IRecipeTransferHandler<AbstractContainerMenu, CraftingRecipe> basic = helper.createUnregisteredRecipeTransferHandler(
                new mezz.jei.api.recipe.transfer.IRecipeTransferInfo<AbstractContainerMenu, CraftingRecipe>() {
                    @Override
                    public Class<? extends AbstractContainerMenu> getContainerClass() {
                        return containerClass;
                    }

                    @Override
                    public Optional<MenuType<AbstractContainerMenu>> getMenuType() {
                        return optionalType;
                    }

                    @Override
                    public RecipeType<CraftingRecipe> getRecipeType() {
                        return RecipeTypes.CRAFTING;
                    }

                    @Override
                    public boolean canHandle(AbstractContainerMenu container, CraftingRecipe recipe) {
                        return DeepNullCraftingTransferSupport.resolveContext(container) != null;
                    }

                    @Override
                    public java.util.List<net.minecraft.world.inventory.Slot> getRecipeSlots(AbstractContainerMenu container, CraftingRecipe recipe) {
                        var context = DeepNullCraftingTransferSupport.resolveContext(container);
                        java.util.List<net.minecraft.world.inventory.Slot> slots = new java.util.ArrayList<>();
                        if (context != null) {
                            for (int index : context.craftSlotIndices()) {
                                slots.add(container.getSlot(index));
                            }
                        }
                        return slots;
                    }

                    @Override
                    public java.util.List<net.minecraft.world.inventory.Slot> getInventorySlots(AbstractContainerMenu container, CraftingRecipe recipe) {
                        var context = DeepNullCraftingTransferSupport.resolveContext(container);
                        java.util.List<net.minecraft.world.inventory.Slot> slots = new java.util.ArrayList<>();
                        for (int index = 0; index < container.slots.size(); index++) {
                            if (context != null && (index == context.resultSlotIndex() || context.craftSlotIndices().contains(index))) {
                                continue;
                            }
                            slots.add(container.getSlot(index));
                        }
                        return slots;
                    }
                });
        return new Wrapper(basic, helper);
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
