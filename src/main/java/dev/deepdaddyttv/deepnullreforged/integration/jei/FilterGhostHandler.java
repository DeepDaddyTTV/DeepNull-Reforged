package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.client.DeepNullFilterScreen;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterEntry;
import dev.deepdaddyttv.deepnullreforged.inventory.NullFilter;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidType;
import mezz.jei.api.fabric.ingredients.fluids.IJeiFluidIngredient;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.client.renderer.Rect2i;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Dragging an item (or, for a DampNull, a fluid) from JEI into the open filter list; Shift-click adds it directly. */
final class FilterGhostHandler implements IGhostIngredientHandler<DeepNullFilterScreen> {
    private @Nullable DeepNullFilterScreen dragScreen;

    @Override
    public <I> List<Target<I>> getTargetsTyped(DeepNullFilterScreen screen, ITypedIngredient<I> ingredient, boolean doStart) {
        if (!screen.isFilterListView() || entryFor(screen, ingredient.getIngredient()).isEmpty()) {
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

    @Override
    public <I> boolean quickMove(DeepNullFilterScreen screen, ITypedIngredient<I> ingredient) {
        return screen.isFilterListView() && screen.addToOpenList(entryFor(screen, ingredient.getIngredient()));
    }

    @Override
    public void onComplete() {
        if (dragScreen != null) {
            dragScreen.setDraggingFromViewer(false);
            dragScreen = null;
        }
    }

    /** JEI hands out Fabric fluids as its own ingredient, which the screen doesn't know. */
    private static FilterEntry entryFor(DeepNullFilterScreen screen, Object ingredient) {
        return screen.entryFor(ingredient instanceof IJeiFluidIngredient fluid
                ? new FluidStack(fluid.getFluidVariant().getFluid(), FluidType.BUCKET_VOLUME) : ingredient);
    }

    private record SlotTarget<I>(DeepNullFilterScreen screen, int slot, Rect2i area) implements Target<I> {
        @Override
        public Rect2i getArea() {
            return area;
        }

        @Override
        public void accept(I ingredient) {
            FilterEntry entry = entryFor(screen, ingredient);
            if (!entry.isEmpty()) {
                screen.setEntry(slot, entry);
            }
        }
    }
}
