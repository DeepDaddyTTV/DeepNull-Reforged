package dev.deepdaddyttv.deepnullreforged;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.toml.TomlFormat;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import dev.deepdaddyttv.deepnullreforged.compat.fml.ModList;
import net.minecraftforge.common.ForgeConfigSpec;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.nio.file.Files;
import java.nio.file.Path;

public final class DeepNullConfig {
    private static final int TIER_COUNT = DeepNullTier.values().length;

    private static final ForgeConfigSpec.Builder CLIENT_BUILDER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.Builder COMMON_BUILDER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.Builder SERVER_BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec CLIENT_SPEC;
    private static final ForgeConfigSpec.EnumValue<UiTheme> CLIENT_UI_THEME;
    private static final ForgeConfigSpec.ConfigValue<String> CLIENT_SHORTCUT_RAIL_POSITION;
    private static volatile boolean legacyThemeMigrationPending;
    private static volatile UiTheme clientUiTheme = UiTheme.REIMAGINED;
    private static volatile String clientShortcutRailPosition = "top";
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec SERVER_SPEC;

    private static final int[] DEFAULT_ITEM_CAPACITY_BY_TIER = {
            256, 1024, 4096, 8192, 16384, Integer.MAX_VALUE, Integer.MAX_VALUE
    };
    private static final int[] LEGACY_DEFAULT_ITEM_CAPACITY_BY_TIER = {
            128, 512, 1152, 2048, 3200, Integer.MAX_VALUE, Integer.MAX_VALUE
    };
    private static final int[] DEFAULT_FLUID_CAPACITY_BY_TIER = {
            16_000, 32_000, 64_000, 128_000, 256_000, 512_000, Integer.MAX_VALUE
    };
    private static final int[] LEGACY_DEFAULT_FLUID_CAPACITY_BY_TIER = {
            8_000, 16_000, 32_000, 64_000, 128_000, 256_000, Integer.MAX_VALUE
    };
    private static final int[] DEFAULT_ENERGY_CAPACITY_BY_TIER = {
            0, 0, 0, 0, 100_000, 1_000_000, Integer.MAX_VALUE
    };
    private static final int[] DEFAULT_DEEP_ENERGY_CAPACITY_BY_TIER = {
            0, 0, 0, 0, 100_000, 25_000_000, Integer.MAX_VALUE
    };
    private static final int[] DEFAULT_ENERGY_TRANSFER_BY_TIER = {
            0, 0, 0, 0, 2_000, 20_000, Integer.MAX_VALUE
    };
    private static final int[] DEFAULT_DEEP_ENERGY_TRANSFER_BY_TIER = {
            0, 0, 0, 0, 2_000, 100_000, Integer.MAX_VALUE
    };
    private static final int[] DEFAULT_DAMPNULL_TANK_COUNT_BY_TIER = {
            9, 9, 9, 18, 18, 18, 18
    };
    private static final int[] DEFAULT_STONE_GENERATION_RATE_BY_TIER = {
            1, 2, 3, 4, 5, 10, 10
    };
    private static final int[] DEFAULT_SPONGE_ABSORB_LIMIT_BY_TIER = {
            8, 10, 12, 16, 32, 32, 32
    };
    private static final int[] DEFAULT_SPONGE_RANGE_WIDTH_BY_TIER = {
            6, 8, 8, 10, 12, 16, 16
    };
    private static final int[] DEFAULT_SPONGE_RANGE_HEIGHT_BY_TIER = {
            4, 6, 6, 8, 10, 12, 12
    };

    private static final ForgeConfigSpec.BooleanValue CLIENT_SHOW_HUD;
    private static final ForgeConfigSpec.IntValue CLIENT_HUD_OFFSET_X;
    private static final ForgeConfigSpec.IntValue CLIENT_HUD_OFFSET_Y;
    private static final ForgeConfigSpec.DoubleValue CLIENT_HUD_BACKGROUND_OPACITY;
    private static final ForgeConfigSpec.IntValue CLIENT_HUD_DISPLAY_MS;
    private static final ForgeConfigSpec.BooleanValue CLIENT_ENABLE_SHIFT_SCROLL_SELECTION;
    private static final ForgeConfigSpec.BooleanValue CLIENT_ENABLE_UPDATE_CHECKER;
    private static final ForgeConfigSpec.BooleanValue CLIENT_SHOW_GUIDEME_HINT;
    private static final ForgeConfigSpec.BooleanValue CLIENT_INVERT_DAMPNULL_INTERACTION;
    private static final ForgeConfigSpec.BooleanValue CLIENT_ANIMATE_DOCKED_NULLS;
    private static final ForgeConfigSpec.BooleanValue CLIENT_SHOW_FULL_DEEPNULL_COUNTS;

    private static final ForgeConfigSpec.BooleanValue COMMON_DEFAULT_TRANSFER_LOCKED;
    private static final ForgeConfigSpec.BooleanValue COMMON_DEFAULT_AUTO_PICKUP_ENABLED;
    private static final ForgeConfigSpec.BooleanValue COMMON_DEFAULT_AUTO_FEEDING_ENABLED;
    private static final ForgeConfigSpec.BooleanValue COMMON_DEFAULT_AUTO_SMELTING_ENABLED;
    private static final ForgeConfigSpec.IntValue COMMON_DEFAULT_STONEWORKS_AMOUNT;
    private static final ForgeConfigSpec.BooleanValue COMMON_ENABLE_CRAFTINGTWEAKS_RETURN_INTEGRATION;
    private static final ForgeConfigSpec.BooleanValue COMMON_ENABLE_JEI_CRAFTING_TRANSFER;
    private static final ForgeConfigSpec.BooleanValue COMMON_REPLACE_BLOCKS_WITH_LEGACY;

    private static final ForgeConfigSpec.BooleanValue SERVER_DISABLE_TAG_MATCHING;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> SERVER_TAG_BLACKLIST;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> SERVER_TAG_WHITELIST;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> SERVER_DISABLED_ITEMS;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_AUTO_PICKUP;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_AUTO_FEEDING;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_AUTO_SMELTING;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_COMPRESSION;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_STONEWORKS;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_STONE_GENERATOR;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_OBSIDIAN_GENERATOR;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_SPONGE_UPGRADE;
    private static final ForgeConfigSpec.BooleanValue SERVER_VOID_FULL_ITEMS_ON_PICKUP;
    private static final ForgeConfigSpec.BooleanValue SERVER_VOID_FULL_FLUIDS_ON_SPONGE;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_CHEMICAL_STORAGE;
    private static final ForgeConfigSpec.IntValue SERVER_DOCK_GENERATOR_BUFFER_SIZE;
    private static final ForgeConfigSpec.BooleanValue SERVER_NETWORKED_STORAGE_COMPATIBILITY;
    private static final ForgeConfigSpec.BooleanValue SERVER_ALLOW_DAMPNULL_IN_RECIPES;
    private static final ForgeConfigSpec.BooleanValue SERVER_LOOT_IN_CHESTS;
    private static final ForgeConfigSpec.DoubleValue SERVER_LOOT_CHANCE_MULTIPLIER;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_RARE_NULL_CRAFTING;
    private static final ForgeConfigSpec.IntValue SERVER_CONTROLLER_BASE_RANGE;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_CONTROLLER_RANGE_BY_TIER;
    private static final ForgeConfigSpec.IntValue SERVER_CONTROLLER_MAX_RANGE;
    private static final ForgeConfigSpec.IntValue SERVER_CONTROLLER_MEMBER_CAP;
    private static final int[] DEFAULT_CONTROLLER_RANGE_BY_TIER = {16, 24, 32, 48, 64, 128};
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_ITEM_CAPACITY_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_FLUID_CAPACITY_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_ENERGY_CAPACITY_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_DEEP_ENERGY_CAPACITY_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_ENERGY_TRANSFER_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_DEEP_ENERGY_TRANSFER_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_DAMPNULL_TANK_COUNT_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_STONE_GENERATION_RATE_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_SPONGE_ABSORB_LIMIT_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_SPONGE_RANGE_WIDTH_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_SPONGE_RANGE_HEIGHT_BY_TIER;

    private static volatile @Nullable CommentedFileConfig clientConfigFile;
    private static volatile @Nullable CommentedFileConfig commonConfigFile;
    private static volatile @Nullable CommentedFileConfig serverConfigFile;

    private static volatile boolean clientShowHud = true;
    private static volatile int clientHudOffsetX;
    private static volatile int clientHudOffsetY;
    private static volatile float clientHudBackgroundOpacity = 0.82F;
    private static volatile int clientHudDisplayMs = 5_000;
    private static volatile boolean clientEnableShiftScrollSelection = true;
    private static volatile boolean clientEnableUpdateChecker = true;
    private static volatile boolean clientShowGuideMeHint = true;
    private static volatile boolean clientInvertDampNullInteraction;
    private static volatile boolean clientAnimateDockedNulls = true;
    private static volatile boolean clientShowFullDeepNullCounts;

    private static volatile boolean defaultTransferLocked;
    private static volatile boolean defaultAutoPickupEnabled = true;
    private static volatile boolean defaultAutoFeedingEnabled = true;
    private static volatile boolean defaultAutoSmeltingEnabled = true;
    private static volatile int defaultStoneworksAmount = 1;
    private static volatile boolean enableCraftingTweaksReturnIntegration = true;
    private static volatile boolean enableJeiCraftingTransfer = true;
    private static volatile boolean replaceBlocksWithLegacy = false;

    private static volatile boolean tagMatchingDisabled;
    private static volatile Set<Identifier> tagBlacklist = Set.of();
    private static volatile Set<Identifier> tagWhitelist = Set.of();
    private static volatile Set<Identifier> disabledItems = Set.of();
    private static volatile boolean serverEnableAutoPickup = true;
    private static volatile boolean serverEnableAutoFeeding = true;
    private static volatile boolean serverEnableAutoSmelting = true;
    private static volatile boolean serverEnableCompression = true;
    private static volatile boolean serverEnableStoneworks = true;
    private static volatile boolean serverEnableStoneGenerator = true;
    private static volatile boolean serverEnableObsidianGenerator = true;
    private static volatile boolean serverEnableSpongeUpgrade = true;
    private static volatile boolean serverVoidFullItemsOnPickup = true;
    private static volatile boolean serverVoidFullFluidsOnSponge = true;
    private static volatile boolean serverEnableChemicalStorage = true;
    private static volatile int dockGeneratorBufferSize = 64;
    private static volatile boolean networkedStorageCompatibility = true;
    private static volatile boolean allowDampNullInRecipes = true;
    private static volatile boolean lootInChests = true;
    private static volatile double lootChanceMultiplier = 1.0D;
    private static volatile boolean enableRareNullCrafting = false;
    private static volatile int controllerBaseRange = 8;
    private static volatile int[] controllerRangeByTier = DEFAULT_CONTROLLER_RANGE_BY_TIER.clone();
    private static volatile int controllerMaxRange = 128;
    private static volatile int controllerMemberCap = 64;
    private static volatile int[] itemCapacityByTier = DEFAULT_ITEM_CAPACITY_BY_TIER.clone();
    private static volatile int[] fluidCapacityByTier = DEFAULT_FLUID_CAPACITY_BY_TIER.clone();
    private static volatile int[] energyCapacityByTier = DEFAULT_ENERGY_CAPACITY_BY_TIER.clone();
    private static volatile int[] deepEnergyCapacityByTier = DEFAULT_DEEP_ENERGY_CAPACITY_BY_TIER.clone();
    private static volatile int[] energyTransferByTier = DEFAULT_ENERGY_TRANSFER_BY_TIER.clone();
    private static volatile int[] deepEnergyTransferByTier = DEFAULT_DEEP_ENERGY_TRANSFER_BY_TIER.clone();
    private static volatile int[] dampNullTankCountByTier = DEFAULT_DAMPNULL_TANK_COUNT_BY_TIER.clone();
    private static volatile int[] stoneGenerationRateByTier = DEFAULT_STONE_GENERATION_RATE_BY_TIER.clone();
    private static volatile int[] spongeAbsorbLimitByTier = DEFAULT_SPONGE_ABSORB_LIMIT_BY_TIER.clone();
    private static volatile int[] spongeRangeWidthByTier = DEFAULT_SPONGE_RANGE_WIDTH_BY_TIER.clone();
    private static volatile int[] spongeRangeHeightByTier = DEFAULT_SPONGE_RANGE_HEIGHT_BY_TIER.clone();

    static {
        CLIENT_BUILDER.push("hud");
        CLIENT_SHOW_HUD = CLIENT_BUILDER.comment("Show the DeepNull/DampNull HUD panel when selection changes.")
                .define("showHud", true);
        CLIENT_HUD_OFFSET_X = CLIENT_BUILDER.comment("Horizontal HUD offset in pixels.")
                .defineInRange("hudOffsetX", 0, -4000, 4000);
        CLIENT_HUD_OFFSET_Y = CLIENT_BUILDER.comment("Vertical HUD offset in pixels.")
                .defineInRange("hudOffsetY", 0, -4000, 4000);
        CLIENT_HUD_BACKGROUND_OPACITY = CLIENT_BUILDER.comment("HUD background opacity from 0.0 to 1.0.")
                .defineInRange("hudBackgroundOpacity", 0.82D, 0.0D, 1.0D);
        CLIENT_HUD_DISPLAY_MS = CLIENT_BUILDER.comment("How long the HUD stays visible after a selection change.")
                .defineInRange("hudDisplayMs", 5_000, 250, 60_000);
        CLIENT_BUILDER.pop();

        CLIENT_BUILDER.push("controls");
        CLIENT_ENABLE_SHIFT_SCROLL_SELECTION = CLIENT_BUILDER.comment("Allow Shift + Scroll Wheel to cycle the selected slot/tank.")
                .define("enableShiftScrollSelection", true);
        CLIENT_INVERT_DAMPNULL_INTERACTION = CLIENT_BUILDER.comment("Invert DampNull use behavior so right click opens the GUI and Shift + Right Click performs fluid placement/interaction.")
                .define("invertDampNullInteraction", false);
        CLIENT_BUILDER.pop();

        CLIENT_BUILDER.push("integration");
        CLIENT_ENABLE_UPDATE_CHECKER = CLIENT_BUILDER.comment("Enable the GitHub-backed update checker message that links to CurseForge.")
                .define("enableUpdateChecker", true);
        CLIENT_SHOW_GUIDEME_HINT = CLIENT_BUILDER.comment("Show a GuideME tooltip hint when GuideME is installed.")
                .define("showGuideMeHint", true);
        CLIENT_BUILDER.pop();

        CLIENT_BUILDER.push("visuals");
        CLIENT_ANIMATE_DOCKED_NULLS = CLIENT_BUILDER.comment("Animate docked DeepNulls and DampNulls while rendering on the dock.")
                .define("animateDockedNulls", true);
        CLIENT_SHOW_FULL_DEEPNULL_COUNTS = CLIENT_BUILDER.comment("Show full item counts on DeepNull slots and the HUD instead of compact 1.5K / 2M style numbers. Holding Shift in a DeepNull screen shows them either way.")
                .define("showFullDeepNullCounts", false);
        CLIENT_UI_THEME = CLIENT_BUILDER.comment(
                        "Look of the DeepNull screens: REIMAGINED, LEGACY, MODERN, VANILLA, VANILLA_DARK or VANILLA_EXTRA_DARK.",
                        "The theme button at the bottom of a DeepNull screen's side rail switches it in game.",
                        "New installs start on REIMAGINED. Installs updated from a version before themes start on LEGACY.")
                .defineEnum(UiTheme.CONFIG_KEY, UiTheme.REIMAGINED);
        CLIENT_SHORTCUT_RAIL_POSITION = CLIENT_BUILDER.comment(
                        "Where the shortcut key rail sits around DeepNull screens: top, left, right or gap.",
                        "The arrow button at the end of the rail moves it, and the choice is saved here.")
                .defineInList("shortcutRailPosition", "top", java.util.Arrays.asList("top", "left", "right", "gap"));
        CLIENT_BUILDER.pop();
        CLIENT_SPEC = CLIENT_BUILDER.build();

        COMMON_BUILDER.push("defaults");
        COMMON_DEFAULT_TRANSFER_LOCKED = COMMON_BUILDER.comment("Default transfer lock state for newly created nulls.")
                .define("defaultTransferLocked", false);
        COMMON_DEFAULT_AUTO_PICKUP_ENABLED = COMMON_BUILDER.comment("Default auto-pickup state for newly created DeepNulls.")
                .define("defaultAutoPickupEnabled", true);
        COMMON_DEFAULT_AUTO_FEEDING_ENABLED = COMMON_BUILDER.comment("Default auto-feeding state when the upgrade is installed.")
                .define("defaultAutoFeedingEnabled", true);
        COMMON_DEFAULT_AUTO_SMELTING_ENABLED = COMMON_BUILDER.comment("Default auto-smelting state when the upgrade is installed.")
                .define("defaultAutoSmeltingEnabled", true);
        COMMON_DEFAULT_STONEWORKS_AMOUNT = COMMON_BUILDER.comment("Default Stoneworks target item count for newly created DeepNulls.")
                .defineInRange("defaultStoneworksAmount", 1, 0, Integer.MAX_VALUE);
        COMMON_ENABLE_CRAFTINGTWEAKS_RETURN_INTEGRATION = COMMON_BUILDER.comment("Enable the Crafting Tweaks clear-grid integration that returns JEI-filled ingredients back into DeepNulls instead of normal player inventory.")
                .define("enableCraftingTweaksReturnIntegration", true);
        COMMON_ENABLE_JEI_CRAFTING_TRANSFER = COMMON_BUILDER.comment(
                        "Let JEI's recipe transfer button pull ingredients out of carried DeepNulls into the inventory and Crafting Table grids.",
                        "Set to false to leave crafting grids to JEI's own transfer, for example when it misbehaves with modded crafting tables.",
                        "Takes effect the next time you join a world. The Null Workbench keeps its own JEI transfer either way.")
                .define("enableJeiCraftingTransfer", true);
        COMMON_BUILDER.pop();

        COMMON_BUILDER.push("blocks");
        COMMON_REPLACE_BLOCKS_WITH_LEGACY = COMMON_BUILDER.comment(
                        "Use the original (pre-5.0.0) Dock and Null Workbench: their old models, shapes, placement and crafting recipes.",
                        "Set the same value on the server and every client. Takes effect after a restart.")
                .define("replaceBlocksWithLegacy", false);
        COMMON_BUILDER.pop();
        COMMON_SPEC = COMMON_BUILDER.build();

        SERVER_BUILDER.push("tagMatching");
        SERVER_DISABLE_TAG_MATCHING = SERVER_BUILDER
                .comment("Disable DeepNull tag-matching mode entirely.")
                .define("disableTagMatching", false);
        SERVER_TAG_BLACKLIST = SERVER_BUILDER
                .comment("Dictionary-style item tags that will not be allowed for tag matching unless explicitly whitelisted. Example: c:storage_blocks/coal")
                .defineListAllowEmpty("tagBlacklist", List.of(), DeepNullConfig::validateTagName);
        SERVER_TAG_WHITELIST = SERVER_BUILDER
                .comment("If non-empty, only these dictionary-style item tags will be allowed for tag matching. Example: c:ingots/copper")
                .defineListAllowEmpty("tagWhitelist", List.of(), DeepNullConfig::validateTagName);
        SERVER_BUILDER.pop();

        SERVER_BUILDER.push("items");
        SERVER_DISABLED_ITEMS = SERVER_BUILDER.comment(
                        "DeepNull items to turn off, for modpacks. Example: [\"unlimited_lava_upgrade\", \"deep_null_5\"]",
                        "A disabled item can't be crafted or found in chests, and JEI, REI and the creative tab don't show it.",
                        "A disabled upgrade can't be installed, and one that is already installed does nothing until it is allowed again.",
                        "Nulls and blocks that players already have keep working, so nothing stored in them is lost.",
                        "To change what an item costs instead, change its recipe with a data pack.")
                .defineListAllowEmpty("disabledItems", List.of(), DeepNullConfig::validateItemName);
        SERVER_BUILDER.pop();

        SERVER_BUILDER.push("features");
        SERVER_ENABLE_AUTO_PICKUP = SERVER_BUILDER.comment("Enable automatic pickup into matching DeepNulls.")
                .define("enableAutoPickup", true);
        SERVER_ENABLE_AUTO_FEEDING = SERVER_BUILDER.comment("Enable Auto-Feeding Upgrade behavior.")
                .define("enableAutoFeeding", true);
        SERVER_ENABLE_AUTO_SMELTING = SERVER_BUILDER.comment("Enable Auto-Smelting Upgrade behavior.")
                .define("enableAutoSmelting", true);
        SERVER_ENABLE_COMPRESSION = SERVER_BUILDER.comment("Enable Basic and Advanced Compression Upgrade behavior.")
                .define("enableCompression", true);
        SERVER_ENABLE_STONEWORKS = SERVER_BUILDER.comment("Enable Stoneworks Upgrade behavior.")
                .define("enableStoneworks", true);
        SERVER_ENABLE_STONE_GENERATOR = SERVER_BUILDER.comment("Enable DampNull Stone Generator behavior.")
                .define("enableStoneGenerator", true);
        SERVER_ENABLE_OBSIDIAN_GENERATOR = SERVER_BUILDER.comment("Enable DampNull Obsidian Generator behavior.")
                .define("enableObsidianGenerator", true);
        SERVER_ENABLE_SPONGE_UPGRADE = SERVER_BUILDER.comment("Enable DampNull Sponge Upgrade behavior.")
                .define("enableSpongeUpgrade", true);
        SERVER_VOID_FULL_ITEMS_ON_PICKUP = SERVER_BUILDER.comment("When auto-pickup hits an item that is already stored in a matching DeepNull slot and that matching storage is full, still absorb and void the overflow instead of rejecting it.")
                .define("voidFullItemsOnPickup", true);
        SERVER_VOID_FULL_FLUIDS_ON_SPONGE = SERVER_BUILDER.comment("When the Sponge Upgrade hits a matching tank that is already full, still absorb and void those matching source blocks.")
                .define("voidFullFluidsOnSponge", true);
        SERVER_ENABLE_CHEMICAL_STORAGE = SERVER_BUILDER.comment("Reserved for chemical storage. Has no effect on Fabric 26.4.")
                .define("enableChemicalStorage", true);
        SERVER_DOCK_GENERATOR_BUFFER_SIZE = SERVER_BUILDER.comment("Hidden dock generator buffer size used by DampNull generators.")
                .defineInRange("dockGeneratorBufferSize", 64, 1, 64);
        SERVER_NETWORKED_STORAGE_COMPATIBILITY = SERVER_BUILDER.comment(
                        "Networked storage compatibility.",
                        "When true, Refined Storage, hoppers and other automation see each docked slot as its stored amount",
                        "minus what the slot's extraction setting keeps, so 64 Cobblestone on Keep 1 shows as 63 and kept items are",
                        "never listed as available. When false, they see the full stored amount, as in older versions.",
                        "Either way, automation can only take out what the extraction setting allows.")
                .define("networkedStorageCompatibility", true);
        SERVER_ALLOW_DAMPNULL_IN_RECIPES = SERVER_BUILDER.comment(
                        "Let a DampNull stand in for a filled bucket in crafting recipes.",
                        "When its selected tank holds at least 1000 mB of a fluid that has a bucket, a carried DampNull counts as that",
                        "bucket in shaped and shapeless crafting recipes, and gives back the DampNull with 1000 mB drained.",
                        "Turn this off if it conflicts with another mod's recipes.")
                .define("allowDampNullInRecipes", true);
        SERVER_BUILDER.pop();

        SERVER_BUILDER.push("loot");
        SERVER_LOOT_IN_CHESTS = SERVER_BUILDER.comment(
                        "Add DeepNull Panels and empty DeepNulls/DampNulls (up to MK III) to vanilla structure chests:",
                        "dungeons, mineshafts, temples, strongholds, mansions, buried treasure, ancient cities, End cities and bastions.")
                .define("lootInChests", true);
        SERVER_LOOT_CHANCE_MULTIPLIER = SERVER_BUILDER.comment(
                        "Multiplies every chance of finding DeepNull loot in a chest. 0.5 halves it, 2.0 doubles it.")
                .defineInRange("lootChanceMultiplier", 1.0D, 0.0D, 20.0D);
        SERVER_ENABLE_RARE_NULL_CRAFTING = SERVER_BUILDER.comment(
                        "Let the Null Workbench make the rare Nulls (NetherNull from flint and steel, EnderNull from a dragon egg,",
                        "CakeNull from a cake, TerraNull from a grass block) and restyle or reset them. Off: they are only found in structure chests, and the",
                        "Workbench leaves them alone.")
                .define("enableRareNullCrafting", false);
        SERVER_BUILDER.pop();

        SERVER_BUILDER.push("controller");
        SERVER_CONTROLLER_BASE_RANGE = SERVER_BUILDER.comment("Null Controller range in blocks out from the controller, with no Range upgrade.")
                .defineInRange("baseRange", 8, 1, 256);
        SERVER_CONTROLLER_RANGE_BY_TIER = integerListConfig(SERVER_BUILDER, "rangeByTier", DEFAULT_CONTROLLER_RANGE_BY_TIER,
                "Null Controller range in blocks for each Range upgrade: Redstone, Lapis, Iron, Gold, Diamond, Emerald.");
        SERVER_CONTROLLER_MAX_RANGE = SERVER_BUILDER.comment("Hard ceiling on Null Controller range, whatever the upgrades say.")
                .defineInRange("maxRange", 128, 1, 256);
        SERVER_CONTROLLER_MEMBER_CAP = SERVER_BUILDER.comment("Most docks one Null Controller can link.")
                .defineInRange("memberCap", 64, 1, 1024);
        SERVER_BUILDER.pop();

        SERVER_BUILDER.push("tiers");
        SERVER_ITEM_CAPACITY_BY_TIER = integerListConfig(SERVER_BUILDER, "itemCapacityByTier", DEFAULT_ITEM_CAPACITY_BY_TIER,
                "Per-slot item capacity by tier: Redstone, Lapis, Iron, Gold, Diamond, Emerald, Creative. "
                        + "A list that exactly matches the defaults from before 5.0.0 is replaced by the new defaults.");
        SERVER_FLUID_CAPACITY_BY_TIER = integerListConfig(SERVER_BUILDER, "fluidCapacityByTier", DEFAULT_FLUID_CAPACITY_BY_TIER,
                "Per-tank fluid capacity in mB by tier.");
        SERVER_ENERGY_CAPACITY_BY_TIER = integerListConfig(SERVER_BUILDER, "energyCapacityByTier", DEFAULT_ENERGY_CAPACITY_BY_TIER,
                "Base Energy Upgrade FE capacity by tier.");
        SERVER_DEEP_ENERGY_CAPACITY_BY_TIER = integerListConfig(SERVER_BUILDER, "deepEnergyCapacityByTier", DEFAULT_DEEP_ENERGY_CAPACITY_BY_TIER,
                "Deep Energy Upgrade FE capacity by tier.");
        SERVER_ENERGY_TRANSFER_BY_TIER = integerListConfig(SERVER_BUILDER, "energyTransferByTier", DEFAULT_ENERGY_TRANSFER_BY_TIER,
                "Base Energy Upgrade FE transfer rate by tier.");
        SERVER_DEEP_ENERGY_TRANSFER_BY_TIER = integerListConfig(SERVER_BUILDER, "deepEnergyTransferByTier", DEFAULT_DEEP_ENERGY_TRANSFER_BY_TIER,
                "Deep Energy Upgrade FE transfer rate by tier.");
        SERVER_DAMPNULL_TANK_COUNT_BY_TIER = integerListConfig(SERVER_BUILDER, "dampNullTankCountByTier", DEFAULT_DAMPNULL_TANK_COUNT_BY_TIER,
                "DampNull tank count by tier.");
        SERVER_STONE_GENERATION_RATE_BY_TIER = integerListConfig(SERVER_BUILDER, "stoneGenerationRateByTier", DEFAULT_STONE_GENERATION_RATE_BY_TIER,
                "Stone Generator output rate per second by tier.");
        SERVER_SPONGE_ABSORB_LIMIT_BY_TIER = integerListConfig(SERVER_BUILDER, "spongeAbsorbLimitByTier", DEFAULT_SPONGE_ABSORB_LIMIT_BY_TIER,
                "Legacy Sponge Upgrade absorb limit setting retained for compatibility. Sponge now absorbs all visible source blocks in range.");
        SERVER_SPONGE_RANGE_WIDTH_BY_TIER = integerListConfig(SERVER_BUILDER, "spongeRangeWidthByTier", DEFAULT_SPONGE_RANGE_WIDTH_BY_TIER,
                "Horizontal sponge scan size by tier.");
        SERVER_SPONGE_RANGE_HEIGHT_BY_TIER = integerListConfig(SERVER_BUILDER, "spongeRangeHeightByTier", DEFAULT_SPONGE_RANGE_HEIGHT_BY_TIER,
                "Vertical sponge scan size by tier.");
        SERVER_BUILDER.pop();
        SERVER_SPEC = SERVER_BUILDER.build();
    }

    private DeepNullConfig() {
    }

    public static void initializeDefaults() {
        bakeClient();
        bakeCommon();
        bakeServer();
    }

    /**
     * Called before the client config is registered. A client config file that already exists but has no
     * {@code uiTheme} entry comes from an install made before the option existed; that install keeps the LEGACY look.
     */
    public static void detectExistingClientConfig(Path clientConfigFile) {
        legacyThemeMigrationPending = UiTheme.isConfigFromBeforeThemes(clientConfigFile);
    }

    /** The theme chosen in the client config. */
    public static UiTheme getUiTheme() {
        return clientUiTheme;
    }

    /** The theme screens are drawn with. */
    public static UiTheme getRenderedUiTheme() {
        return clientUiTheme;
    }

    /** Where the shortcut rail sits: top, left, right or gap. */
    public static String getShortcutRailPosition() {
        return clientShortcutRailPosition;
    }

    /** Saves where the shortcut rail sits, so every DeepNull screen opens with it there. */
    public static void setShortcutRailPosition(String position) {
        clientShortcutRailPosition = position;
        try {
            CLIENT_SHORTCUT_RAIL_POSITION.set(position);
            CLIENT_SHORTCUT_RAIL_POSITION.save();
        } catch (RuntimeException ignored) {
            // The client config is not loaded (tests, dedicated server); the in-memory choice still applies.
        }
    }

    /** Saves a new theme choice to the client config. It applies to screens opened after this call. */
    public static void setUiTheme(UiTheme theme) {
        clientUiTheme = theme;
        try {
            CLIENT_UI_THEME.set(theme);
            CLIENT_UI_THEME.save();
        } catch (RuntimeException ignored) {
            // The client config is not loaded (tests, dedicated server); the in-memory choice still applies.
        }
    }

    public static void registerFabricConfigs(String modId) {
        detectExistingClientConfig(FabricLoader.getInstance().getConfigDir().resolve(modId + "-client.toml"));
        clientConfigFile = loadConfig(modId, "client", CLIENT_SPEC);
        commonConfigFile = loadConfig(modId, "common", COMMON_SPEC);
        serverConfigFile = loadConfig(modId, "server", SERVER_SPEC);
        initializeDefaults();
    }

    public static boolean isHudEnabled() {
        return clientShowHud;
    }

    public static boolean toggleHudEnabled() {
        boolean next = !clientShowHud;
        CLIENT_SHOW_HUD.set(next);
        saveConfig(clientConfigFile);
        clientShowHud = next;
        return next;
    }

    public static int getHudOffsetX() {
        return clientHudOffsetX;
    }

    public static int getHudOffsetY() {
        return clientHudOffsetY;
    }

    public static float getHudBackgroundOpacity() {
        return clientHudBackgroundOpacity;
    }

    public static int getHudDisplayMs() {
        return clientHudDisplayMs;
    }

    public static boolean isShiftScrollSelectionEnabled() {
        return clientEnableShiftScrollSelection;
    }

    public static boolean isUpdateCheckerEnabled() {
        return clientEnableUpdateChecker;
    }

    public static boolean isGuideMeHintEnabled() {
        return clientShowGuideMeHint;
    }

    public static boolean isDampNullInteractionInverted() {
        return clientInvertDampNullInteraction;
    }

    public static boolean animateDockedNulls() {
        return clientAnimateDockedNulls;
    }

    public static boolean showFullDeepNullCounts() {
        return clientShowFullDeepNullCounts;
    }

    public static boolean defaultTransferLocked() {
        return defaultTransferLocked;
    }

    public static boolean defaultAutoPickupEnabled() {
        return defaultAutoPickupEnabled;
    }

    public static boolean defaultAutoFeedingEnabled() {
        return defaultAutoFeedingEnabled;
    }

    public static boolean defaultAutoSmeltingEnabled() {
        return defaultAutoSmeltingEnabled;
    }

    public static int defaultStoneworksAmount() {
        return defaultStoneworksAmount;
    }

    /**
     * True when the original Dock and Null Workbench (models, shapes, placement, recipes) replace the 5.0.0 ones.
     * Reads the spec directly when it is loaded, so recipe conditions and the client pack finder see it at startup.
     */
    public static boolean replaceBlocksWithLegacy() {
        try {
            if (COMMON_SPEC.isLoaded()) {
                return COMMON_REPLACE_BLOCKS_WITH_LEGACY.get();
            }
        } catch (IllegalStateException ignored) {
        }
        return replaceBlocksWithLegacy;
    }

    public static boolean enableJeiCraftingTransfer() {
        return enableJeiCraftingTransfer;
    }

    public static boolean enableCraftingTweaksReturnIntegration() {
        return enableCraftingTweaksReturnIntegration;
    }

    public static boolean isTagMatchingEnabled() {
        return !tagMatchingDisabled;
    }

    public static boolean isDictionaryTagAllowed(Identifier tagId) {
        if (!isTagMatchingEnabled()) {
            return false;
        }
        if (!tagWhitelist.isEmpty()) {
            return tagWhitelist.contains(tagId);
        }
        return !tagBlacklist.contains(tagId);
    }

    public static boolean isAutoPickupEnabled() {
        return serverEnableAutoPickup;
    }

    public static boolean isAutoFeedingEnabled() {
        return serverEnableAutoFeeding;
    }

    public static boolean isAutoSmeltingEnabled() {
        return serverEnableAutoSmelting;
    }

    public static boolean isCompressionEnabled() {
        return serverEnableCompression;
    }

    public static boolean isStoneworksEnabled() {
        return serverEnableStoneworks;
    }

    public static boolean isStoneGeneratorEnabled() {
        return serverEnableStoneGenerator;
    }

    public static boolean isObsidianGeneratorEnabled() {
        return serverEnableObsidianGenerator;
    }

    public static boolean isSpongeUpgradeEnabled() {
        return serverEnableSpongeUpgrade;
    }

    public static boolean voidFullItemsOnPickup() {
        return serverVoidFullItemsOnPickup;
    }

    /** For GameTests: switches the option without touching the config file. Not saved. */
    public static void setVoidFullItemsOnPickupForTests(boolean enabled) {
        serverVoidFullItemsOnPickup = enabled;
    }

    public static boolean voidFullFluidsOnSponge() {
        return serverVoidFullFluidsOnSponge;
    }

    public static boolean isChemicalStorageEnabled() {
        return serverEnableChemicalStorage;
    }

    public static boolean isChemicalStorageAvailable() {
        return serverEnableChemicalStorage && ModList.get().isLoaded("mekanism");
    }

    /** Whether docked slots report their stored amount minus what the extraction setting keeps. */
    public static boolean networkedStorageCompatibility() {
        return networkedStorageCompatibility;
    }

    /** Whether DeepNull loot is added to structure chests. */
    public static boolean lootInChests() {
        return lootInChests;
    }

    public static double lootChanceMultiplier() {
        return lootChanceMultiplier;
    }

    /** Whether the Workbench may make, restyle and reset NetherNull, EnderNull, CakeNull and TerraNull. */
    public static boolean enableRareNullCrafting() {
        return enableRareNullCrafting;
    }

    /** For GameTests. Not saved. */
    public static void setRareNullCraftingForTests(boolean enabled) {
        enableRareNullCrafting = enabled;
    }

    /** For GameTests: switches the options without touching the config file. Not saved. */
    public static void setLootForTests(boolean enabled, double multiplier) {
        lootInChests = enabled;
        lootChanceMultiplier = multiplier;
    }

    /** Whether a DampNull may stand in for a filled bucket in crafting recipes. */
    public static boolean allowDampNullInRecipes() {
        return allowDampNullInRecipes;
    }

    /** The DeepNull items turned off by the server or modpack. Ask {@code DisabledItems} instead of reading this. */
    public static Set<Identifier> disabledItems() {
        return disabledItems;
    }

    /** On a client: goes by what the server it joined has turned off. */
    public static void useServerDisabledItems(Set<Identifier> items) {
        disabledItems = Set.copyOf(items);
    }

    /**
     * Goes by this game's own config file: a server always does, a client until it joins one. Called once the items are
     * registered, because the config is loaded before them and unknown names are skipped.
     */
    public static void useOwnDisabledItems() {
        disabledItems = normalizeItemNames(SERVER_DISABLED_ITEMS.get());
    }

    /** For GameTests: switches the option without touching the config file. Not saved. */
    public static void setDisabledItemsForTests(String... names) {
        disabledItems = normalizeItemNames(List.of(names));
    }

    /** Null Controller range in blocks for a Range upgrade tier (0 = Redstone ... 5 = Emerald), or -1 for none. */
    public static int controllerRange(int rangeTier) {
        int range = rangeTier >= 0 && rangeTier < controllerRangeByTier.length ? controllerRangeByTier[rangeTier] : controllerBaseRange;
        return Math.max(1, Math.min(range, controllerMaxRange));
    }

    public static int controllerMemberCap() {
        return controllerMemberCap;
    }

    /** For GameTests: switches the option without touching the config file. Not saved. */
    public static void setAllowDampNullInRecipesForTests(boolean enabled) {
        allowDampNullInRecipes = enabled;
    }

    /** For GameTests: switches the option without touching the config file. Not saved. */
    public static void setNetworkedStorageCompatibilityForTests(boolean enabled) {
        networkedStorageCompatibility = enabled;
    }

    public static int getDockGeneratorBufferSize() {
        return dockGeneratorBufferSize;
    }

    public static int getItemCapacity(DeepNullTier tier) {
        return tierValue(itemCapacityByTier, tier, DEFAULT_ITEM_CAPACITY_BY_TIER[tier.ordinalId()]);
    }

    public static int getFluidCapacity(DeepNullTier tier) {
        return tierValue(fluidCapacityByTier, tier, DEFAULT_FLUID_CAPACITY_BY_TIER[tier.ordinalId()]);
    }

    public static int getEnergyCapacity(DeepNullTier tier) {
        return tierValue(energyCapacityByTier, tier, DEFAULT_ENERGY_CAPACITY_BY_TIER[tier.ordinalId()]);
    }

    public static int getDeepEnergyCapacity(DeepNullTier tier) {
        return tierValue(deepEnergyCapacityByTier, tier, DEFAULT_DEEP_ENERGY_CAPACITY_BY_TIER[tier.ordinalId()]);
    }

    public static int getEnergyTransfer(DeepNullTier tier) {
        return tierValue(energyTransferByTier, tier, DEFAULT_ENERGY_TRANSFER_BY_TIER[tier.ordinalId()]);
    }

    public static int getDeepEnergyTransfer(DeepNullTier tier) {
        return tierValue(deepEnergyTransferByTier, tier, DEFAULT_DEEP_ENERGY_TRANSFER_BY_TIER[tier.ordinalId()]);
    }

    public static int getDampNullTankCount(DeepNullTier tier) {
        return tierValue(dampNullTankCountByTier, tier, DEFAULT_DAMPNULL_TANK_COUNT_BY_TIER[tier.ordinalId()]);
    }

    public static int getStoneGenerationRate(DeepNullTier tier) {
        return tierValue(stoneGenerationRateByTier, tier, DEFAULT_STONE_GENERATION_RATE_BY_TIER[tier.ordinalId()]);
    }

    public static int getSpongeAbsorbLimit(DeepNullTier tier) {
        return tierValue(spongeAbsorbLimitByTier, tier, DEFAULT_SPONGE_ABSORB_LIMIT_BY_TIER[tier.ordinalId()]);
    }

    public static int getSpongeRangeWidth(DeepNullTier tier) {
        return tierValue(spongeRangeWidthByTier, tier, DEFAULT_SPONGE_RANGE_WIDTH_BY_TIER[tier.ordinalId()]);
    }

    public static int getSpongeRangeHeight(DeepNullTier tier) {
        return tierValue(spongeRangeHeightByTier, tier, DEFAULT_SPONGE_RANGE_HEIGHT_BY_TIER[tier.ordinalId()]);
    }

    private static void bakeClient() {
        if (legacyThemeMigrationPending) {
            legacyThemeMigrationPending = false;
            CLIENT_UI_THEME.set(UiTheme.LEGACY);
            saveConfig(clientConfigFile);
        }
        clientUiTheme = CLIENT_UI_THEME.get();
        clientShortcutRailPosition = CLIENT_SHORTCUT_RAIL_POSITION.get();
        clientShowHud = CLIENT_SHOW_HUD.get();
        clientHudOffsetX = CLIENT_HUD_OFFSET_X.get();
        clientHudOffsetY = CLIENT_HUD_OFFSET_Y.get();
        clientHudBackgroundOpacity = CLIENT_HUD_BACKGROUND_OPACITY.get().floatValue();
        clientHudDisplayMs = CLIENT_HUD_DISPLAY_MS.get();
        clientEnableShiftScrollSelection = CLIENT_ENABLE_SHIFT_SCROLL_SELECTION.get();
        clientEnableUpdateChecker = CLIENT_ENABLE_UPDATE_CHECKER.get();
        clientShowGuideMeHint = CLIENT_SHOW_GUIDEME_HINT.get();
        clientInvertDampNullInteraction = CLIENT_INVERT_DAMPNULL_INTERACTION.get();
        clientAnimateDockedNulls = CLIENT_ANIMATE_DOCKED_NULLS.get();
        clientShowFullDeepNullCounts = CLIENT_SHOW_FULL_DEEPNULL_COUNTS.get();
    }

    private static void bakeCommon() {
        defaultTransferLocked = COMMON_DEFAULT_TRANSFER_LOCKED.get();
        defaultAutoPickupEnabled = COMMON_DEFAULT_AUTO_PICKUP_ENABLED.get();
        defaultAutoFeedingEnabled = COMMON_DEFAULT_AUTO_FEEDING_ENABLED.get();
        defaultAutoSmeltingEnabled = COMMON_DEFAULT_AUTO_SMELTING_ENABLED.get();
        defaultStoneworksAmount = COMMON_DEFAULT_STONEWORKS_AMOUNT.get();
        enableCraftingTweaksReturnIntegration = COMMON_ENABLE_CRAFTINGTWEAKS_RETURN_INTEGRATION.get();
        enableJeiCraftingTransfer = COMMON_ENABLE_JEI_CRAFTING_TRANSFER.get();
        replaceBlocksWithLegacy = COMMON_REPLACE_BLOCKS_WITH_LEGACY.get();
    }

    private static void bakeServer() {
        tagMatchingDisabled = SERVER_DISABLE_TAG_MATCHING.get();
        tagBlacklist = normalizeTags(SERVER_TAG_BLACKLIST.get());
        tagWhitelist = normalizeTags(SERVER_TAG_WHITELIST.get());
        serverEnableAutoPickup = SERVER_ENABLE_AUTO_PICKUP.get();
        serverEnableAutoFeeding = SERVER_ENABLE_AUTO_FEEDING.get();
        serverEnableAutoSmelting = SERVER_ENABLE_AUTO_SMELTING.get();
        serverEnableCompression = SERVER_ENABLE_COMPRESSION.get();
        serverEnableStoneworks = SERVER_ENABLE_STONEWORKS.get();
        serverEnableStoneGenerator = SERVER_ENABLE_STONE_GENERATOR.get();
        serverEnableObsidianGenerator = SERVER_ENABLE_OBSIDIAN_GENERATOR.get();
        serverEnableSpongeUpgrade = SERVER_ENABLE_SPONGE_UPGRADE.get();
        serverVoidFullItemsOnPickup = SERVER_VOID_FULL_ITEMS_ON_PICKUP.get();
        serverVoidFullFluidsOnSponge = SERVER_VOID_FULL_FLUIDS_ON_SPONGE.get();
        serverEnableChemicalStorage = SERVER_ENABLE_CHEMICAL_STORAGE.get();
        dockGeneratorBufferSize = SERVER_DOCK_GENERATOR_BUFFER_SIZE.get();
        networkedStorageCompatibility = SERVER_NETWORKED_STORAGE_COMPATIBILITY.get();
        allowDampNullInRecipes = SERVER_ALLOW_DAMPNULL_IN_RECIPES.get();
        lootInChests = SERVER_LOOT_IN_CHESTS.get();
        lootChanceMultiplier = SERVER_LOOT_CHANCE_MULTIPLIER.get();
        enableRareNullCrafting = SERVER_ENABLE_RARE_NULL_CRAFTING.get();
        controllerBaseRange = SERVER_CONTROLLER_BASE_RANGE.get();
        List<? extends Integer> ranges = SERVER_CONTROLLER_RANGE_BY_TIER.get();
        controllerRangeByTier = ranges.size() == DEFAULT_CONTROLLER_RANGE_BY_TIER.length
                ? ranges.stream().mapToInt(Integer::intValue).toArray()
                : DEFAULT_CONTROLLER_RANGE_BY_TIER.clone();
        controllerMaxRange = SERVER_CONTROLLER_MAX_RANGE.get();
        controllerMemberCap = SERVER_CONTROLLER_MEMBER_CAP.get();
        itemCapacityByTier = normalizeItemCapacityByTier(SERVER_ITEM_CAPACITY_BY_TIER.get());
        if (Arrays.equals(itemCapacityByTier, DEFAULT_ITEM_CAPACITY_BY_TIER)
                && !SERVER_ITEM_CAPACITY_BY_TIER.get().equals(intList(DEFAULT_ITEM_CAPACITY_BY_TIER))) {
            SERVER_ITEM_CAPACITY_BY_TIER.set(intList(DEFAULT_ITEM_CAPACITY_BY_TIER));
        }
        fluidCapacityByTier = normalizeFluidCapacityByTier(SERVER_FLUID_CAPACITY_BY_TIER.get());
        if (Arrays.equals(fluidCapacityByTier, DEFAULT_FLUID_CAPACITY_BY_TIER)
                && !SERVER_FLUID_CAPACITY_BY_TIER.get().equals(intList(DEFAULT_FLUID_CAPACITY_BY_TIER))) {
            SERVER_FLUID_CAPACITY_BY_TIER.set(intList(DEFAULT_FLUID_CAPACITY_BY_TIER));
        }
        energyCapacityByTier = normalizeIntList(SERVER_ENERGY_CAPACITY_BY_TIER.get(), DEFAULT_ENERGY_CAPACITY_BY_TIER);
        deepEnergyCapacityByTier = normalizeIntList(SERVER_DEEP_ENERGY_CAPACITY_BY_TIER.get(), DEFAULT_DEEP_ENERGY_CAPACITY_BY_TIER);
        energyTransferByTier = normalizeIntList(SERVER_ENERGY_TRANSFER_BY_TIER.get(), DEFAULT_ENERGY_TRANSFER_BY_TIER);
        deepEnergyTransferByTier = normalizeIntList(SERVER_DEEP_ENERGY_TRANSFER_BY_TIER.get(), DEFAULT_DEEP_ENERGY_TRANSFER_BY_TIER);
        dampNullTankCountByTier = normalizeIntList(SERVER_DAMPNULL_TANK_COUNT_BY_TIER.get(), DEFAULT_DAMPNULL_TANK_COUNT_BY_TIER);
        stoneGenerationRateByTier = normalizeIntList(SERVER_STONE_GENERATION_RATE_BY_TIER.get(), DEFAULT_STONE_GENERATION_RATE_BY_TIER);
        spongeAbsorbLimitByTier = normalizeIntList(SERVER_SPONGE_ABSORB_LIMIT_BY_TIER.get(), DEFAULT_SPONGE_ABSORB_LIMIT_BY_TIER);
        spongeRangeWidthByTier = normalizeIntList(SERVER_SPONGE_RANGE_WIDTH_BY_TIER.get(), DEFAULT_SPONGE_RANGE_WIDTH_BY_TIER);
        spongeRangeHeightByTier = normalizeIntList(SERVER_SPONGE_RANGE_HEIGHT_BY_TIER.get(), DEFAULT_SPONGE_RANGE_HEIGHT_BY_TIER);
    }

    private static int tierValue(int[] configuredValues, DeepNullTier tier, int fallback) {
        int index = Math.max(0, Math.min(configuredValues.length - 1, tier.ordinalId()));
        return configuredValues.length == 0 ? fallback : configuredValues[index];
    }

    private static ForgeConfigSpec.ConfigValue<List<? extends Integer>> integerListConfig(
            ForgeConfigSpec.Builder builder,
            String name,
            int[] defaults,
            String comment
    ) {
        return builder.comment(comment)
                .defineListAllowEmpty(name, intList(defaults), DeepNullConfig::validateIntegerValue);
    }

    private static @Nullable CommentedFileConfig loadConfig(String modId, String suffix, ForgeConfigSpec spec) {
        Path configPath = FabricLoader.getInstance().getConfigDir().resolve(modId + "-" + suffix + ".toml");
        try {
            Files.createDirectories(configPath.getParent());
            if (Files.notExists(configPath)) {
                Files.createFile(configPath);
            }

            CommentedFileConfig config = CommentedFileConfig.of(configPath, TomlFormat.instance());
            config.load();
            spec.correct(config);
            spec.acceptConfig(config);
            spec.afterReload();
            config.save();
            return config;
        } catch (IOException | RuntimeException exception) {
            DeepNullReforged.LOGGER.warn("Failed to load {} config from {}", suffix, configPath, exception);
            return null;
        }
    }

    private static void saveConfig(@Nullable CommentedFileConfig config) {
        if (config == null) {
            return;
        }
        try {
            config.save();
        } catch (RuntimeException exception) {
            DeepNullReforged.LOGGER.warn("Failed to save config {}", config.getNioPath(), exception);
        }
    }

    private static List<Integer> intList(int[] values) {
        return java.util.Arrays.stream(values).boxed().toList();
    }

    static int[] normalizeItemCapacityByTier(List<? extends Integer> configuredValues) {
        int[] normalized = normalizeIntList(configuredValues, DEFAULT_ITEM_CAPACITY_BY_TIER);
        if (Arrays.equals(normalized, LEGACY_DEFAULT_ITEM_CAPACITY_BY_TIER)) {
            return DEFAULT_ITEM_CAPACITY_BY_TIER.clone();
        }
        return normalized;
    }

    static int[] normalizeFluidCapacityByTier(List<? extends Integer> configuredValues) {
        int[] normalized = normalizeIntList(configuredValues, DEFAULT_FLUID_CAPACITY_BY_TIER);
        if (Arrays.equals(normalized, LEGACY_DEFAULT_FLUID_CAPACITY_BY_TIER)) {
            return DEFAULT_FLUID_CAPACITY_BY_TIER.clone();
        }
        return normalized;
    }

    private static int[] normalizeIntList(List<? extends Integer> configuredValues, int[] defaults) {
        int[] normalized = defaults.clone();
        if (configuredValues == null || configuredValues.isEmpty()) {
            return normalized;
        }
        int limit = Math.min(TIER_COUNT, configuredValues.size());
        for (int index = 0; index < limit; index++) {
            Integer value = configuredValues.get(index);
            if (value != null) {
                normalized[index] = Math.max(0, value);
            }
        }
        return normalized;
    }

    private static Set<Identifier> normalizeTags(List<? extends String> configuredTags) {
        LinkedHashSet<Identifier> normalized = new LinkedHashSet<>();
        for (String configuredTag : configuredTags) {
            Identifier parsed = Identifier.tryParse(configuredTag);
            if (parsed != null) {
                normalized.add(parsed);
            }
        }
        return Set.copyOf(normalized);
    }

    /** Item names with or without the {@code deepnullreforged:} in front. A name that matches no item is logged. */
    private static Set<Identifier> normalizeItemNames(List<? extends String> names) {
        Set<Identifier> normalized = new LinkedHashSet<>();
        for (String name : names) {
            Identifier id = itemName(name);
            if (id == null) {
                continue;
            }
            if (!BuiltInRegistries.ITEM.containsKey(id)) {
                DeepNullReforged.LOGGER.warn("disabledItems: there is no item called \"{}\"", name);
                continue;
            }
            normalized.add(id);
        }
        return Set.copyOf(normalized);
    }

    private static @Nullable Identifier itemName(String name) {
        String trimmed = name.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        Identifier id = Identifier.tryParse(trimmed.contains(":") ? trimmed : DeepNullReforged.MODID + ":" + trimmed);
        return id != null && id.getNamespace().equals(DeepNullReforged.MODID) ? id : null;
    }

    private static boolean validateItemName(Object value) {
        return value instanceof String name && itemName(name) != null;
    }

    private static boolean validateTagName(Object value) {
        return value instanceof String tagName && Identifier.tryParse(tagName) != null;
    }

    private static boolean validateIntegerValue(Object value) {
        return value instanceof Number;
    }
}
