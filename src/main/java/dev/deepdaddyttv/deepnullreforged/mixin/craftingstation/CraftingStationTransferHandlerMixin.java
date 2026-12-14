package dev.deepdaddyttv.deepnullreforged.mixin.craftingstation;

import dev.deepdaddyttv.deepnullreforged.integration.jei.CraftingStationTransfer;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Crafting Station registers its own JEI transfer for its menu, and JEI keeps one handler per
 * menu. When that handler can't find the ingredients (it only sees the player's inventory and the
 * station's neighbours), fall back to filling the grid from the player's carried Nulls.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.craftingstationjei.jei.CraftingStationTransferHandler", remap = false)
public abstract class CraftingStationTransferHandlerMixin {
    @Inject(
            method = "transferRecipe(Lcom/leclowndu93150/craftingstationjei/menu/CraftingStationMenu;Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;Lnet/minecraft/world/entity/player/Player;ZZ)Lmezz/jei/api/recipe/transfer/IRecipeTransferError;",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private void deepnullreforged$fallBackToNulls(
            @Coerce AbstractContainerMenu menu,
            RecipeHolder<?> recipe,
            IRecipeSlotsView recipeSlots,
            Player player,
            boolean maxTransfer,
            boolean doTransfer,
            CallbackInfoReturnable<IRecipeTransferError> cir
    ) {
        IRecipeTransferError replacement = CraftingStationTransfer.fallBack(cir.getReturnValue(), menu, recipe, player, maxTransfer, doTransfer);
        if (replacement != cir.getReturnValue()) {
            cir.setReturnValue(replacement);
        }
    }
}
