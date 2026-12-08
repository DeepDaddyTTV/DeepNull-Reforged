package dev.deepdaddyttv.deepnullreforged.recipe;

import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;

/** Grid view over a 1.20.1 crafting container, shaped like the newer crafting input. */
public record CraftingInput(CraftingContainer container) {
    public int width() {
        return container.getWidth();
    }

    public int height() {
        return container.getHeight();
    }

    public ItemStack getItem(int x, int y) {
        return container.getItem(x + y * container.getWidth());
    }

    public ItemStack getItem(int index) {
        return container.getItem(index);
    }

    public int size() {
        return container.getContainerSize();
    }
}
