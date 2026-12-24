package dev.deepdaddyttv.deepnullreforged.integration.rei;

import dev.architectury.event.EventResult;
import dev.deepdaddyttv.deepnullreforged.client.DeepNullFilterScreen;
import dev.deepdaddyttv.deepnullreforged.client.DeepNullFluidScreen;
import dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen;
import dev.deepdaddyttv.deepnullreforged.compat.network.PacketDistributor;
import dev.deepdaddyttv.deepnullreforged.integration.jei.NullWorkbenchTransferSupport;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.network.NullWorkbenchPayloads;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.entry.filtering.base.BasicFilteringRule;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.screen.ExclusionZones;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Optional Roughly Enough Items support. REI loads this through the {@code rei_client} entrypoint, so nothing here
 * runs when REI is absent.
 */
public final class DeepNullReiPlugin implements REIClientPlugin {
    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        registry.register(new DeepNullReiCraftingTransferHandler());
        registry.register(new WorkbenchHandler());
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new NullWorkbenchCategory());
        registry.addWorkstations(NullWorkbenchDisplay.CATEGORY, EntryStacks.of(ModBlocks.NULL_WORKBENCH.get()));
    }

    /** Keeps REI's list off the tabs and panels beside the Null screens, like the JEI plugin does. */
    @Override
    public void registerExclusionZones(ExclusionZones zones) {
        zones.register(DeepNullScreen.class, screen -> areas(
                screen.getInfoPanelArea(), screen.getShortcutRailArea(), screen.getSideTabArea(), screen.getLeftSideTabArea()));
        zones.register(DeepNullFluidScreen.class, screen -> areas(
                screen.getInfoPanelArea(), screen.getShortcutRailArea(), screen.getSideTabArea(), screen.getLeftSideTabArea()));
        zones.register(DeepNullFilterScreen.class, screen -> areas(screen.getSideTabArea(), screen.getPresetsPanelArea()));
    }

    private static List<Rectangle> areas(@Nullable Rect2i... areas) {
        return Stream.of(areas).filter(Objects::nonNull)
                .map(area -> new Rectangle(area.getX(), area.getY(), area.getWidth(), area.getHeight()))
                .toList();
    }

    /** Leaves the items this server has turned off out of REI's list. */
    @Override
    public void registerBasicEntryFiltering(BasicFilteringRule<?> rule) {
        rule.hide(DeepNullReiPlugin::disabledEntries);
    }

    /** Adds the Null Workbench's recipes, and leaves out every recipe that would make an item that is turned off. */
    @Override
    public void registerDisplays(DisplayRegistry registry) {
        NullWorkbenchRecipes.clientRecipes().forEach(holder -> registry.add(new NullWorkbenchDisplay(holder), holder));
        registry.registerVisibilityPredicate((category, display) ->
                makesDisabledItem(display) ? EventResult.interruptFalse() : EventResult.pass());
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
                        menu.getBlockPos(), display.holder().id().identifier(), context.isStackedCrafting()));
            }
            return Result.createSuccessful().blocksFurtherHandling();
        }
    }

    private static Collection<EntryStack<?>> disabledEntries() {
        List<EntryStack<?>> disabled = new ArrayList<>();
        ModItems.ITEMS.getEntries().stream()
                .filter(item -> DisabledItems.isDisabled(item.get()))
                .forEach(item -> disabled.add(EntryStacks.of(item.get())));
        return disabled;
    }

    /** Every output has to be turned off, or a tag's page would go as soon as one of its items is. */
    private static boolean makesDisabledItem(Display display) {
        List<EntryStack<?>> outputs = new ArrayList<>();
        display.getOutputEntries().forEach(outputs::addAll);
        return !outputs.isEmpty() && outputs.stream()
                .allMatch(entry -> entry.getType() == VanillaEntryTypes.ITEM && DisabledItems.isDisabled(entry.<ItemStack>castValue()));
    }
}
