package dev.deepdaddyttv.deepnullreforged;

import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class DeepNullReforged implements ModInitializer {
    public static final String MODID = "deepnullreforged";

    public static final CreativeModeTab TAB = FabricItemGroupBuilder.build(id(MODID),
            () -> new ItemStack(ModContent.DEEP_NULLS[0].get()));

    @Override
    public void onInitialize() {
        DeepNullConfig.register();
        ModContent.register();
        DeepNullNetwork.register();
        DeepNullEvents.register();
        dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity.registerStorages();
        dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity.registerStorages();
        dev.deepdaddyttv.deepnullreforged.platform.energy.RebornEnergyBridge.register();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }
}
