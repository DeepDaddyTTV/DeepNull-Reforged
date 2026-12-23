package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.network.NullWorkbenchPayloads;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipe;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.Optional;

public final class NullWorkbenchRecipeTransferHandler implements IRecipeTransferHandler<dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu, RecipeHolder<NullWorkbenchRecipe>> {
    private final IRecipeTransferHandlerHelper transferHelper;

    public NullWorkbenchRecipeTransferHandler(IRecipeTransferHandlerHelper transferHelper) {
        this.transferHelper = transferHelper;
    }

    @Override
    public Class<? extends dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu> getContainerClass() {
        return dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu.class;
    }

    @Override
    public Optional<MenuType<dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu>> getMenuType() {
        return Optional.of(dev.deepdaddyttv.deepnullreforged.registry.ModMenus.NULL_WORKBENCH_MENU.get());
    }

    @Override
    public IRecipeType<RecipeHolder<NullWorkbenchRecipe>> getRecipeType() {
        return NullWorkbenchRecipeCategory.RECIPE_TYPE;
    }

    @Override
    public IRecipeTransferError transferRecipe(
            dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu container,
            RecipeHolder<NullWorkbenchRecipe> recipe,
            IRecipeSlotsView recipeSlots,
            Player player,
            boolean maxTransfer,
            boolean doTransfer
    ) {
        if (!NullWorkbenchTransferSupport.canTransfer(container, player, recipe.value())) {
            return transferHelper.createUserErrorWithTooltip(Component.translatable("jei.deepnullreforged.transfer.missing"));
        }

        if (doTransfer) {
            ClientPacketDistributor.sendToServer(new NullWorkbenchPayloads.TransferRecipePayload(
                    container.getBlockPos(),
                    recipe.id().identifier(),
                    maxTransfer
            ));
        }
        return null;
    }
}
