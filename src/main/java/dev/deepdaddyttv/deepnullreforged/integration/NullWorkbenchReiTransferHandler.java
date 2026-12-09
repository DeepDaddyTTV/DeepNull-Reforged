package dev.deepdaddyttv.deepnullreforged.integration;

import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.network.NullWorkbenchTransferPacket;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchTransfer;
import me.shedaniel.rei.api.AutoTransferHandler;
import net.minecraft.core.Registry;

/** REI's + button on a Null Workbench page fills the open Workbench's Craft inputs from the inventory (main line). */
public final class NullWorkbenchReiTransferHandler implements AutoTransferHandler {
    @Override
    public Result handle(Context context) {
        if (!(context.getRecipe() instanceof NullWorkbenchReiCategory.Display)
                || !(context.getContainer() instanceof NullWorkbenchMenu)) return Result.createNotApplicable();
        NullWorkbenchMenu menu = (NullWorkbenchMenu) context.getContainer();
        NullWorkbenchRecipes.CraftRecipe craft = ((NullWorkbenchReiCategory.Display) context.getRecipe()).recipe();
        if (context.getMinecraft().player == null || !NullWorkbenchTransfer.canTransfer(menu, context.getMinecraft().player, craft)) {
            return Result.createFailed("jei.deepnullreforged.transfer.missing");
        }
        if (!context.isActuallyCrafting()) return Result.createSuccessful();
        context.getMinecraft().setScreen(context.getContainerScreen());
        DeepNullNetwork.CHANNEL.sendToServer(new NullWorkbenchTransferPacket(Registry.ITEM.getKey(craft.result().getItem())));
        return Result.createSuccessful();
    }
}
