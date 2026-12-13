package dev.deepdaddyttv.deepnullreforged.integration.emi;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.EmiRecipeFiller;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import java.util.ArrayList;
import java.util.List;

/**
 * EMI support: the crafting-grid recipe fill (the "+" button) can take ingredients from carried DeepNulls, like the
 * JEI transfer. Off when enableJeiCraftingTransfer is false.
 */
public final class DeepNullEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        // EMI keeps its item list clear of the shortcut rail, side tabs and Info panel, wherever the rail sits.
        try {
            registry.addExclusionArea(dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen.class,
                    (screen, consumer) -> screen.getOverlayExclusionAreas().forEach(area -> consumer.accept(bounds(area))));
            registry.addExclusionArea(dev.deepdaddyttv.deepnullreforged.client.DeepNullFluidScreen.class,
                    (screen, consumer) -> screen.getOverlayExclusionAreas().forEach(area -> consumer.accept(bounds(area))));
        } catch (LinkageError e) {
            // Every 1.18.2 EMI build has exclusion areas; guarded anyway so an odd build only loses them.
            DeepNullReforged.LOGGER.warn("This EMI version can't keep its item list clear of the DeepNull screen; update EMI for that.");
        }
        if (!DeepNullConfig.enableJeiCraftingTransfer()) {
            return;
        }
        try {
            // The player inventory screen is filed under no menu type.
            install(null);
            install(MenuType.CRAFTING);
        } catch (LinkageError e) {
            // Older EMI builds lack the handler list this joins. EMI's own fill still works; it just can't use carried Nulls.
            DeepNullReforged.LOGGER.warn("This EMI version can't fill crafting grids from carried DeepNulls; update EMI for that.");
        }
    }

    /**
     * EMI asks the handlers of a menu in order and uses the first that supports a recipe, and its own plugin always
     * registers first. Put the Null handler in front and hand it EMI's handlers, which it falls back to for every
     * fill it does not take over.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T extends AbstractContainerMenu> void install(MenuType<T> menuType) {
        List handlers = EmiRecipeFiller.handlers.computeIfAbsent(menuType, key -> new ArrayList<>());
        List<EmiRecipeHandler<T>> fallbacks = new ArrayList<>(handlers);
        handlers.add(0, new DeepNullEmiCraftingHandler<>(fallbacks));
    }

    private static dev.emi.emi.api.widget.Bounds bounds(net.minecraft.client.renderer.Rect2i area) {
        return new dev.emi.emi.api.widget.Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight());
    }
}
