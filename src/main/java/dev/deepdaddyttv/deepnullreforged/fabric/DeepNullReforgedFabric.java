package dev.deepdaddyttv.deepnullreforged.fabric;

import net.minecraft.core.Registry;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.event.CommonEvents;
import dev.deepdaddyttv.deepnullreforged.integration.craftingtweaks.CraftingTweaksCompat;
import dev.deepdaddyttv.deepnullreforged.integration.trinkets.TrinketsCompat;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.world.item.Item;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import dev.deepdaddyttv.deepnullreforged.network.NullWorkbenchPayloads;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

public final class DeepNullReforgedFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ServerLifecycleHooks.initialize();
        String version = FabricLoader.getInstance()
                .getModContainer(DeepNullReforged.MODID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("0.0.0");
        DeepNullPlayerState.initialize();
        DeepNullConfig.registerFabricConfigs(DeepNullReforged.MODID);
        DeepNullReforged.initialize(version);
        CommonEvents.register();
        DeepNullCiSmoke.initializeServer();
        RegisterPayloadHandlersEvent payloadHandlersEvent = new RegisterPayloadHandlersEvent();
        DeepNullPayloads.register(payloadHandlersEvent);
        NullWorkbenchPayloads.register(payloadHandlersEvent);
        if (classPresent("net.blay09.mods.craftingtweaks.api.CraftingTweaksAPI")) {
            CraftingTweaksCompat.initialize();
        }
        if (FabricLoader.getInstance().isModLoaded("trinkets")) {
            for (Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
                if (item instanceof DeepNullItem) {
                    TrinketsCompat.registerDeepNull(item);
                }
            }
        }
    }

    private static boolean classPresent(String className) {
        try {
            Class.forName(className, false, DeepNullReforgedFabric.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException exception) {
            return false;
        }
    }
}
