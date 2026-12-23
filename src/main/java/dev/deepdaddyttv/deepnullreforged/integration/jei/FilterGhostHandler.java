package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.client.DeepNullFilterScreen;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterEntry;
import dev.deepdaddyttv.deepnullreforged.inventory.NullFilter;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Dragging an item (or, for a DampNull, a fluid or chemical) from JEI into the open filter list; Shift-click adds it directly. */
final class FilterGhostHandler<T extends Screen> implements IGhostIngredientHandler<T> {
    private @Nullable DeepNullFilterScreen dragScreen;

    @Override
    public <I> List<Target<I>> getTargetsTyped(T gui, ITypedIngredient<I> ingredient, boolean doStart) {
        if (!(gui instanceof DeepNullFilterScreen screen) || !screen.isFilterListView() || screen.entryFor(ingredient.getIngredient()).isEmpty()) {
            return List.of();
        }
        List<Target<I>> targets = new ArrayList<>();
        Rect2i popup = screen.getPresetsPanelArea();
        for (int slot = 0; slot < NullFilter.LIST_SIZE; slot++) {
            Rect2i area = screen.filterSlotArea(slot);
            if (popup == null || !popup.contains(area.getX(), area.getY())) {
                targets.add(new SlotTarget<>(screen, slot, area));
            }
        }
        if (doStart) {
            dragScreen = screen;
            screen.setDraggingFromViewer(true);
        }
        return targets;
    }

    /**
     * Shift-click. Not marked as an override, because only later 1.21.1 versions of JEI have it. The screen is a type
     * parameter so that this method still has the signature those versions call when built against an older one.
     */
    public <I> boolean quickMove(T gui, ITypedIngredient<I> ingredient) {
        return gui instanceof DeepNullFilterScreen screen && screen.isFilterListView() && screen.addToOpenList(screen.entryFor(ingredient.getIngredient()));
    }

    @Override
    public void onComplete() {
        if (dragScreen != null) {
            dragScreen.setDraggingFromViewer(false);
            dragScreen = null;
        }
    }

    private record SlotTarget<I>(DeepNullFilterScreen screen, int slot, Rect2i area) implements Target<I> {
        @Override
        public Rect2i getArea() {
            return area;
        }

        @Override
        public void accept(I ingredient) {
            FilterEntry entry = screen.entryFor(ingredient);
            if (!entry.isEmpty()) {
                screen.setEntry(slot, entry);
            }
        }
    }
}
