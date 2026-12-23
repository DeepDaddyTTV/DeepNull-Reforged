package dev.deepdaddyttv.deepnullreforged.integration.emi;

import dev.deepdaddyttv.deepnullreforged.integration.jei.NullWorkbenchTransferSupport;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.network.NullWorkbenchPayloads;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Fills the Null Workbench's Craft tab from the player's inventory, like the JEI transfer. */
final class NullWorkbenchEmiHandler implements EmiRecipeHandler<NullWorkbenchMenu> {
    @Override
    public EmiPlayerInventory getInventory(AbstractContainerScreen<NullWorkbenchMenu> screen) {
        Player player = Minecraft.getInstance().player;
        return player == null ? new EmiPlayerInventory(List.of()) : new EmiPlayerInventory(player);
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        return recipe instanceof NullWorkbenchEmiRecipe;
    }

    @Override
    public boolean canCraft(EmiRecipe recipe, EmiCraftContext<NullWorkbenchMenu> context) {
        Player player = Minecraft.getInstance().player;
        return player != null && recipe instanceof NullWorkbenchEmiRecipe workbenchRecipe
                && NullWorkbenchTransferSupport.canTransfer(context.getScreenHandler(), player, workbenchRecipe.recipe());
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<NullWorkbenchMenu> context) {
        if (!canCraft(recipe, context)) {
            return false;
        }
        PacketDistributor.sendToServer(new NullWorkbenchPayloads.TransferRecipePayload(
                context.getScreenHandler().getBlockPos(), recipe.getId(), context.getAmount() > 1));
        return true;
    }
}
