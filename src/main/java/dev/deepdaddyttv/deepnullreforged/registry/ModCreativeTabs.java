package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.fabric.mixin.ItemAccessor;
import java.util.List;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * Minecraft 1.19.2 has no creative tab registry. The tab is built with Fabric's item group
 * builder, and every DeepNull item gets the tab as its category so creative search finds it.
 */
public final class ModCreativeTabs {
    private static CreativeModeTab deepNullTab;

    private ModCreativeTabs() {
    }

    public static CreativeModeTab deepNullTab() {
        return deepNullTab;
    }

    public static void register() {
        if (deepNullTab != null) {
            return;
        }
        deepNullTab = FabricItemGroupBuilder.create(new ResourceLocation(DeepNullReforged.MODID, DeepNullReforged.MODID))
                .icon(() -> ModItems.REDSTONE_DEEP_NULL.get().getDefaultInstance())
                .appendItems(ModCreativeTabs::fill)
                .build();
        for (Item item : Registry.ITEM) {
            ResourceLocation id = Registry.ITEM.getKey(item);
            if (DeepNullReforged.MODID.equals(id.getNamespace()) && item.getItemCategory() == null) {
                ((ItemAccessor) item).deepnullreforged$setCategory(deepNullTab);
            }
        }
    }

    private static void fill(List<ItemStack> output) {
        add(output, ModItems.REDSTONE_DEEP_NULL.get());
        add(output, ModItems.LAPIS_DEEP_NULL.get());
        add(output, ModItems.IRON_DEEP_NULL.get());
        add(output, ModItems.GOLD_DEEP_NULL.get());
        add(output, ModItems.DIAMOND_DEEP_NULL.get());
        add(output, ModItems.EMERALD_DEEP_NULL.get());
        add(output, ModItems.CREATIVE_DEEP_NULL.get());
        add(output, ModItems.REDSTONE_DAMP_NULL.get());
        add(output, ModItems.LAPIS_DAMP_NULL.get());
        add(output, ModItems.IRON_DAMP_NULL.get());
        add(output, ModItems.GOLD_DAMP_NULL.get());
        add(output, ModItems.DIAMOND_DAMP_NULL.get());
        add(output, ModItems.EMERALD_DAMP_NULL.get());
        add(output, ModItems.CREATIVE_DAMP_NULL.get());
        add(output, ModItems.REDSTONE_PANEL.get());
        add(output, ModItems.LAPIS_PANEL.get());
        add(output, ModItems.IRON_PANEL.get());
        add(output, ModItems.GOLD_PANEL.get());
        add(output, ModItems.DIAMOND_PANEL.get());
        add(output, ModItems.EMERALD_PANEL.get());
        add(output, ModItems.FILTER.get());
        add(output, ModItems.UPGRADE_CORE.get());
        add(output, ModItems.ENDER_UPGRADE_CORE.get());
        add(output, ModItems.SYNCHRONIZER.get());
        add(output, ModItems.FILTER_UPGRADE.get());
        add(output, ModItems.FLUID_UPGRADE.get());
        add(output, ModItems.ENERGY_UPGRADE.get());
        add(output, ModItems.DEEP_ENERGY_UPGRADE.get());
        add(output, ModItems.AUTO_FEEDING_UPGRADE.get());
        add(output, ModItems.AUTO_SMELTING_UPGRADE.get());
        add(output, ModItems.BASIC_COMPRESSION_UPGRADE.get());
        add(output, ModItems.ADVANCED_COMPRESSION_UPGRADE.get());
        add(output, ModItems.STONEWORKS_UPGRADE.get());
        add(output, ModItems.STONE_GENERATOR_UPGRADE.get());
        add(output, ModItems.OBSIDIAN_GENERATOR_UPGRADE.get());
        add(output, ModItems.SPONGE_UPGRADE.get());
        if (DeepNullConfig.isChemicalStorageAvailable()) {
            add(output, ModItems.GAS_UPGRADE.get());
        }
        add(output, ModItems.ENDER_UPGRADE.get());
        add(output, ModItems.DEEP_NULL_DOCK.get());
        add(output, ModItems.NULL_WORKBENCH.get());
    }

    private static void add(List<ItemStack> output, ItemLike item) {
        output.add(new ItemStack(item));
    }
}
