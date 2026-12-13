package dev.deepdaddyttv.deepnullreforged.integration.rei;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.client.ClientDeepNullJeiSession;
import dev.deepdaddyttv.deepnullreforged.integration.jei.DeepNullCraftingTransferSupport;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.plugin.common.displays.crafting.DefaultCraftingDisplay;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.crafting.CraftingRecipe;
import dev.deepdaddyttv.deepnullreforged.compat.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * REI support: the recipe "+" button fills the player and crafting-table grids from the inventory and carried
 * DeepNulls, like the JEI transfer. When the ingredients are not there it steps aside so REI's own handler shows
 * what is missing. Off when enableJeiCraftingTransfer is false.
 */
public final class DeepNullReiPlugin implements REIClientPlugin {
    @Override
    public void registerExclusionZones(me.shedaniel.rei.api.client.registry.screen.ExclusionZones zones) {
        // REI keeps its item list clear of the shortcut rail, side tabs and Info panel, wherever the rail sits.
        zones.register(dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen.class,
                screen -> rectangles(screen.getOverlayExclusionAreas()));
        zones.register(dev.deepdaddyttv.deepnullreforged.client.DeepNullFluidScreen.class,
                screen -> rectangles(screen.getOverlayExclusionAreas()));
    }

    private static java.util.List<me.shedaniel.math.Rectangle> rectangles(java.util.List<net.minecraft.client.renderer.Rect2i> areas) {
        return areas.stream()
                .map(area -> new me.shedaniel.math.Rectangle(area.getX(), area.getY(), area.getWidth(), area.getHeight()))
                .toList();
    }

    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        if (DeepNullConfig.enableJeiCraftingTransfer()) {
            registry.register(new CraftingHandler());
        }
    }

    private static final class CraftingHandler implements TransferHandler {
        @Override
        public double getPriority() {
            // Ahead of REI's own crafting handler, which only uses the inventory.
            return 10.0D;
        }

        @Override
        public Result handle(Context context) {
            RecipeHolder<CraftingRecipe> recipe = craftingRecipe(context);
            AbstractContainerMenu menu = context.getMenu();
            Player player = context.getMinecraft().player;
            if (recipe == null || menu == null || player == null || DeepNullCraftingTransferSupport.resolveContext(menu) == null) {
                return Result.createNotApplicable();
            }
            boolean maxTransfer = context.isStackedCrafting();
            if (DeepNullCraftingTransferSupport.planTransfer(menu, player, recipe, maxTransfer) == null) {
                return Result.createNotApplicable();
            }
            if (!context.isActuallyCrafting()) {
                return Result.createSuccessful();
            }
            ClientDeepNullJeiSession.markTransfer(menu);
            PacketDistributor.sendToServer(new DeepNullPayloads.CraftingTransferPayload(recipe.id(), maxTransfer));
            return Result.createSuccessful();
        }

        private static @Nullable RecipeHolder<CraftingRecipe> craftingRecipe(Context context) {
            if (!(context.getDisplay() instanceof DefaultCraftingDisplay<?> display)) {
                return null;
            }
            Object backing = display.getOptionalRecipe().orElse(null);
            return backing instanceof CraftingRecipe craftingRecipe ? RecipeHolder.of(craftingRecipe) : null;
        }
    }
}
