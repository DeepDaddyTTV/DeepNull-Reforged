package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullPanelItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;
import java.util.function.Supplier;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DeepNullReforged.MODID);

    public static final DeferredItem<Item> REDSTONE_DEEP_NULL = registerDeepNull(DeepNullTier.REDSTONE);
    public static final DeferredItem<Item> LAPIS_DEEP_NULL = registerDeepNull(DeepNullTier.LAPIS);
    public static final DeferredItem<Item> IRON_DEEP_NULL = registerDeepNull(DeepNullTier.IRON);
    public static final DeferredItem<Item> GOLD_DEEP_NULL = registerDeepNull(DeepNullTier.GOLD);
    public static final DeferredItem<Item> DIAMOND_DEEP_NULL = registerDeepNull(DeepNullTier.DIAMOND);
    public static final DeferredItem<Item> EMERALD_DEEP_NULL = registerDeepNull(DeepNullTier.EMERALD);
    public static final DeferredItem<Item> CREATIVE_DEEP_NULL = registerDeepNull(DeepNullTier.CREATIVE);

    public static final DeferredItem<Item> REDSTONE_DAMP_NULL = registerDampNull(DeepNullTier.REDSTONE);
    public static final DeferredItem<Item> LAPIS_DAMP_NULL = registerDampNull(DeepNullTier.LAPIS);
    public static final DeferredItem<Item> IRON_DAMP_NULL = registerDampNull(DeepNullTier.IRON);
    public static final DeferredItem<Item> GOLD_DAMP_NULL = registerDampNull(DeepNullTier.GOLD);
    public static final DeferredItem<Item> DIAMOND_DAMP_NULL = registerDampNull(DeepNullTier.DIAMOND);
    public static final DeferredItem<Item> EMERALD_DAMP_NULL = registerDampNull(DeepNullTier.EMERALD);
    public static final DeferredItem<Item> CREATIVE_DAMP_NULL = registerDampNull(DeepNullTier.CREATIVE);

    public static final DeferredItem<Item> REDSTONE_PANEL = registerPanel(DeepNullTier.REDSTONE);
    public static final DeferredItem<Item> LAPIS_PANEL = registerPanel(DeepNullTier.LAPIS);
    public static final DeferredItem<Item> IRON_PANEL = registerPanel(DeepNullTier.IRON);
    public static final DeferredItem<Item> GOLD_PANEL = registerPanel(DeepNullTier.GOLD);
    public static final DeferredItem<Item> DIAMOND_PANEL = registerPanel(DeepNullTier.DIAMOND);
    public static final DeferredItem<Item> EMERALD_PANEL = registerPanel(DeepNullTier.EMERALD);

    public static final DeferredItem<Item> FILTER = registerItem("filter", Item::new);
    public static final DeferredItem<Item> UPGRADE_CORE = registerItem("upgrade_core", Item::new);
    public static final DeferredItem<Item> ENDER_UPGRADE_CORE = registerItem("ender_upgrade_core", Item::new);
    public static final DeferredItem<Item> SYNCHRONIZER = registerItem("synchronizer", SynchronizerItem::new);
    public static final DeferredItem<Item> FILTER_UPGRADE = registerUpgrade(DeepNullUpgradeType.FILTER);
    public static final DeferredItem<Item> FLUID_UPGRADE = registerUpgrade(DeepNullUpgradeType.FLUID);
    public static final DeferredItem<Item> ENERGY_UPGRADE = registerUpgrade(DeepNullUpgradeType.ENERGY);
    public static final DeferredItem<Item> DEEP_ENERGY_UPGRADE = registerUpgrade(DeepNullUpgradeType.DEEP_ENERGY);
    public static final DeferredItem<Item> AUTO_FEEDING_UPGRADE = registerUpgrade(DeepNullUpgradeType.AUTO_FEEDING);
    public static final DeferredItem<Item> AUTO_SMELTING_UPGRADE = registerUpgrade(DeepNullUpgradeType.AUTO_SMELTING);
    public static final DeferredItem<Item> BASIC_COMPRESSION_UPGRADE = registerUpgrade(DeepNullUpgradeType.BASIC_COMPRESSION);
    public static final DeferredItem<Item> ADVANCED_COMPRESSION_UPGRADE = registerUpgrade(DeepNullUpgradeType.ADVANCED_COMPRESSION);
    public static final DeferredItem<Item> STONEWORKS_UPGRADE = registerUpgrade(DeepNullUpgradeType.STONEWORKS);
    public static final DeferredItem<Item> STONE_GENERATOR_UPGRADE = registerUpgrade(DeepNullUpgradeType.STONE_GENERATOR);
    public static final DeferredItem<Item> OBSIDIAN_GENERATOR_UPGRADE = registerUpgrade(DeepNullUpgradeType.OBSIDIAN_GENERATOR);
    public static final DeferredItem<Item> SPONGE_UPGRADE = registerUpgrade(DeepNullUpgradeType.SPONGE);
    public static final DeferredItem<Item> GAS_UPGRADE = registerUpgrade(DeepNullUpgradeType.GAS);
    public static final DeferredItem<Item> ENDER_UPGRADE = registerUpgrade(DeepNullUpgradeType.ENDER);
    public static final DeferredItem<Item> FUZZY_UPGRADE = registerUpgrade(DeepNullUpgradeType.FUZZY);
    public static final DeferredItem<Item> UNLIMITED_WATER_UPGRADE = registerUpgrade(DeepNullUpgradeType.UNLIMITED_WATER);
    public static final DeferredItem<Item> UNLIMITED_LAVA_UPGRADE = registerUpgrade(DeepNullUpgradeType.UNLIMITED_LAVA);
    public static final DeferredItem<Item> BALLOON_UPGRADE = registerUpgrade(DeepNullUpgradeType.BALLOON);

    public static final DeferredItem<Item> DEEP_NULL_DOCK = registerBlockItem("deepnull_dock", ModBlocks.DEEP_NULL_DOCK);
    public static final DeferredItem<Item> NULL_WORKBENCH = registerBlockItem("null_workbench", ModBlocks.NULL_WORKBENCH);
    public static final DeferredItem<Item> NULL_CONTROLLER = registerBlockItem("null_controller", ModBlocks.NULL_CONTROLLER);
    public static final java.util.List<DeferredItem<Item>> CONTROLLER_RANGE_UPGRADES = java.util.stream.IntStream
            .range(0, dev.deepdaddyttv.deepnullreforged.controller.ControllerUpgradeItem.RANGE_TIERS.length)
            .mapToObj(tier -> registerItem("controller_range_upgrade_" + dev.deepdaddyttv.deepnullreforged.controller.ControllerUpgradeItem.RANGE_TIERS[tier],
                    properties -> new dev.deepdaddyttv.deepnullreforged.controller.ControllerUpgradeItem(tier, properties)))
            .toList();
    public static final DeferredItem<Item> CONTROLLER_ENDER_UPGRADE = registerItem("controller_ender_upgrade",
            properties -> new dev.deepdaddyttv.deepnullreforged.controller.ControllerUpgradeItem(-1, properties));

    private ModItems() {
    }

    private static DeferredItem<Item> registerItem(String name, Function<Item.Properties, ? extends Item> factory) {
        return ITEMS.register(name, () -> factory.apply(itemProperties(name)));
    }

    private static DeferredItem<Item> registerDeepNull(DeepNullTier tier) {
        return registerItem(tier.deepNullId(), properties -> new DeepNullItem(tier, properties));
    }

    private static DeferredItem<Item> registerDampNull(DeepNullTier tier) {
        return registerItem(tier.dampNullId(), properties -> new DampNullItem(tier, properties));
    }

    private static DeferredItem<Item> registerPanel(DeepNullTier tier) {
        return registerItem(tier.panelId(), properties -> new DeepNullPanelItem(tier, properties));
    }

    private static DeferredItem<Item> registerUpgrade(DeepNullUpgradeType type) {
        if (type == DeepNullUpgradeType.ENDER) {
            return registerItem(type.itemId(), EnderUpgradeItem::new);
        }
        return registerItem(type.itemId(), properties -> new DeepNullUpgradeItem(type, properties));
    }

    private static DeferredItem<Item> registerBlockItem(String name, Supplier<? extends Block> block) {
        return registerItem(name, properties -> new BlockItem(block.get(), properties.useBlockDescriptionPrefix()));
    }

    private static Item.Properties itemProperties(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(DeepNullReforged.MODID, name)));
    }
}
