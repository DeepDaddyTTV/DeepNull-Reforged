package dev.deepdaddyttv.deepnullreforged.compat;

import java.util.List;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;

/** Builds the 1.20.1 containers that stand in for 1.21's CraftingInput and SingleRecipeInput. */
public final class RecipeInputs {
    private RecipeInputs() {
    }

    public static CraftingContainer crafting(int width, int height, List<ItemStack> items) {
        CraftingContainer container = new TransientCraftingContainer(new DetachedMenu(), width, height);
        for (int i = 0; i < items.size() && i < width * height; i++) {
            container.setItem(i, items.get(i));
        }
        return container;
    }

    public static SimpleContainer single(ItemStack stack) {
        return new SimpleContainer(stack);
    }

    /** CraftingContainer needs a menu to notify; this one ignores the notifications. */
    private static final class DetachedMenu extends AbstractContainerMenu {
        private DetachedMenu() {
            super(null, -1);
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return false;
        }

        @Override
        public void slotsChanged(net.minecraft.world.Container container) {
        }
    }
}
