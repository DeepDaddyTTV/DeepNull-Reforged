package dev.deepdaddyttv.deepnullreforged.fabric;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.event.CommonEvents;
import dev.deepdaddyttv.deepnullreforged.integration.craftingtweaks.CraftingTweaksCompat;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import dev.deepdaddyttv.deepnullreforged.network.NullWorkbenchPayloads;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import dev.deepdaddyttv.deepnullreforged.compat.network.event.RegisterPayloadHandlersEvent;
import dev.deepdaddyttv.deepnullreforged.compat.server.ServerLifecycleHooks;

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
        DeepNullConfig.useOwnDisabledItems();
        CommonEvents.register();
        if (System.getProperty("fabric-api.gametest") != null) {
            dev.deepdaddyttv.deepnullreforged.gametest.DockableNullGameTests.registerItems();
            dev.deepdaddyttv.deepnullreforged.gametest.TestTank.register();
        }
        DeepNullCiSmoke.initializeServer();
        RegisterPayloadHandlersEvent payloadHandlersEvent = new RegisterPayloadHandlersEvent();
        DeepNullPayloads.register(payloadHandlersEvent);
        NullWorkbenchPayloads.register(payloadHandlersEvent);
        dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.register(payloadHandlersEvent);
        dev.deepdaddyttv.deepnullreforged.recipe.LegacyBlocksCondition.register();
        dev.deepdaddyttv.deepnullreforged.loot.ChestLoot.register();
        // Docks report in to the Null Controller's dock index as they load (NeoForge's BlockEntity#onLoad).
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> {
            if (blockEntity instanceof dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity dock) {
                dock.onLoad();
            }
        });
        if (classPresent("net.blay09.mods.craftingtweaks.api.CraftingTweaksAPI")) {
            CraftingTweaksCompat.initialize();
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
