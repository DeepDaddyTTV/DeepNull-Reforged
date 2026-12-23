package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.client.DeepNullFilterScreen;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterEntry;
import dev.deepdaddyttv.deepnullreforged.inventory.NullFilter;
import mezz.jei.api.fabric.ingredients.fluids.IJeiFluidIngredient;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IJeiRuntime;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Dragging an item (or, for a DampNull, a fluid) from JEI into the open filter list; Shift-click adds it directly. */
final class FilterGhostHandler implements IGhostIngredientHandler<DeepNullFilterScreen> {
    private static final ResourceLocation BEFORE_JEI = DeepNullReforged.id("before_jei");
    private static @Nullable IJeiRuntime runtime;

    static {
        listenForShiftClicks();
    }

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

    /** JEI's fluids come in its own wrapper on Fabric. */
    private static FilterEntry entryFor(DeepNullFilterScreen screen, Object ingredient) {
        return screen.entryFor(ingredient instanceof IJeiFluidIngredient fluid
                ? new FluidStack(fluid.getFluidVariant().getFluid(), FluidType.BUCKET_VOLUME) : ingredient);
    }

    /**
     * This JEI version has no hook for Shift-clicks on its ingredients, so they are taken from the screen's own clicks
     * before JEI sees them.
     */
    private static void listenForShiftClicks() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof DeepNullFilterScreen filterScreen) {
                var clicks = ScreenMouseEvents.allowMouseClick(screen);
                clicks.addPhaseOrdering(BEFORE_JEI, Event.DEFAULT_PHASE);
                clicks.register(BEFORE_JEI, (current, mouseX, mouseY, button) -> !quickMove(filterScreen, button));
            }
        });
    }

    static void setRuntime(@Nullable IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    private static boolean quickMove(DeepNullFilterScreen screen, int button) {
        // With an item on the cursor the click is not JEI's: taking it would drop that item when the button is released.
        if (runtime == null || button != GLFW.GLFW_MOUSE_BUTTON_LEFT || !Screen.hasShiftDown()
                || !screen.isFilterListView() || !screen.getMenu().getCarried().isEmpty()) {
            return false;
        }
        Optional<ITypedIngredient<?>> hovered = runtime.getIngredientListOverlay().getIngredientUnderMouse()
                .or(() -> runtime.getBookmarkOverlay().getIngredientUnderMouse());
        return hovered.isPresent() && screen.addToOpenList(entryFor(screen, hovered.get().getIngredient()));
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
            FilterEntry entry = entryFor(screen, ingredient);
            if (!entry.isEmpty()) {
                screen.setEntry(slot, entry);
            }
        }
    }
}
