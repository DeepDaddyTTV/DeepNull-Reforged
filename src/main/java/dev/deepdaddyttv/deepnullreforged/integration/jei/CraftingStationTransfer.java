package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.client.ClientDeepNullJeiSession;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Client side of the Crafting Station fallback; see CraftingStationTransferHandlerMixin. */
public final class CraftingStationTransfer {
    private CraftingStationTransfer() {
    }

    @SuppressWarnings("unchecked")
    public static @Nullable IRecipeTransferError fallBack(
            @Nullable IRecipeTransferError original,
            AbstractContainerMenu menu,
            RecipeHolder<?> recipe,
            Player player,
            boolean maxTransfer,
            boolean doTransfer
    ) {
        // Their own transfer worked, or only warned: keep it.
        if (original == null || original.getType() == IRecipeTransferError.Type.COSMETIC) {
            return original;
        }
        if (!DeepNullConfig.enableJeiCraftingTransfer() || !(recipe.value() instanceof CraftingRecipe)
                || CraftingStationCompat.resolveContext(menu) == null) {
            return original;
        }
        RecipeHolder<CraftingRecipe> craftingRecipe = (RecipeHolder<CraftingRecipe>) recipe;
        if (DeepNullCraftingTransferSupport.planTransfer(menu, player, craftingRecipe, maxTransfer) == null) {
            return original;
        }
        if (doTransfer) {
            ClientDeepNullJeiSession.markTransfer(menu);
            ClientPacketDistributor.sendToServer(new DeepNullPayloads.CraftingTransferPayload(craftingRecipe.id().identifier(), maxTransfer));
        }
        return null;
    }
}
