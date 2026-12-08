package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

public final class ModCreativeTabs {
    public static final CreativeModeTab DEEP_NULL_TAB = new CreativeModeTab(DeepNullReforged.MODID) {
        @Override
        public ItemStack makeIcon() {
            return ModItems.REDSTONE_DEEP_NULL.get().getDefaultInstance();
        }

        @Override
        public void fillItemList(NonNullList<ItemStack> output) {
            fill(output);
        }
    };

    private ModCreativeTabs() {
    }

    private static void fill(NonNullList<ItemStack> output) {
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
        if (ModList.get().isLoaded("mekanism")) {
            add(output, ModItems.GAS_UPGRADE.get());
        }
        add(output, ModItems.ENDER_UPGRADE.get());
        add(output, ModItems.DEEP_NULL_DOCK.get());
        add(output, ModItems.NULL_WORKBENCH.get());
    }

    private static void add(NonNullList<ItemStack> output, Item item) {
        item.fillItemCategory(DEEP_NULL_TAB, output);
    }
}
