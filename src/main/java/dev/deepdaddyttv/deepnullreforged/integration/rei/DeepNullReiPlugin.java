package dev.deepdaddyttv.deepnullreforged.integration.rei;

import dev.architectury.event.EventResult;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import me.shedaniel.rei.api.client.entry.filtering.base.BasicFilteringRule;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Optional Roughly Enough Items support. REI loads this through the {@code rei_client} entrypoint, so nothing here
 * runs when REI is absent.
 */
public final class DeepNullReiPlugin implements REIClientPlugin {
    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        registry.register(new DeepNullReiCraftingTransferHandler());
    }

    /** Leaves the items this server has turned off out of REI's list. */
    @Override
    public void registerBasicEntryFiltering(BasicFilteringRule<?> rule) {
        rule.hide(DeepNullReiPlugin::disabledEntries);
    }

    /** Leaves out the recipes that would make them, too. */
    @Override
    public void registerDisplays(DisplayRegistry registry) {
        registry.registerVisibilityPredicate((category, display) ->
                makesDisabledItem(display) ? EventResult.interruptFalse() : EventResult.pass());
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
