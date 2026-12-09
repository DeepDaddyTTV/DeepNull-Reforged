package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class NullWorkbenchTransferSupport {
    private NullWorkbenchTransferSupport() {
    }

    public static NullWorkbenchRecipes.CraftRecipe findRecipe(ResourceLocation resultItemId) {
        for (NullWorkbenchRecipes.CraftRecipe recipe : NullWorkbenchRecipes.all()) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(recipe.result().getItem());
            if (Objects.equals(id, resultItemId)) {
                return recipe;
            }
        }
        return null;
    }

    public static boolean canTransfer(NullWorkbenchMenu menu, Player player, NullWorkbenchRecipes.CraftRecipe recipe) {
        return menu.hasWorkbench() && plan(menu, player, recipe) != null;
    }

    /**
     * Moves the player's real stacks into the grid, components and all, so a Null keeps its contents, upgrades
     * and name. Nothing is taken unless every ingredient can be filled.
     */
    public static boolean executeTransfer(NullWorkbenchMenu menu, Player player, NullWorkbenchRecipes.CraftRecipe recipe) {
        NullWorkbenchBlockEntity workbench = menu.getWorkbench();
        if (!menu.hasWorkbench() || workbench == null) {
            return false;
        }
        List<List<Take>> plan = plan(menu, player, recipe);
        if (plan == null) {
            return false;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < plan.size(); i++) {
            int slotIndex = NullWorkbenchBlockEntity.INPUT_SLOT_START + i;
            ItemStack updated = workbench.getItemHandler().getStackInSlot(slotIndex).copy();
            for (Take take : plan.get(i)) {
                ItemStack taken = inventory.getItem(take.slot()).split(take.count());
                if (updated.isEmpty()) {
                    updated = taken;
                } else {
                    updated.grow(taken.getCount());
                }
            }
            if (!plan.get(i).isEmpty()) {
                workbench.getItemHandler().setStackInSlot(slotIndex, updated);
            }
        }
        inventory.setChanged();
        workbench.setChangedAndSync();
        return true;
    }

    private record Take(int slot, int count) {
    }

    /** Which inventory stacks fill each ingredient slot, or null if the recipe can't be filled. */
    private static @Nullable List<List<Take>> plan(NullWorkbenchMenu menu, Player player, NullWorkbenchRecipes.CraftRecipe recipe) {
        Inventory inventory = player.getInventory();
        int[] reserved = new int[inventory.items.size()];
        List<List<Take>> plan = new ArrayList<>();
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            ItemStack slotStack = menu.slots.get(NullWorkbenchBlockEntity.INPUT_SLOT_START + i).getItem();
            NullWorkbenchRecipes.IngredientCount ingredient = recipe.ingredients().get(i);
            if (!slotStack.isEmpty() && (!slotStack.is(ingredient.stack().getItem()) || slotStack.getCount() > ingredient.stack().getCount())) {
                return null;
            }
            int missing = ingredient.stack().getCount() - slotStack.getCount();
            ItemStack match = slotStack;
            List<Take> takes = new ArrayList<>();
            for (int slot = 0; slot < inventory.items.size() && missing > 0; slot++) {
                ItemStack stack = inventory.getItem(slot);
                int available = stack.getCount() - reserved[slot];
                if (available <= 0 || !stack.is(ingredient.stack().getItem()) || !usable(stack, recipe, player)) {
                    continue;
                }
                // One grid slot holds one kind of stack: later stacks must match the first one exactly.
                if (!match.isEmpty() && !ItemStack.isSameItemSameTags(match, stack)) {
                    continue;
                }
                int take = Math.min(missing, available);
                takes.add(new Take(slot, take));
                reserved[slot] += take;
                missing -= take;
                if (match.isEmpty()) {
                    match = stack;
                }
            }
            if (missing > 0) {
                return null;
            }
            plan.add(takes);
        }
        for (int i = recipe.ingredients().size(); i < NullWorkbenchBlockEntity.INPUT_SLOT_COUNT; i++) {
            if (!menu.slots.get(NullWorkbenchBlockEntity.INPUT_SLOT_START + i).getItem().isEmpty()) {
                return null;
            }
        }
        return plan;
    }

    /** A Null that holds anything can't become a DampNull, so JEI never picks one for that recipe. */
    private static boolean usable(ItemStack stack, NullWorkbenchRecipes.CraftRecipe recipe, Player player) {
        if (!(recipe.result().getItem() instanceof DampNullItem) || !(stack.getItem() instanceof DeepNullItem item)
                || stack.getItem() instanceof DampNullItem) {
            return true;
        }
        DeepNullInventory inventory = new DeepNullInventory(item.tier(), dev.deepdaddyttv.deepnullreforged.compat.Stacks.copyWithCount(stack, 1), player.level.registryAccess(), null);
        return !NullWorkbenchBlockEntity.holdsAnything(inventory);
    }
}
