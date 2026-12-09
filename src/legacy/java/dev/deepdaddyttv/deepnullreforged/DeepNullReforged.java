package dev.deepdaddyttv.deepnullreforged;

import dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.client.gui.ScreenManager;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.data.RecipeValidationProvider;
import net.minecraftforge.fml.event.lifecycle.GatherDataEvent;

@Mod(DeepNullReforged.MODID)
public final class DeepNullReforged {
    public static final String MODID = "deepnullreforged";

    public static final ItemGroup TAB = new ItemGroup(MODID) {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ModContent.DEEP_NULLS[0].get());
        }
    };

    public DeepNullReforged() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        DeepNullConfig.register();
        modBus.addListener(DeepNullConfig::onLoad);
        modBus.addListener(DeepNullConfig::onReload);
        DeepNullNetwork.register();
        ModContent.register(modBus);
        modBus.addListener(this::gatherData);
        MinecraftForge.EVENT_BUS.register(new DeepNullEvents());
    }

    private void gatherData(GatherDataEvent event) {
        if (event.includeServer()) {
            String resources = System.getProperty("deepnull.sourceResources");
            if (resources == null) throw new IllegalStateException("Missing deepnull.sourceResources data-run property");
            event.getGenerator().addProvider(new RecipeValidationProvider(java.nio.file.Paths.get(resources)));
            event.getGenerator().addProvider(new dev.deepdaddyttv.deepnullreforged.data.RegressionValidationProvider());
        }
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ClientSetup {
        private ClientSetup() {
        }

        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(new Runnable() {
                @Override
                public void run() {
                    ScreenManager.register(ModContent.DEEP_NULL_MENU.get(), DeepNullScreen::new);
                    ScreenManager.register(ModContent.DEEP_NULL_UPGRADE_MENU.get(), dev.deepdaddyttv.deepnullreforged.client.DeepNullUpgradeScreen::new);
                    ScreenManager.register(ModContent.DAMP_NULL_MENU.get(), dev.deepdaddyttv.deepnullreforged.client.DampNullScreen::new);
                    ScreenManager.register(ModContent.DEEP_NULL_FILTER_MENU.get(), dev.deepdaddyttv.deepnullreforged.client.DeepNullFilterScreen::new);
                    ScreenManager.register(ModContent.NULL_WORKBENCH_MENU.get(), dev.deepdaddyttv.deepnullreforged.client.NullWorkbenchScreen::new);
                    net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(ModContent.NULL_WORKBENCH_TILE.get(),
                            dev.deepdaddyttv.deepnullreforged.client.render.NullWorkbenchRenderer::new);
                    net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(ModContent.DEEP_NULL_DOCK_TILE.get(),
                            dev.deepdaddyttv.deepnullreforged.client.render.DeepNullDockRenderer::new);
                    net.minecraft.client.renderer.RenderTypeLookup.setRenderLayer(ModContent.NULL_WORKBENCH.get(),
                            net.minecraft.client.renderer.RenderType.translucent());
                    dev.deepdaddyttv.deepnullreforged.client.DeepNullStyleClient.registerModelProperties();
                    dev.deepdaddyttv.deepnullreforged.client.ClientKeys.register();
                }
            });
        }

        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void onItemColors(net.minecraftforge.client.event.ColorHandlerEvent.Item event) {
            dev.deepdaddyttv.deepnullreforged.client.DeepNullStyleClient.registerColors(event.getItemColors());
        }
    }
}
