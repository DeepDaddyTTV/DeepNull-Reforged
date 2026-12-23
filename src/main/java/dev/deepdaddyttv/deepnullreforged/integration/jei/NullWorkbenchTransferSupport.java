package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.recipe.NullUpgradeRecipe;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipe;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class NullWorkbenchTransferSupport {
    private NullWorkbenchTransferSupport() {
    }

    public static boolean canTransfer(NullWorkbenchMenu menu, Player player, NullWorkbenchRecipe recipe) {
        return menu.hasWorkbench() && plan(menu, player, recipe) != null;
    }

    /**
     * Moves the player's real stacks into the grid, components and all, so a Null keeps its contents, upgrades
     * and name. Nothing is taken unless every ingredient can be filled.
     */
    public static boolean executeTransfer(NullWorkbenchMenu menu, Player player, NullWorkbenchRecipe recipe) {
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
    private static @Nullable List<List<Take>> plan(NullWorkbenchMenu menu, Player player, NullWorkbenchRecipe recipe) {
        Inventory inventory = player.getInventory();
        int[] reserved = new int[inventory.getContainerSize()];
        List<List<Take>> plan = new ArrayList<>();
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            ItemStack slotStack = menu.slots.get(NullWorkbenchBlockEntity.INPUT_SLOT_START + i).getItem();
            NullWorkbenchRecipe.CountedIngredient ingredient = recipe.ingredients().get(i);
            if (!slotStack.isEmpty() && (!ingredient.accepts(slotStack) || slotStack.getCount() > ingredient.count())) {
                return null;
            }
            List<Take> takes = findStacks(inventory, reserved, slotStack, ingredient, recipe, player);
            if (takes == null) {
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

    /**
     * The inventory stacks that top one grid slot up. A slot holds one kind of stack, so when an ingredient accepts
     * several (a tag), this uses the first kind the player has enough of.
     */
    private static @Nullable List<Take> findStacks(Inventory inventory, int[] reserved, ItemStack inSlot,
                                                   NullWorkbenchRecipe.CountedIngredient ingredient, NullWorkbenchRecipe recipe, Player player) {
        if (inSlot.getCount() >= ingredient.count()) {
            return List.of();
        }
        for (int first = 0; first < inventory.getContainerSize(); first++) {
            ItemStack kind = inSlot.isEmpty() ? inventory.getItem(first) : inSlot;
            if (!ingredient.accepts(kind) || ingredient.count() > kind.getMaxStackSize()) {
                continue;
            }
            int missing = ingredient.count() - inSlot.getCount();
            List<Take> takes = new ArrayList<>();
            for (int slot = first; slot < inventory.getContainerSize() && missing > 0; slot++) {
                ItemStack stack = inventory.getItem(slot);
                int available = stack.getCount() - reserved[slot];
                if (available <= 0 || !ItemStack.isSameItemSameComponents(kind, stack) || !usable(stack, recipe, player)) {
                    continue;
                }
                int take = Math.min(missing, available);
                takes.add(new Take(slot, take));
                missing -= take;
            }
            if (missing == 0) {
                for (Take take : takes) {
                    reserved[take.slot()] += take.count();
                }
                return takes;
            }
        }
        return null;
    }

    /** A Null that the recipe would have to empty can't be used while it holds anything, so JEI never picks it. */
    private static boolean usable(ItemStack stack, NullWorkbenchRecipe recipe, Player player) {
        if (!(stack.getItem() instanceof DeepNullItem item)
                || (recipe.resultTemplate().getCount() == 1 && NullUpgradeRecipe.canUpgrade(stack, recipe.resultItem()))) {
            return true;
        }
        DeepNullInventory inventory = new DeepNullInventory(item.tier(), stack.copyWithCount(1), player.level().registryAccess(), null);
        return !NullWorkbenchBlockEntity.holdsAnything(inventory);
    }
}
