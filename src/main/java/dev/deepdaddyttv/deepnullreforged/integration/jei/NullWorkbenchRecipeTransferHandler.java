package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.compat.Components;

import net.minecraft.core.Registry;
import dev.deepdaddyttv.deepnullreforged.network.NullWorkbenchPayloads;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Optional;

public final class NullWorkbenchRecipeTransferHandler implements IRecipeTransferHandler<dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu, NullWorkbenchRecipes.CraftRecipe> {
    private final IRecipeTransferHandlerHelper transferHelper;

    public NullWorkbenchRecipeTransferHandler(IRecipeTransferHandlerHelper transferHelper) {
        this.transferHelper = transferHelper;
    }

    @Override
    public Class<dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu> getContainerClass() {
        return dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu.class;
    }

    public Optional<MenuType<dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu>> getMenuType() {
        return Optional.of(dev.deepdaddyttv.deepnullreforged.registry.ModMenus.NULL_WORKBENCH_MENU.get());
    }

    public RecipeType<NullWorkbenchRecipes.CraftRecipe> getRecipeType() {
        return NullWorkbenchRecipeCategory.RECIPE_TYPE;
    }

    @Override
    public Class<NullWorkbenchRecipes.CraftRecipe> getRecipeClass() {
        return NullWorkbenchRecipes.CraftRecipe.class;
    }

    @Override
    public IRecipeTransferError transferRecipe(
            dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu container,
            NullWorkbenchRecipes.CraftRecipe recipe,
            IRecipeSlotsView recipeSlots,
            Player player,
            boolean maxTransfer,
            boolean doTransfer
    ) {
        if (!NullWorkbenchTransferSupport.canTransfer(container, player, recipe)) {
            return transferHelper.createUserErrorWithTooltip(Components.translatable("jei.deepnullreforged.transfer.missing"));
        }

        if (doTransfer) {
            PacketDistributor.sendToServer(new NullWorkbenchPayloads.TransferRecipePayload(
                    container.getBlockPos(),
                    Registry.ITEM.getKey(recipe.result().getItem()),
                    maxTransfer
            ));
        }
        return null;
    }
}
