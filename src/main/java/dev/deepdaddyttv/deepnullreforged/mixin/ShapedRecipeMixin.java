package dev.deepdaddyttv.deepnullreforged.mixin;

import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.recipe.DampNullBucketStandIn;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ShapedRecipe.class)
public abstract class ShapedRecipeMixin {
    @Shadow
    @Final
    private ItemStack result;

    @Inject(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z", at = @At("HEAD"), cancellable = true)
    private void deepnullreforged$refuseDisabledItemOrLinkedCard(CraftingInput input, Level level, CallbackInfoReturnable<Boolean> cir) {
        if (DisabledItems.isDisabled(result) || input.items().stream().anyMatch(EnderUpgradeItem::isLinkedCard)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z", at = @At("RETURN"), cancellable = true)
    private void deepnullreforged$matchDampNullAsBucket(CraftingInput input, Level level, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) {
            ShapedRecipe self = (ShapedRecipe) (Object) this;
            if (DampNullBucketStandIn.matchWithStandIns(input, () -> self.matches(input, level))) {
                cir.setReturnValue(true);
            }
        }
    }

    // Recipe#getRemainingItems is a default method taking the erased RecipeInput; this overrides it in the recipe class.
    public NonNullList<ItemStack> getRemainingItems(net.minecraft.world.item.crafting.RecipeInput recipeInput) {
        CraftingInput input = (CraftingInput) recipeInput;
        List<Ingredient> ingredients = ((ShapedRecipe) (Object) this).getIngredients().stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .toList();
        return DampNullBucketStandIn.remainders(input, ingredients);
    }
}
