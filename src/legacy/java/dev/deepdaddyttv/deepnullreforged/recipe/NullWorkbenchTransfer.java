package dev.deepdaddyttv.deepnullreforged.recipe;

import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Objects;

/**
 * JEI's transfer button on a Null Workbench recipe page (main line): fills the Craft tab's inputs from the player's
 * inventory. Kept free of JEI classes so the server can run it.
 */
public final class NullWorkbenchTransfer {
    private NullWorkbenchTransfer() {
    }

    @Nullable
    public static NullWorkbenchRecipes.CraftRecipe findRecipe(ResourceLocation resultItemId) {
        for (NullWorkbenchRecipes.CraftRecipe recipe : NullWorkbenchRecipes.all()) {
            if (Objects.equals(recipe.result().getItem().getRegistryName(), resultItemId)) return recipe;
        }
        return null;
    }

    public static boolean canTransfer(NullWorkbenchMenu menu, PlayerEntity player, NullWorkbenchRecipes.CraftRecipe recipe) {
        if (!menu.hasWorkbench()) return false;
        PlayerInventory inventory = player.inventory;
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            ItemStack slotStack = menu.slots.get(NullWorkbenchBlockEntity.INPUT_SLOT_START + i).getItem();
            ItemStack wanted = recipe.ingredients().get(i).stack();
            boolean same = slotStack.getItem() == wanted.getItem();
            if (!slotStack.isEmpty() && (!same || slotStack.getCount() > wanted.getCount())) return false;
            int missing = wanted.getCount() - (same ? slotStack.getCount() : 0);
            if (missing > 0 && countInInventory(inventory, wanted) < missing) return false;
        }
        for (int i = recipe.ingredients().size(); i < NullWorkbenchBlockEntity.INPUT_SLOT_COUNT; i++) {
            if (!menu.slots.get(NullWorkbenchBlockEntity.INPUT_SLOT_START + i).getItem().isEmpty()) return false;
        }
        return true;
    }

    public static boolean executeTransfer(NullWorkbenchMenu menu, PlayerEntity player, NullWorkbenchRecipes.CraftRecipe recipe) {
        NullWorkbenchBlockEntity workbench = menu.getWorkbench();
        if (workbench == null || !canTransfer(menu, player, recipe)) return false;
        PlayerInventory inventory = player.inventory;
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            int slotIndex = NullWorkbenchBlockEntity.INPUT_SLOT_START + i;
            ItemStack existing = workbench.getItemHandler().getStackInSlot(slotIndex);
            ItemStack wanted = recipe.ingredients().get(i).stack();
            int existingCount = existing.getItem() == wanted.getItem() ? existing.getCount() : 0;
            int missing = wanted.getCount() - existingCount;
            if (missing <= 0) continue;
            int extracted = extractFromInventory(inventory, wanted, missing);
            ItemStack updated = existing.isEmpty() ? wanted.copy() : existing.copy();
            updated.setCount(existingCount + extracted);
            workbench.getItemHandler().setStackInSlot(slotIndex, updated);
            if (extracted != missing) break;
        }
        workbench.setChangedAndSync();
        return true;
    }

    private static int countInInventory(PlayerInventory inventory, ItemStack template) {
        int total = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() == template.getItem()) total += stack.getCount();
        }
        return total;
    }

    private static int extractFromInventory(PlayerInventory inventory, ItemStack template, int amount) {
        int remaining = amount;
        for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() != template.getItem()) continue;
            int take = Math.min(remaining, stack.getCount());
            stack.shrink(take);
            remaining -= take;
        }
        inventory.setChanged();
        return amount - remaining;
    }
}
