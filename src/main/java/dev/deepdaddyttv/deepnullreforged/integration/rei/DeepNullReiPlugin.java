package dev.deepdaddyttv.deepnullreforged.integration.rei;

import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;

/**
 * Optional Roughly Enough Items support. REI loads this through the {@code rei_client} entrypoint, so nothing here
 * runs when REI is absent.
 */
public final class DeepNullReiPlugin implements REIClientPlugin {
    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        registry.register(new DeepNullReiCraftingTransferHandler());
    }
}
