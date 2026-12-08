package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.platform.network.ClientChannelBridge;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry;

@Environment(EnvType.CLIENT)
public final class DeepNullReforgedClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenRegistry.register(ModContent.DEEP_NULL_MENU.get(), DeepNullScreen::new);
        ClientKeys.register();
        ClientChannelBridge.registerClientReceiver(DeepNullNetwork.CHANNEL);
        ClientGameEvents.register();
    }
}
