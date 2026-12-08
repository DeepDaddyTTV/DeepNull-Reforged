package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Builds detached crafting grids for recipe lookups outside a real crafting menu. */
public final class Crafting {
    private Crafting() {
    }

    public static CraftingContainer input(int width, int height, List<ItemStack> items) {
        CraftingContainer container = new CraftingContainer(new DetachedMenu(), width, height);
        for (int index = 0; index < items.size() && index < width * height; index++) {
            container.setItem(index, items.get(index));
        }
        return container;
    }

    public static SimpleContainer single(ItemStack stack) {
        return new SimpleContainer(stack);
    }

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
            return true;
        }
    }
}
