package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import dev.deepdaddyttv.deepnullreforged.compat.registries.DeferredHolder;
import dev.deepdaddyttv.deepnullreforged.compat.registries.DeferredRegister;

import java.util.function.Consumer;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DeepNullReforged.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> DEEP_NULL_TAB = CREATIVE_MODE_TABS.register(DeepNullReforged.MODID, () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
            .title(Component.translatable("itemGroup." + DeepNullReforged.MODID))
            .icon(() -> ModItems.REDSTONE_DEEP_NULL.get().getDefaultInstance())
            .displayItems((parameters, tab) -> {
                Consumer<Item> output = item -> {
                    if (!DisabledItems.isDisabled(item)) {
                        tab.accept(item);
                    }
                };
                output.accept(ModItems.REDSTONE_DEEP_NULL.get());
                output.accept(ModItems.LAPIS_DEEP_NULL.get());
                output.accept(ModItems.IRON_DEEP_NULL.get());
                output.accept(ModItems.GOLD_DEEP_NULL.get());
                output.accept(ModItems.DIAMOND_DEEP_NULL.get());
                output.accept(ModItems.EMERALD_DEEP_NULL.get());
                output.accept(ModItems.CREATIVE_DEEP_NULL.get());
                output.accept(ModItems.REDSTONE_DAMP_NULL.get());
                output.accept(ModItems.LAPIS_DAMP_NULL.get());
                output.accept(ModItems.IRON_DAMP_NULL.get());
                output.accept(ModItems.GOLD_DAMP_NULL.get());
                output.accept(ModItems.DIAMOND_DAMP_NULL.get());
                output.accept(ModItems.EMERALD_DAMP_NULL.get());
                output.accept(ModItems.CREATIVE_DAMP_NULL.get());
                output.accept(ModItems.REDSTONE_PANEL.get());
                output.accept(ModItems.LAPIS_PANEL.get());
                output.accept(ModItems.IRON_PANEL.get());
                output.accept(ModItems.GOLD_PANEL.get());
                output.accept(ModItems.DIAMOND_PANEL.get());
                output.accept(ModItems.EMERALD_PANEL.get());
                output.accept(ModItems.FILTER.get());
                output.accept(ModItems.UPGRADE_CORE.get());
                output.accept(ModItems.ENDER_UPGRADE_CORE.get());
                output.accept(ModItems.SYNCHRONIZER.get());
                output.accept(ModItems.FILTER_UPGRADE.get());
                output.accept(ModItems.FLUID_UPGRADE.get());
                output.accept(ModItems.ENERGY_UPGRADE.get());
                output.accept(ModItems.DEEP_ENERGY_UPGRADE.get());
                output.accept(ModItems.AUTO_FEEDING_UPGRADE.get());
                output.accept(ModItems.AUTO_SMELTING_UPGRADE.get());
                output.accept(ModItems.BASIC_COMPRESSION_UPGRADE.get());
                output.accept(ModItems.ADVANCED_COMPRESSION_UPGRADE.get());
                output.accept(ModItems.STONEWORKS_UPGRADE.get());
                output.accept(ModItems.STONE_GENERATOR_UPGRADE.get());
                output.accept(ModItems.OBSIDIAN_GENERATOR_UPGRADE.get());
                output.accept(ModItems.SPONGE_UPGRADE.get());
                if (DeepNullConfig.isChemicalStorageAvailable()) {
                    output.accept(ModItems.GAS_UPGRADE.get());
                }
                output.accept(ModItems.ENDER_UPGRADE.get());
                output.accept(ModItems.FUZZY_UPGRADE.get());
                output.accept(ModItems.UNLIMITED_WATER_UPGRADE.get());
                output.accept(ModItems.UNLIMITED_LAVA_UPGRADE.get());
                output.accept(ModItems.BALLOON_UPGRADE.get());
                output.accept(ModItems.DEEP_NULL_DOCK.get());
                output.accept(ModItems.NULL_WORKBENCH.get());
                output.accept(ModItems.NULL_CONTROLLER.get());
                ModItems.CONTROLLER_RANGE_UPGRADES.forEach(upgrade -> output.accept(upgrade.get()));
                output.accept(ModItems.CONTROLLER_ENDER_UPGRADE.get());
            })
            .build());

    private ModCreativeTabs() {
    }

    public static void register() {
        CREATIVE_MODE_TABS.register();
    }
}
