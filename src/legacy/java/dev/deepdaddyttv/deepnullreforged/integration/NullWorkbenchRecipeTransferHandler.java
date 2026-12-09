package dev.deepdaddyttv.deepnullreforged.integration;

import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.network.NullWorkbenchTransferPacket;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchTransfer;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.text.TranslationTextComponent;

import javax.annotation.Nullable;

/** JEI's + button on a Null Workbench page fills the open Workbench's Craft inputs from the inventory (main line). */
public final class NullWorkbenchRecipeTransferHandler implements IRecipeTransferHandler<NullWorkbenchMenu> {
    private final IRecipeTransferHandlerHelper transferHelper;

    public NullWorkbenchRecipeTransferHandler(IRecipeTransferHandlerHelper transferHelper) {
        this.transferHelper = transferHelper;
    }

    @Override
    public Class<NullWorkbenchMenu> getContainerClass() {
        return NullWorkbenchMenu.class;
    }

    @Nullable
    @Override
    public IRecipeTransferError transferRecipe(NullWorkbenchMenu container, Object recipe, IRecipeLayout recipeLayout,
                                               PlayerEntity player, boolean maxTransfer, boolean doTransfer) {
        if (!(recipe instanceof NullWorkbenchRecipes.CraftRecipe)) return transferHelper.createInternalError();
        NullWorkbenchRecipes.CraftRecipe craft = (NullWorkbenchRecipes.CraftRecipe) recipe;
        if (!NullWorkbenchTransfer.canTransfer(container, player, craft)) {
            return transferHelper.createUserErrorWithTooltip(new TranslationTextComponent("jei.deepnullreforged.transfer.missing").getString());
        }
        if (doTransfer) DeepNullNetwork.CHANNEL.sendToServer(new NullWorkbenchTransferPacket(craft.result().getItem().getRegistryName()));
        return null;
    }
}
