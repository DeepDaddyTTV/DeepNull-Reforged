package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.platform.network.ClientChannelBridge;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry;
import dev.deepdaddyttv.deepnullreforged.client.render.NullWorkbenchRenderer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry;
import net.minecraft.client.renderer.RenderType;

@Environment(EnvType.CLIENT)
public final class DeepNullReforgedClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenRegistry.register(ModContent.DEEP_NULL_MENU.get(), DeepNullScreen::new);
        ScreenRegistry.register(ModContent.NULL_WORKBENCH_MENU.get(), NullWorkbenchScreen::new);
        ScreenRegistry.register(ModContent.DEEP_NULL_UPGRADE_MENU.get(), DeepNullUpgradeScreen::new);
        ScreenRegistry.register(ModContent.DAMP_NULL_MENU.get(), DampNullScreen::new);
        ScreenRegistry.register(ModContent.DEEP_NULL_FILTER_MENU.get(), dev.deepdaddyttv.deepnullreforged.client.DeepNullFilterScreen::new);
        BlockEntityRendererRegistry.INSTANCE.register(ModContent.NULL_WORKBENCH_TILE.get(), NullWorkbenchRenderer::new);
        BlockEntityRendererRegistry.INSTANCE.register(ModContent.DEEP_NULL_DOCK_TILE.get(), dev.deepdaddyttv.deepnullreforged.client.render.DeepNullDockRenderer::new);
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.NULL_WORKBENCH.get(), RenderType.translucent());
        DeepNullStyleClient.register();
        ClientKeys.register();
        ClientChannelBridge.registerClientReceiver(DeepNullNetwork.CHANNEL);
        ClientGameEvents.register();
    }
}
