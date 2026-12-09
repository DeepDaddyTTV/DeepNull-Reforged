package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullUpgradeMenu;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.tool.attribute.v1.FabricToolTags;
import net.minecraft.world.level.material.MaterialColor;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import dev.deepdaddyttv.deepnullreforged.platform.DeferredRegister;
import dev.deepdaddyttv.deepnullreforged.platform.RegistryObject;
import net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry;
import net.minecraft.core.Registry;

import java.util.LinkedHashMap;
import java.util.Map;
import dev.deepdaddyttv.deepnullreforged.recipe.DampNullUpgradeRecipe;
import dev.deepdaddyttv.deepnullreforged.recipe.DeepNullUpgradeRecipe;
import dev.deepdaddyttv.deepnullreforged.recipe.SynchronizerClearRecipe;
import net.minecraft.world.item.crafting.SimpleRecipeSerializer;

public final class ModContent {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registry.BLOCK, DeepNullReforged.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registry.ITEM, DeepNullReforged.MODID);
    public static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister.create(Registry.BLOCK_ENTITY_TYPE, DeepNullReforged.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registry.RECIPE_SERIALIZER, DeepNullReforged.MODID);

    public static final RegistryObject<DeepNullDockBlock> DEEP_NULL_DOCK = BLOCKS.register("deepnull_dock",
            () -> new DeepNullDockBlock(BlockBehaviour.Properties.of(Material.METAL).strength(2.0F, 60.0F).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Block> NULL_WORKBENCH = BLOCKS.register("null_workbench",
            () -> new NullWorkbenchBlock(FabricBlockSettings.of(Material.METAL, MaterialColor.WOOD).strength(5.0F, 6.0F)
                    .requiresTool().breakByTool(FabricToolTags.PICKAXES).noOcclusion()));

    @SuppressWarnings("unchecked")
    public static final RegistryObject<Item>[] DEEP_NULLS = new RegistryObject[7];
    @SuppressWarnings("unchecked")
    public static final RegistryObject<Item>[] DAMP_NULLS = new RegistryObject[7];
    @SuppressWarnings("unchecked")
    public static final RegistryObject<Item>[] PANELS = new RegistryObject[6];
    public static final Map<String, RegistryObject<Item>> UPGRADES = new LinkedHashMap<String, RegistryObject<Item>>();

    public static final RegistryObject<Item> FILTER;
    public static final RegistryObject<Item> UPGRADE_CORE;
    public static final RegistryObject<Item> ENDER_UPGRADE_CORE;
    public static final RegistryObject<Item> SYNCHRONIZER;
    public static final RegistryObject<Item> DEEP_NULL_DOCK_ITEM;
    public static final RegistryObject<Item> NULL_WORKBENCH_ITEM;

    public static final RegistryObject<BlockEntityType<DeepNullDockBlockEntity>> DEEP_NULL_DOCK_TILE;
    public static final RegistryObject<MenuType<DeepNullMenu>> DEEP_NULL_MENU;
    public static final RegistryObject<BlockEntityType<NullWorkbenchBlockEntity>> NULL_WORKBENCH_TILE;
    public static final RegistryObject<MenuType<NullWorkbenchMenu>> NULL_WORKBENCH_MENU;
    public static final RegistryObject<MenuType<DeepNullUpgradeMenu>> DEEP_NULL_UPGRADE_MENU;
    public static final RegistryObject<RecipeSerializer<?>> DEEP_NULL_UPGRADE_RECIPE;
    public static final RegistryObject<MenuType<dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu>> DAMP_NULL_MENU;
    public static final RegistryObject<MenuType<dev.deepdaddyttv.deepnullreforged.menu.DeepNullFilterMenu>> DEEP_NULL_FILTER_MENU;
    public static final RegistryObject<RecipeSerializer<?>> DAMP_NULL_UPGRADE_RECIPE;
    public static final RegistryObject<RecipeSerializer<?>> SYNCHRONIZER_CLEAR_RECIPE;

    static {
        for (final DeepNullTier tier : DeepNullTier.values()) {
            DEEP_NULLS[tier.id()] = ITEMS.register(tier.deepNullId(),
                    () -> new DeepNullItem(tier, itemProperties().stacksTo(1)));
            DAMP_NULLS[tier.id()] = ITEMS.register(tier.dampNullId(),
                    () -> new DampNullItem(tier, itemProperties().stacksTo(1)));
            if (tier.id() < 6) {
                PANELS[tier.id()] = ITEMS.register(tier.panelId(), () -> new Item(itemProperties()));
            }
        }

        FILTER = ITEMS.register("filter", () -> new Item(itemProperties()));
        UPGRADE_CORE = ITEMS.register("upgrade_core", () -> new Item(itemProperties()));
        ENDER_UPGRADE_CORE = ITEMS.register("ender_upgrade_core", () -> new Item(itemProperties()));
        SYNCHRONIZER = ITEMS.register("synchronizer", () -> new SynchronizerItem(itemProperties()));

        registerUpgrade("filter_upgrade");
        registerUpgrade("fluid_upgrade");
        registerUpgrade("energy_upgrade");
        registerUpgrade("deep_energy_upgrade");
        registerUpgrade("auto_feeding_upgrade");
        registerUpgrade("auto_smelting_upgrade");
        registerUpgrade("basic_compression_upgrade");
        registerUpgrade("advanced_compression_upgrade");
        registerUpgrade("stoneworks_upgrade");
        registerUpgrade("stone_generator_upgrade");
        registerUpgrade("obsidian_generator_upgrade");
        registerUpgrade("sponge_upgrade");
        registerUpgrade("gas_upgrade");
        registerUpgrade("ender_upgrade");

        DEEP_NULL_DOCK_ITEM = ITEMS.register("deepnull_dock", () -> new BlockItem(DEEP_NULL_DOCK.get(), itemProperties()));
        NULL_WORKBENCH_ITEM = ITEMS.register("null_workbench", () -> new BlockItem(NULL_WORKBENCH.get(), itemProperties()));

        DEEP_NULL_DOCK_TILE = TILES.register("deepnull_dock",
                () -> BlockEntityType.Builder.of(DeepNullDockBlockEntity::new, DEEP_NULL_DOCK.get()).build(null));
        NULL_WORKBENCH_TILE = TILES.register("null_workbench",
                () -> BlockEntityType.Builder.of(NullWorkbenchBlockEntity::new, NULL_WORKBENCH.get()).build(null));
        NULL_WORKBENCH_MENU = RegistryObject.of(DeepNullReforged.id("null_workbench"),
                ScreenHandlerRegistry.registerExtended(DeepNullReforged.id("null_workbench"), NullWorkbenchMenu::fromNetwork));
        DEEP_NULL_MENU = RegistryObject.of(DeepNullReforged.id("deep_null"),
                ScreenHandlerRegistry.registerExtended(DeepNullReforged.id("deep_null"), DeepNullMenu::fromNetwork));
        DEEP_NULL_UPGRADE_MENU = RegistryObject.of(DeepNullReforged.id("deep_null_upgrades"),
                ScreenHandlerRegistry.registerExtended(DeepNullReforged.id("deep_null_upgrades"), DeepNullUpgradeMenu::fromNetwork));
        DAMP_NULL_MENU = RegistryObject.of(DeepNullReforged.id("damp_null"),
                ScreenHandlerRegistry.registerExtended(DeepNullReforged.id("damp_null"), dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu::fromNetwork));
        DEEP_NULL_FILTER_MENU = RegistryObject.of(DeepNullReforged.id("deep_null_filter"),
                ScreenHandlerRegistry.registerExtended(DeepNullReforged.id("deep_null_filter"), dev.deepdaddyttv.deepnullreforged.menu.DeepNullFilterMenu::fromNetwork));
        DEEP_NULL_UPGRADE_RECIPE = RECIPES.register("deepnull_upgrade",
                () -> new SimpleRecipeSerializer<DeepNullUpgradeRecipe>(DeepNullUpgradeRecipe::new));
        DAMP_NULL_UPGRADE_RECIPE = RECIPES.register("dampnull_upgrade",
                () -> new SimpleRecipeSerializer<DampNullUpgradeRecipe>(DampNullUpgradeRecipe::new));
        SYNCHRONIZER_CLEAR_RECIPE = RECIPES.register("synchronizer_clear",
                () -> new SimpleRecipeSerializer<SynchronizerClearRecipe>(SynchronizerClearRecipe::new));
    }

    private ModContent() {
    }

    private static Item.Properties itemProperties() {
        return new Item.Properties().tab(DeepNullReforged.TAB);
    }

    private static void registerUpgrade(final String id) {
        if ("ender_upgrade".equals(id)) {
            UPGRADES.put(id, ITEMS.register(id, () -> new dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem(itemProperties().stacksTo(1))));
            return;
        }
        UPGRADES.put(id, ITEMS.register(id, () -> new DeepNullUpgradeItem(id, itemProperties().stacksTo(1))));
    }

    /** Loading this class registers everything above. */
    public static void register() {
    }
}
