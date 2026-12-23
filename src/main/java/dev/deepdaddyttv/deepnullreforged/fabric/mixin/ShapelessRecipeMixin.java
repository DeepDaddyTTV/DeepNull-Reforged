package dev.deepdaddyttv.deepnullreforged.fabric.mixin;

import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.recipe.DampNullBucketStandIn;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ShapelessRecipe.class)
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class ShapelessRecipeMixin implements Recipe {
    @Shadow
    @Final
    private NonNullList<Ingredient> ingredients;

    @Shadow
    @Final
    ItemStack result;

    @Inject(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z", at = @At("HEAD"), cancellable = true)
    private void deepnullreforged$refuseDisabledItemOrLinkedCard(CraftingInput input, Level level, CallbackInfoReturnable<Boolean> cir) {
        if (DisabledItems.isDisabled(result) || input.items().stream().anyMatch(EnderUpgradeItem::isLinkedCard)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z", at = @At("RETURN"), cancellable = true)
    private void deepnullreforged$matchDampNullAsBucket(CraftingInput input, Level level, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || input.ingredientCount() != ingredients.size()) {
            return;
        }
        // Vanilla's fast path counts item types, which can't see a stand-in, so match ingredient by ingredient instead.
        List<ItemStack> items = input.items().stream().filter(stack -> !stack.isEmpty()).toList();
        if (DampNullBucketStandIn.matchWithStandIns(input, () -> DampNullBucketStandIn.matchesUnordered(items, ingredients))) {
            cir.setReturnValue(true);
        }
    }

    // Implementing the raw Recipe makes this a direct override of Recipe#getRemainingItems(RecipeInput), so Loom remaps it to
    // its intermediary name. A plain method kept the Mojang name in the built JAR and overrode nothing; implementing
    // CraftingRecipe instead adds a bridge that sends subclasses' super calls back to their own override (stack overflow).
    @Override
    public NonNullList<ItemStack> getRemainingItems(RecipeInput recipeInput) {
        CraftingInput input = (CraftingInput) recipeInput;
        return DampNullBucketStandIn.remainders(input, ingredients);
    }
}
