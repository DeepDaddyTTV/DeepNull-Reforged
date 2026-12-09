package dev.deepdaddyttv.deepnullreforged.integration;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.NullCraftingTransfer;
import dev.deepdaddyttv.deepnullreforged.network.CraftingTransferPacket;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.item.crafting.ICraftingRecipe;
import net.minecraft.util.text.TranslationTextComponent;

import javax.annotation.Nullable;

/**
 * JEI's + button on crafting pages fills the inventory or Crafting Table grid from the inventory and carried
 * DeepNulls (main line). Turned off with the enableJeiCraftingTransfer option.
 */
public final class DeepNullCraftingTransferHandler<C extends Container> implements IRecipeTransferHandler<C> {
    private final IRecipeTransferHandlerHelper transferHelper;
    private final Class<C> containerClass;

    public DeepNullCraftingTransferHandler(IRecipeTransferHandlerHelper transferHelper, Class<C> containerClass) {
        this.transferHelper = transferHelper;
        this.containerClass = containerClass;
    }

    @Override
    public Class<C> getContainerClass() {
        return containerClass;
    }

    @Nullable
    @Override
    public IRecipeTransferError transferRecipe(C container, Object recipe, IRecipeLayout recipeLayout, PlayerEntity player,
                                               boolean maxTransfer, boolean doTransfer) {
        if (!(recipe instanceof ICraftingRecipe)) return transferHelper.createInternalError();
        ICraftingRecipe crafting = (ICraftingRecipe) recipe;
        // The pages this mod adds only show what an upgrade makes; there is nothing to craft.
        if (DeepNullReforged.MODID.equals(crafting.getId().getNamespace()) && crafting.getId().getPath().startsWith("jei/")) {
            return transferHelper.createInternalError();
        }
        if (NullCraftingTransfer.resolveContext(container) == null) return transferHelper.createInternalError();
        if (NullCraftingTransfer.planTransfer(container, player, crafting, maxTransfer) == null) {
            return transferHelper.createUserErrorWithTooltip(new TranslationTextComponent("jei.deepnullreforged.transfer.missing").getString());
        }
        if (doTransfer) DeepNullNetwork.CHANNEL.sendToServer(new CraftingTransferPacket(crafting.getId(), maxTransfer));
        return null;
    }
}
