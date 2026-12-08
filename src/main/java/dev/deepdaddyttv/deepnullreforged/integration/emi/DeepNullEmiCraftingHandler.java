package dev.deepdaddyttv.deepnullreforged.integration.emi;

import dev.deepdaddyttv.deepnullreforged.client.ClientDeepNullJeiSession;
import dev.deepdaddyttv.deepnullreforged.integration.jei.DeepNullCraftingTransferSupport;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import dev.deepdaddyttv.deepnullreforged.compat.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Fills a crafting grid from the player's inventory and carried DeepNulls. It takes over only fills into the grid of
 * crafting recipes that need a Null's contents; everything else, including craft-to-cursor and craft-to-inventory,
 * goes to EMI's own handler.
 */
final class DeepNullEmiCraftingHandler<T extends AbstractContainerMenu> implements EmiRecipeHandler<T> {
    private final List<EmiRecipeHandler<T>> fallbacks;

    DeepNullEmiCraftingHandler(List<EmiRecipeHandler<T>> fallbacks) {
        this.fallbacks = fallbacks;
    }

    @Override
    public EmiPlayerInventory getInventory(AbstractContainerScreen<T> screen) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return new EmiPlayerInventory(List.of());
        }
        // The player's items plus what carried Nulls can hand out, so EMI shows these recipes as craftable.
        List<EmiStack> stacks = new ArrayList<>();
        for (ItemStack stack : player.getInventory().items) {
            if (stack.isEmpty()) {
                continue;
            }
            stacks.add(EmiStack.of(stack));
            if (stack.getItem() instanceof DeepNullItem deepNullItem) {
                DeepNullInventory inventory = new DeepNullInventory(deepNullItem.tier(), stack, player.getLevel().registryAccess(), null);
                if (inventory.isFluidOnly()) {
                    continue;
                }
                for (int slot = 0; slot < inventory.getSlots(); slot++) {
                    int amount = inventory.getExtractableAmount(slot);
                    if (amount > 0) {
                        stacks.add(EmiStack.of(inventory.getStackInSlot(slot), amount));
                    }
                }
            }
        }
        return new EmiPlayerInventory(stacks);
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        return craftingRecipe(recipe) != null || fallback(recipe) != null;
    }

    @Override
    public boolean canCraft(EmiRecipe recipe, EmiCraftContext<T> context) {
        if (takesOver(recipe, context)) {
            return true;
        }
        EmiRecipeHandler<T> fallback = fallback(recipe);
        return fallback != null && fallback.canCraft(recipe, vanillaContext(context));
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<T> context) {
        if (takesOver(recipe, context)) {
            RecipeHolder<CraftingRecipe> holder = craftingRecipe(recipe);
            AbstractContainerMenu menu = context.getScreenHandler();
            ClientDeepNullJeiSession.markTransfer(menu);
            PacketDistributor.sendToServer(new DeepNullPayloads.CraftingTransferPayload(holder.id(), context.getAmount() > 1));
            // EMI 0.7 leaves its recipe screen open after a fill, so show the crafting screen again here.
            Minecraft.getInstance().setScreen(context.getScreen());
            return true;
        }
        EmiRecipeHandler<T> fallback = fallback(recipe);
        return fallback != null && fallback.craft(recipe, vanillaContext(context));
    }

    /** A fill into the grid (not craft-to-cursor or craft-to-inventory) that EMI's own handler cannot do from the inventory alone, and the Nulls make possible. */
    private boolean takesOver(EmiRecipe recipe, EmiCraftContext<T> context) {
        RecipeHolder<CraftingRecipe> holder = craftingRecipe(recipe);
        Player player = Minecraft.getInstance().player;
        if (holder == null || player == null || context.getDestination() != EmiCraftContext.Destination.NONE) {
            return false;
        }
        EmiRecipeHandler<T> fallback = fallback(recipe);
        if (fallback != null && fallback.canCraft(recipe, vanillaContext(context))) {
            return false;
        }
        return DeepNullCraftingTransferSupport.planTransfer(context.getScreenHandler(), player, holder, context.getAmount() > 1) != null;
    }

    private EmiCraftContext<T> vanillaContext(EmiCraftContext<T> context) {
        Player player = Minecraft.getInstance().player;
        // Not EmiPlayerInventory.of(player): that asks the screen's first handler, which is this one, so it would count
        // the Nulls too and EMI's own handler would claim fills it cannot do.
        return new EmiCraftContext<>(context.getScreen(), new EmiPlayerInventory(player), context.getType(), context.getDestination(), context.getAmount());
    }

    private @Nullable EmiRecipeHandler<T> fallback(EmiRecipe recipe) {
        for (EmiRecipeHandler<T> handler : fallbacks) {
            if (handler.supportsRecipe(recipe)) {
                return handler;
            }
        }
        return null;
    }

    private static @Nullable RecipeHolder<CraftingRecipe> craftingRecipe(EmiRecipe recipe) {
        if (recipe.getCategory() != VanillaEmiRecipeCategories.CRAFTING) {
            return null;
        }
        // EMI 0.7 has no backing-recipe accessor; its vanilla crafting recipes share the recipe id.
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        if (recipe.getId() == null || minecraft.level == null) {
            return null;
        }
        Object backing = minecraft.level.getRecipeManager().byKey(recipe.getId()).orElse(null);
        return backing instanceof CraftingRecipe craftingRecipe ? RecipeHolder.of(craftingRecipe) : null;
    }
}
