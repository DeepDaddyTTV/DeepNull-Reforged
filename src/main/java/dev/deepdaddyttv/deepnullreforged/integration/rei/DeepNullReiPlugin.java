package dev.deepdaddyttv.deepnullreforged.integration.rei;

import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.architectury.event.EventResult;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.client.registry.screen.ExclusionZones;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.world.item.ItemStack;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.client.ClientDeepNullJeiSession;
import dev.deepdaddyttv.deepnullreforged.client.DeepNullFilterScreen;
import dev.deepdaddyttv.deepnullreforged.client.DeepNullFluidScreen;
import dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen;
import dev.deepdaddyttv.deepnullreforged.client.ViewerExtraAreas;
import dev.deepdaddyttv.deepnullreforged.integration.jei.DeepNullCraftingTransferSupport;
import dev.deepdaddyttv.deepnullreforged.integration.jei.NullWorkbenchTransferSupport;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import dev.deepdaddyttv.deepnullreforged.network.NullWorkbenchPayloads;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.plugin.common.displays.crafting.DefaultCraftingDisplay;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * REI support: the recipe "+" button fills the player and crafting-table grids from the inventory and carried
 * DeepNulls, like the JEI transfer. When the ingredients are not there it steps aside so REI's own handler shows
 * what is missing. Off when enableJeiCraftingTransfer is false. The Null Workbench's recipes have their own page. Items
 * in the disabledItems option are hidden.
 */
public final class DeepNullReiPlugin implements REIClientPlugin {
    /** Leaves out the items this server has turned off. */
    @Override
    public void registerEntries(EntryRegistry registry) {
        for (ItemStack stack : DisabledItems.stacks()) {
            registry.removeEntry(EntryStacks.of(stack));
        }
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new NullWorkbenchCategory());
        registry.addWorkstations(NullWorkbenchDisplay.CATEGORY, EntryStacks.of(ModBlocks.NULL_WORKBENCH.get()));
    }

    /** Leaves out the recipes that would make an item this server has turned off. */
    @Override
    public void registerDisplays(DisplayRegistry registry) {
        NullWorkbenchRecipes.all(registry.getRecipeManager()).forEach(holder -> registry.add(new NullWorkbenchDisplay(holder), holder));
        registry.registerVisibilityPredicate((category, display) -> makesDisabledItem(display) ? EventResult.interruptFalse() : EventResult.pass());
    }

    private static boolean makesDisabledItem(Display display) {
        List<EntryIngredient> outputs = display.getOutputEntries();
        return !outputs.isEmpty() && outputs.stream().flatMap(List::stream)
                .allMatch(entry -> entry.getValue() instanceof ItemStack stack && DisabledItems.isDisabled(stack));
    }

    @Override
    public void registerExclusionZones(ExclusionZones zones) {
        zones.register(DeepNullScreen.class, screen -> rectangles(ViewerExtraAreas.of(screen)));
        zones.register(DeepNullFluidScreen.class, screen -> rectangles(ViewerExtraAreas.of(screen)));
        zones.register(DeepNullFilterScreen.class, screen -> rectangles(ViewerExtraAreas.of(screen)));
    }

    private static List<Rectangle> rectangles(List<Rect2i> areas) {
        return areas.stream().map(area -> new Rectangle(area.getX(), area.getY(), area.getWidth(), area.getHeight())).toList();
    }

    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        registry.register(new WorkbenchHandler());
        if (DeepNullConfig.enableJeiCraftingTransfer()) {
            registry.register(new CraftingHandler());
        }
    }

    /** Fills the Null Workbench's Craft tab from the player's inventory, like the JEI transfer. */
    private static final class WorkbenchHandler implements TransferHandler {
        @Override
        public Result handle(Context context) {
            Player player = context.getMinecraft().player;
            if (!(context.getDisplay() instanceof NullWorkbenchDisplay display)
                    || !(context.getMenu() instanceof NullWorkbenchMenu menu) || player == null) {
                return Result.createNotApplicable();
            }
            if (!NullWorkbenchTransferSupport.canTransfer(menu, player, display.holder().value())) {
                return Result.createFailed(Component.translatable("jei.deepnullreforged.transfer.missing"));
            }
            if (context.isActuallyCrafting()) {
                PacketDistributor.sendToServer(new NullWorkbenchPayloads.TransferRecipePayload(
                        menu.getBlockPos(), display.holder().id(), context.isStackedCrafting()));
            }
            return Result.createSuccessful().blocksFurtherHandling();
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

        @SuppressWarnings("unchecked")
        private static @Nullable RecipeHolder<CraftingRecipe> craftingRecipe(Context context) {
            if (!(context.getDisplay() instanceof DefaultCraftingDisplay<?> display)) {
                return null;
            }
            RecipeHolder<?> holder = display.getOptionalRecipe().orElse(null);
            return holder != null && holder.value() instanceof CraftingRecipe ? (RecipeHolder<CraftingRecipe>) holder : null;
        }
    }
}
