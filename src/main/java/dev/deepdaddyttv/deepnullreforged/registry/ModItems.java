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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, DeepNullReforged.MODID);

    public static final RegistryObject<Item> REDSTONE_DEEP_NULL = registerDeepNull(DeepNullTier.REDSTONE);
    public static final RegistryObject<Item> LAPIS_DEEP_NULL = registerDeepNull(DeepNullTier.LAPIS);
    public static final RegistryObject<Item> IRON_DEEP_NULL = registerDeepNull(DeepNullTier.IRON);
    public static final RegistryObject<Item> GOLD_DEEP_NULL = registerDeepNull(DeepNullTier.GOLD);
    public static final RegistryObject<Item> DIAMOND_DEEP_NULL = registerDeepNull(DeepNullTier.DIAMOND);
    public static final RegistryObject<Item> EMERALD_DEEP_NULL = registerDeepNull(DeepNullTier.EMERALD);
    public static final RegistryObject<Item> CREATIVE_DEEP_NULL = registerDeepNull(DeepNullTier.CREATIVE);

    public static final RegistryObject<Item> REDSTONE_DAMP_NULL = registerDampNull(DeepNullTier.REDSTONE);
    public static final RegistryObject<Item> LAPIS_DAMP_NULL = registerDampNull(DeepNullTier.LAPIS);
    public static final RegistryObject<Item> IRON_DAMP_NULL = registerDampNull(DeepNullTier.IRON);
    public static final RegistryObject<Item> GOLD_DAMP_NULL = registerDampNull(DeepNullTier.GOLD);
    public static final RegistryObject<Item> DIAMOND_DAMP_NULL = registerDampNull(DeepNullTier.DIAMOND);
    public static final RegistryObject<Item> EMERALD_DAMP_NULL = registerDampNull(DeepNullTier.EMERALD);
    public static final RegistryObject<Item> CREATIVE_DAMP_NULL = registerDampNull(DeepNullTier.CREATIVE);

    public static final RegistryObject<Item> REDSTONE_PANEL = registerPanel(DeepNullTier.REDSTONE);
    public static final RegistryObject<Item> LAPIS_PANEL = registerPanel(DeepNullTier.LAPIS);
    public static final RegistryObject<Item> IRON_PANEL = registerPanel(DeepNullTier.IRON);
    public static final RegistryObject<Item> GOLD_PANEL = registerPanel(DeepNullTier.GOLD);
    public static final RegistryObject<Item> DIAMOND_PANEL = registerPanel(DeepNullTier.DIAMOND);
    public static final RegistryObject<Item> EMERALD_PANEL = registerPanel(DeepNullTier.EMERALD);

    public static final RegistryObject<Item> FILTER = ITEMS.register("filter", () -> new Item(props()));
    public static final RegistryObject<Item> UPGRADE_CORE = ITEMS.register("upgrade_core", () -> new Item(props()));
    public static final RegistryObject<Item> ENDER_UPGRADE_CORE = ITEMS.register("ender_upgrade_core", () -> new Item(props()));
    public static final RegistryObject<Item> SYNCHRONIZER = ITEMS.register("synchronizer", () -> new SynchronizerItem(props()));
    public static final RegistryObject<Item> FILTER_UPGRADE = registerUpgrade(DeepNullUpgradeType.FILTER);
    public static final RegistryObject<Item> FLUID_UPGRADE = registerUpgrade(DeepNullUpgradeType.FLUID);
    public static final RegistryObject<Item> ENERGY_UPGRADE = registerUpgrade(DeepNullUpgradeType.ENERGY);
    public static final RegistryObject<Item> DEEP_ENERGY_UPGRADE = registerUpgrade(DeepNullUpgradeType.DEEP_ENERGY);
    public static final RegistryObject<Item> AUTO_FEEDING_UPGRADE = registerUpgrade(DeepNullUpgradeType.AUTO_FEEDING);
    public static final RegistryObject<Item> AUTO_SMELTING_UPGRADE = registerUpgrade(DeepNullUpgradeType.AUTO_SMELTING);
    public static final RegistryObject<Item> BASIC_COMPRESSION_UPGRADE = registerUpgrade(DeepNullUpgradeType.BASIC_COMPRESSION);
    public static final RegistryObject<Item> ADVANCED_COMPRESSION_UPGRADE = registerUpgrade(DeepNullUpgradeType.ADVANCED_COMPRESSION);
    public static final RegistryObject<Item> STONEWORKS_UPGRADE = registerUpgrade(DeepNullUpgradeType.STONEWORKS);
    public static final RegistryObject<Item> STONE_GENERATOR_UPGRADE = registerUpgrade(DeepNullUpgradeType.STONE_GENERATOR);
    public static final RegistryObject<Item> OBSIDIAN_GENERATOR_UPGRADE = registerUpgrade(DeepNullUpgradeType.OBSIDIAN_GENERATOR);
    public static final RegistryObject<Item> SPONGE_UPGRADE = registerUpgrade(DeepNullUpgradeType.SPONGE);
    public static final RegistryObject<Item> GAS_UPGRADE = registerUpgrade(DeepNullUpgradeType.GAS);
    public static final RegistryObject<Item> ENDER_UPGRADE = registerUpgrade(DeepNullUpgradeType.ENDER);

    public static final RegistryObject<Item> DEEP_NULL_DOCK = ITEMS.register("deepnull_dock", () -> new BlockItem(ModBlocks.DEEP_NULL_DOCK.get(), props()));
    public static final RegistryObject<Item> NULL_WORKBENCH = ITEMS.register("null_workbench", () -> new BlockItem(ModBlocks.NULL_WORKBENCH.get(), props()));

    private ModItems() {
    }

    private static Item.Properties props() {
        return new Item.Properties().tab(ModCreativeTabs.DEEP_NULL_TAB);
    }

    private static RegistryObject<Item> registerDeepNull(DeepNullTier tier) {
        return ITEMS.register(tier.deepNullId(), () -> new DeepNullItem(tier, props()));
    }

    private static RegistryObject<Item> registerDampNull(DeepNullTier tier) {
        return ITEMS.register(tier.dampNullId(), () -> new DampNullItem(tier, props()));
    }

    private static RegistryObject<Item> registerPanel(DeepNullTier tier) {
        return ITEMS.register(tier.panelId(), () -> new DeepNullPanelItem(tier, props()));
    }

    private static RegistryObject<Item> registerUpgrade(DeepNullUpgradeType type) {
        if (type == DeepNullUpgradeType.GAS && !net.minecraftforge.fml.ModList.get().isLoaded("mekanism")) {
            return ITEMS.register(type.itemId(), () -> new DeepNullUpgradeItem(type, new Item.Properties()));
        }
        if (type == DeepNullUpgradeType.ENDER) {
            return ITEMS.register(type.itemId(), () -> new EnderUpgradeItem(props()));
        }
        return ITEMS.register(type.itemId(), () -> new DeepNullUpgradeItem(type, props()));
    }
}
