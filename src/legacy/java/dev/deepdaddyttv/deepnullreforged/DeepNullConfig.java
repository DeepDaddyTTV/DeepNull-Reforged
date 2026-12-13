package dev.deepdaddyttv.deepnullreforged;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Forge 1.16.5 port of the main-line client, common and server configuration.
 * Values are baked into volatile fields so gameplay code never reads an unloaded spec;
 * before a config loads (data runs, unit tests) the main-line defaults apply.
 */
public final class DeepNullConfig {
    private static final int TIER_COUNT = DeepNullTier.values().length;

    static final int[] DEFAULT_ITEM_CAPACITY_BY_TIER = {
            128, 512, 1152, 2048, 3200, Integer.MAX_VALUE, Integer.MAX_VALUE
    };
    static final int[] DEFAULT_FLUID_CAPACITY_BY_TIER = {
            16_000, 32_000, 64_000, 128_000, 256_000, 512_000, Integer.MAX_VALUE
    };
    private static final int[] LEGACY_DEFAULT_FLUID_CAPACITY_BY_TIER = {
            8_000, 16_000, 32_000, 64_000, 128_000, 256_000, Integer.MAX_VALUE
    };
    static final int[] DEFAULT_ENERGY_CAPACITY_BY_TIER = {
            0, 0, 0, 0, 100_000, 1_000_000, Integer.MAX_VALUE
    };
    static final int[] DEFAULT_DEEP_ENERGY_CAPACITY_BY_TIER = {
            0, 0, 0, 0, 100_000, 25_000_000, Integer.MAX_VALUE
    };
    static final int[] DEFAULT_ENERGY_TRANSFER_BY_TIER = {
            0, 0, 0, 0, 2_000, 20_000, Integer.MAX_VALUE
    };
    static final int[] DEFAULT_DEEP_ENERGY_TRANSFER_BY_TIER = {
            0, 0, 0, 0, 2_000, 100_000, Integer.MAX_VALUE
    };
    static final int[] DEFAULT_DAMPNULL_TANK_COUNT_BY_TIER = {
            9, 9, 9, 18, 18, 18, 18
    };
    static final int[] DEFAULT_STONE_GENERATION_RATE_BY_TIER = {
            1, 2, 3, 4, 5, 10, 10
    };
    static final int[] DEFAULT_SPONGE_ABSORB_LIMIT_BY_TIER = {
            8, 10, 12, 16, 32, 32, 32
    };

    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec SERVER_SPEC;

    private static final ForgeConfigSpec.BooleanValue CLIENT_SHOW_HUD;
    private static final ForgeConfigSpec.IntValue CLIENT_HUD_OFFSET_X;
    private static final ForgeConfigSpec.IntValue CLIENT_HUD_OFFSET_Y;
    private static final ForgeConfigSpec.DoubleValue CLIENT_HUD_BACKGROUND_OPACITY;
    private static final ForgeConfigSpec.IntValue CLIENT_HUD_DISPLAY_MS;
    private static final ForgeConfigSpec.BooleanValue CLIENT_ENABLE_SHIFT_SCROLL_SELECTION;
    private static final ForgeConfigSpec.BooleanValue CLIENT_ANIMATE_DOCKED_NULLS;
    private static final ForgeConfigSpec.BooleanValue CLIENT_SHOW_FULL_DEEPNULL_COUNTS;
    private static final ForgeConfigSpec.ConfigValue<String> CLIENT_SHORTCUT_RAIL_POSITION;
    private static final ForgeConfigSpec.BooleanValue CLIENT_ENABLE_UPDATE_CHECKER;

    private static final ForgeConfigSpec.BooleanValue COMMON_DEFAULT_AUTO_PICKUP_ENABLED;
    private static final ForgeConfigSpec.BooleanValue COMMON_DEFAULT_AUTO_FEEDING_ENABLED;
    private static final ForgeConfigSpec.BooleanValue COMMON_DEFAULT_AUTO_SMELTING_ENABLED;
    private static final ForgeConfigSpec.BooleanValue COMMON_DEFAULT_TRANSFER_LOCKED;
    private static final ForgeConfigSpec.IntValue COMMON_DEFAULT_STONEWORKS_AMOUNT;
    private static final ForgeConfigSpec.BooleanValue COMMON_ENABLE_JEI_CRAFTING_TRANSFER;

    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_AUTO_PICKUP;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_AUTO_FEEDING;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_AUTO_SMELTING;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_COMPRESSION;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_STONE_GENERATOR;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_STONEWORKS;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_CHEMICAL_STORAGE;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_OBSIDIAN_GENERATOR;
    private static final ForgeConfigSpec.BooleanValue SERVER_ENABLE_SPONGE_UPGRADE;
    private static final ForgeConfigSpec.BooleanValue SERVER_VOID_FULL_ITEMS_ON_PICKUP;
    private static final ForgeConfigSpec.BooleanValue SERVER_VOID_FULL_FLUIDS_ON_SPONGE;
    private static final ForgeConfigSpec.BooleanValue SERVER_NETWORKED_STORAGE_COMPATIBILITY;
    private static volatile boolean networkedStorageCompatibility = true;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_ITEM_CAPACITY_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_FLUID_CAPACITY_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_ENERGY_CAPACITY_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_DEEP_ENERGY_CAPACITY_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_ENERGY_TRANSFER_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_DEEP_ENERGY_TRANSFER_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_DAMPNULL_TANK_COUNT_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_STONE_GENERATION_RATE_BY_TIER;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SERVER_SPONGE_ABSORB_LIMIT_BY_TIER;

    private static volatile boolean clientShowHud = true;
    private static volatile int clientHudOffsetX;
    private static volatile int clientHudOffsetY;
    private static volatile float clientHudBackgroundOpacity = 0.82F;
    private static volatile int clientHudDisplayMs = 5_000;
    private static volatile boolean clientEnableShiftScrollSelection = true;
    private static volatile boolean clientAnimateDockedNulls = true;
    private static volatile boolean clientShowFullDeepNullCounts;
    private static volatile String clientShortcutRailPosition = "TOP";
    private static volatile boolean clientEnableUpdateChecker = true;

    private static volatile boolean defaultAutoPickupEnabled = true;
    private static volatile boolean defaultAutoFeedingEnabled = true;
    private static volatile boolean defaultAutoSmeltingEnabled = true;
    private static volatile boolean defaultTransferLocked;
    private static volatile int defaultStoneworksAmount = 1;
    private static volatile boolean enableJeiCraftingTransfer = true;

    private static volatile boolean serverEnableAutoPickup = true;
    private static volatile boolean serverEnableAutoFeeding = true;
    private static volatile boolean serverEnableAutoSmelting = true;
    private static volatile boolean serverEnableCompression = true;
    private static volatile boolean serverEnableStoneGenerator = true;
    private static volatile boolean serverEnableStoneworks = true;
    private static volatile boolean serverEnableChemicalStorage = true;
    private static volatile boolean serverEnableObsidianGenerator = true;
    private static volatile boolean serverEnableSpongeUpgrade = true;
    private static volatile boolean serverVoidFullItemsOnPickup = true;
    private static volatile boolean serverVoidFullFluidsOnSponge = true;
    private static volatile int[] itemCapacityByTier = DEFAULT_ITEM_CAPACITY_BY_TIER.clone();
    private static volatile int[] fluidCapacityByTier = DEFAULT_FLUID_CAPACITY_BY_TIER.clone();
    private static volatile int[] energyCapacityByTier = DEFAULT_ENERGY_CAPACITY_BY_TIER.clone();
    private static volatile int[] deepEnergyCapacityByTier = DEFAULT_DEEP_ENERGY_CAPACITY_BY_TIER.clone();
    private static volatile int[] energyTransferByTier = DEFAULT_ENERGY_TRANSFER_BY_TIER.clone();
    private static volatile int[] deepEnergyTransferByTier = DEFAULT_DEEP_ENERGY_TRANSFER_BY_TIER.clone();
    private static volatile int[] dampNullTankCountByTier = DEFAULT_DAMPNULL_TANK_COUNT_BY_TIER.clone();
    private static volatile int[] stoneGenerationRateByTier = DEFAULT_STONE_GENERATION_RATE_BY_TIER.clone();
    private static volatile int[] spongeAbsorbLimitByTier = DEFAULT_SPONGE_ABSORB_LIMIT_BY_TIER.clone();

    static {
        ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        client.push("hud");
        CLIENT_SHOW_HUD = client.comment("Show the DeepNull HUD panel when selection changes.")
                .define("showHud", true);
        CLIENT_HUD_OFFSET_X = client.comment("Horizontal HUD offset in pixels.")
                .defineInRange("hudOffsetX", 0, -4000, 4000);
        CLIENT_HUD_OFFSET_Y = client.comment("Vertical HUD offset in pixels.")
                .defineInRange("hudOffsetY", 0, -4000, 4000);
        CLIENT_HUD_BACKGROUND_OPACITY = client.comment("HUD background opacity from 0.0 to 1.0.")
                .defineInRange("hudBackgroundOpacity", 0.82D, 0.0D, 1.0D);
        CLIENT_HUD_DISPLAY_MS = client.comment("How long the HUD stays visible after a selection change.")
                .defineInRange("hudDisplayMs", 5_000, 250, 60_000);
        client.pop();

        client.push("controls");
        CLIENT_ENABLE_SHIFT_SCROLL_SELECTION = client.comment("Allow Shift + Scroll Wheel to cycle the selected slot.")
                .define("enableShiftScrollSelection", true);
        client.pop();

        client.push("visuals");
        CLIENT_ANIMATE_DOCKED_NULLS = client.comment("Animate docked DeepNulls and DampNulls while rendering on the dock.")
                .define("animateDockedNulls", true);
        CLIENT_SHOW_FULL_DEEPNULL_COUNTS = client.comment("Show full item counts in DeepNull screens instead of compact 1.5K / 2M style numbers.")
                .define("showFullDeepNullCounts", false);
        CLIENT_SHORTCUT_RAIL_POSITION = client.comment("Where the shortcut rail sits on Null screens: LEFT, TOP, RIGHT or GAP. Changing it on a screen saves it here.")
                .define("shortcutRailPosition", "TOP");
        client.pop();
        client.push("integration");
        CLIENT_ENABLE_UPDATE_CHECKER = client.comment("Enable the GitHub-backed update checker message that links to CurseForge.")
                .define("enableUpdateChecker", true);
        client.pop();
        CLIENT_SPEC = client.build();

        ForgeConfigSpec.Builder common = new ForgeConfigSpec.Builder();
        common.push("defaults");
        COMMON_DEFAULT_AUTO_PICKUP_ENABLED = common.comment("Default auto-pickup state for newly created DeepNulls.")
                .define("defaultAutoPickupEnabled", true);
        COMMON_DEFAULT_AUTO_FEEDING_ENABLED = common.comment("Default auto-feeding state when the upgrade is installed.")
                .define("defaultAutoFeedingEnabled", true);
        COMMON_DEFAULT_AUTO_SMELTING_ENABLED = common.comment("Default auto-smelting state when the upgrade is installed.")
                .define("defaultAutoSmeltingEnabled", true);
        COMMON_DEFAULT_TRANSFER_LOCKED = common.comment("Default transfer lock state for newly created nulls.")
                .define("defaultTransferLocked", false);
        COMMON_DEFAULT_STONEWORKS_AMOUNT = common.comment("Default Stoneworks target item count for newly created DeepNulls.")
                .defineInRange("defaultStoneworksAmount", 1, 0, Integer.MAX_VALUE);
        COMMON_ENABLE_JEI_CRAFTING_TRANSFER = common.comment(
                        "Let JEI's recipe transfer button pull ingredients out of carried DeepNulls into the inventory and Crafting Table grids.",
                        "Set to false to leave crafting grids to JEI's own transfer, for example when it misbehaves with modded crafting tables.",
                        "Takes effect the next time you join a world. The Null Workbench keeps its own JEI transfer either way.")
                .define("enableJeiCraftingTransfer", true);
        common.pop();
        COMMON_SPEC = common.build();

        ForgeConfigSpec.Builder server = new ForgeConfigSpec.Builder();
        server.push("features");
        SERVER_ENABLE_AUTO_PICKUP = server.comment("Enable automatic pickup into matching DeepNulls.")
                .define("enableAutoPickup", true);
        SERVER_ENABLE_AUTO_FEEDING = server.comment("Enable Auto-Feeding Upgrade behavior.")
                .define("enableAutoFeeding", true);
        SERVER_ENABLE_AUTO_SMELTING = server.comment("Enable Auto-Smelting Upgrade behavior.")
                .define("enableAutoSmelting", true);
        SERVER_ENABLE_COMPRESSION = server.comment("Enable Basic and Advanced Compression Upgrade behavior.")
                .define("enableCompression", true);
        SERVER_ENABLE_STONE_GENERATOR = server.comment("Enable DampNull Stone Generator behavior.")
                .define("enableStoneGenerator", true);
        SERVER_ENABLE_STONEWORKS = server.comment("Enable Stoneworks Upgrade behavior.")
                .define("enableStoneworks", true);
        SERVER_ENABLE_CHEMICAL_STORAGE = server.comment("Enable Mekanism chemical storage and transfer when Mekanism is installed.")
                .define("enableChemicalStorage", true);
        SERVER_ENABLE_OBSIDIAN_GENERATOR = server.comment("Enable DampNull Obsidian Generator behavior.")
                .define("enableObsidianGenerator", true);
        SERVER_ENABLE_SPONGE_UPGRADE = server.comment("Enable DampNull Sponge Upgrade behavior.")
                .define("enableSpongeUpgrade", true);
        SERVER_VOID_FULL_ITEMS_ON_PICKUP = server.comment("When auto-pickup hits an item that is already stored in a matching DeepNull slot and that matching storage is full, still absorb and void the overflow instead of rejecting it.")
                .define("voidFullItemsOnPickup", true);
        SERVER_VOID_FULL_FLUIDS_ON_SPONGE = server.comment("When the Sponge Upgrade hits a matching tank that is already full, still absorb and void those matching source blocks.")
                .define("voidFullFluidsOnSponge", true);
        SERVER_NETWORKED_STORAGE_COMPATIBILITY = server.comment(
                        "Networked storage compatibility.",
                        "When true, AE2, Refined Storage, hoppers and other automation see each docked slot as its stored amount",
                        "minus what the slot's extraction setting keeps, so 64 Cobblestone on Keep 1 shows as 63 and kept items are",
                        "never listed as available. When false, they see the full stored amount, as in older versions.",
                        "Either way, automation can only take out what the extraction setting allows.")
                .define("networkedStorageCompatibility", true);
        server.pop();

        server.push("tiers");
        SERVER_ITEM_CAPACITY_BY_TIER = integerListConfig(server, "itemCapacityByTier", DEFAULT_ITEM_CAPACITY_BY_TIER,
                "Per-slot item capacity by tier: Redstone, Lapis, Iron, Gold, Diamond, Emerald, Creative.");
        SERVER_FLUID_CAPACITY_BY_TIER = integerListConfig(server, "fluidCapacityByTier", DEFAULT_FLUID_CAPACITY_BY_TIER,
                "Per-tank fluid capacity in mB by tier.");
        SERVER_ENERGY_CAPACITY_BY_TIER = integerListConfig(server, "energyCapacityByTier", DEFAULT_ENERGY_CAPACITY_BY_TIER,
                "Base Energy Upgrade FE capacity by tier.");
        SERVER_DEEP_ENERGY_CAPACITY_BY_TIER = integerListConfig(server, "deepEnergyCapacityByTier", DEFAULT_DEEP_ENERGY_CAPACITY_BY_TIER,
                "Deep Energy Upgrade FE capacity by tier.");
        SERVER_ENERGY_TRANSFER_BY_TIER = integerListConfig(server, "energyTransferByTier", DEFAULT_ENERGY_TRANSFER_BY_TIER,
                "Base Energy Upgrade FE transfer rate by tier.");
        SERVER_DEEP_ENERGY_TRANSFER_BY_TIER = integerListConfig(server, "deepEnergyTransferByTier", DEFAULT_DEEP_ENERGY_TRANSFER_BY_TIER,
                "Deep Energy Upgrade FE transfer rate by tier.");
        SERVER_DAMPNULL_TANK_COUNT_BY_TIER = integerListConfig(server, "dampNullTankCountByTier", DEFAULT_DAMPNULL_TANK_COUNT_BY_TIER,
                "DampNull tank count by tier.");
        SERVER_STONE_GENERATION_RATE_BY_TIER = integerListConfig(server, "stoneGenerationRateByTier", DEFAULT_STONE_GENERATION_RATE_BY_TIER,
                "Stone Generator output rate per second by tier.");
        SERVER_SPONGE_ABSORB_LIMIT_BY_TIER = integerListConfig(server, "spongeAbsorbLimitByTier", DEFAULT_SPONGE_ABSORB_LIMIT_BY_TIER,
                "Sponge Upgrade source-block absorb limit per use by tier.");
        server.pop();
        SERVER_SPEC = server.build();
    }

    private DeepNullConfig() {
    }

    public static void register() {
        ModLoadingContext context = ModLoadingContext.get();
        context.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
        context.registerConfig(ModConfig.Type.COMMON, COMMON_SPEC);
        context.registerConfig(ModConfig.Type.SERVER, SERVER_SPEC);
    }

    public static void onLoad(ModConfig.Loading event) {
        bakeFor(event.getConfig());
    }

    public static void onReload(ModConfig.Reloading event) {
        bakeFor(event.getConfig());
    }

    public static boolean isHudEnabled() { return clientShowHud; }

    public static boolean toggleHudEnabled() {
        boolean next = !clientShowHud;
        CLIENT_SHOW_HUD.set(next);
        clientShowHud = next;
        return next;
    }

    public static int getHudOffsetX() { return clientHudOffsetX; }
    public static int getHudOffsetY() { return clientHudOffsetY; }
    public static float getHudBackgroundOpacity() { return clientHudBackgroundOpacity; }
    public static int getHudDisplayMs() { return clientHudDisplayMs; }
    public static boolean isShiftScrollSelectionEnabled() { return clientEnableShiftScrollSelection; }
    public static boolean animateDockedNulls() { return clientAnimateDockedNulls; }
    public static boolean showFullDeepNullCounts() { return clientShowFullDeepNullCounts; }
    public static String shortcutRailPosition() { return clientShortcutRailPosition; }

    /** Remembers the rail position chosen on a screen, so the next Null screen opens with it. */
    public static void setShortcutRailPosition(String position) {
        clientShortcutRailPosition = position;
        try {
            CLIENT_SHORTCUT_RAIL_POSITION.set(position);
            CLIENT_SHORTCUT_RAIL_POSITION.save();
        } catch (IllegalStateException | NullPointerException notLoaded) {
            // The client config isn't loaded (data runs); the in-memory value still carries over between screens.
        }
    }
    public static boolean isUpdateCheckerEnabled() { return clientEnableUpdateChecker; }

    public static boolean defaultAutoPickupEnabled() { return defaultAutoPickupEnabled; }
    public static boolean defaultAutoFeedingEnabled() { return defaultAutoFeedingEnabled; }
    public static boolean defaultAutoSmeltingEnabled() { return defaultAutoSmeltingEnabled; }
    public static boolean defaultTransferLocked() { return defaultTransferLocked; }
    public static int defaultStoneworksAmount() { return defaultStoneworksAmount; }
    public static boolean enableJeiCraftingTransfer() { return enableJeiCraftingTransfer; }

    public static boolean isAutoPickupEnabled() { return serverEnableAutoPickup; }
    public static boolean isAutoFeedingEnabled() { return serverEnableAutoFeeding; }
    public static boolean isAutoSmeltingEnabled() { return serverEnableAutoSmelting; }
    public static boolean isCompressionEnabled() { return serverEnableCompression; }
    public static boolean isStoneGeneratorEnabled() { return serverEnableStoneGenerator; }
    public static boolean isStoneworksEnabled() { return serverEnableStoneworks; }
    public static boolean isChemicalStorageEnabled() { return serverEnableChemicalStorage; }
    public static boolean isObsidianGeneratorEnabled() { return serverEnableObsidianGenerator; }
    public static boolean isSpongeUpgradeEnabled() { return serverEnableSpongeUpgrade; }
    public static boolean voidFullItemsOnPickup() { return serverVoidFullItemsOnPickup; }
    public static boolean voidFullFluidsOnSponge() { return serverVoidFullFluidsOnSponge; }

    public static int getItemCapacity(DeepNullTier tier) { return tierValue(itemCapacityByTier, tier); }
    public static int getFluidCapacity(DeepNullTier tier) { return tierValue(fluidCapacityByTier, tier); }
    public static int getEnergyCapacity(DeepNullTier tier) { return tierValue(energyCapacityByTier, tier); }
    public static int getDeepEnergyCapacity(DeepNullTier tier) { return tierValue(deepEnergyCapacityByTier, tier); }
    public static int getEnergyTransfer(DeepNullTier tier) { return tierValue(energyTransferByTier, tier); }
    public static int getDeepEnergyTransfer(DeepNullTier tier) { return tierValue(deepEnergyTransferByTier, tier); }
    public static int getDampNullTankCount(DeepNullTier tier) { return Math.max(1, tierValue(dampNullTankCountByTier, tier)); }
    public static int getStoneGenerationRate(DeepNullTier tier) { return tierValue(stoneGenerationRateByTier, tier); }
    public static int getSpongeAbsorbLimit(DeepNullTier tier) { return tierValue(spongeAbsorbLimitByTier, tier); }

    private static void bakeFor(ModConfig config) {
        if (!DeepNullReforged.MODID.equals(config.getModId())) return;
        Object spec = config.getSpec();
        if (spec == CLIENT_SPEC) bakeClient();
        else if (spec == COMMON_SPEC) bakeCommon();
        else if (spec == SERVER_SPEC) bakeServer();
    }

    private static void bakeClient() {
        clientShowHud = CLIENT_SHOW_HUD.get();
        clientHudOffsetX = CLIENT_HUD_OFFSET_X.get();
        clientHudOffsetY = CLIENT_HUD_OFFSET_Y.get();
        clientHudBackgroundOpacity = CLIENT_HUD_BACKGROUND_OPACITY.get().floatValue();
        clientHudDisplayMs = CLIENT_HUD_DISPLAY_MS.get();
        clientEnableShiftScrollSelection = CLIENT_ENABLE_SHIFT_SCROLL_SELECTION.get();
        clientAnimateDockedNulls = CLIENT_ANIMATE_DOCKED_NULLS.get();
        clientShowFullDeepNullCounts = CLIENT_SHOW_FULL_DEEPNULL_COUNTS.get();
        clientShortcutRailPosition = CLIENT_SHORTCUT_RAIL_POSITION.get();
        clientEnableUpdateChecker = CLIENT_ENABLE_UPDATE_CHECKER.get();
    }

    private static void bakeCommon() {
        defaultAutoPickupEnabled = COMMON_DEFAULT_AUTO_PICKUP_ENABLED.get();
        defaultAutoFeedingEnabled = COMMON_DEFAULT_AUTO_FEEDING_ENABLED.get();
        defaultAutoSmeltingEnabled = COMMON_DEFAULT_AUTO_SMELTING_ENABLED.get();
        defaultTransferLocked = COMMON_DEFAULT_TRANSFER_LOCKED.get();
        defaultStoneworksAmount = COMMON_DEFAULT_STONEWORKS_AMOUNT.get();
        enableJeiCraftingTransfer = COMMON_ENABLE_JEI_CRAFTING_TRANSFER.get();
    }

    private static void bakeServer() {
        serverEnableAutoPickup = SERVER_ENABLE_AUTO_PICKUP.get();
        serverEnableAutoFeeding = SERVER_ENABLE_AUTO_FEEDING.get();
        serverEnableAutoSmelting = SERVER_ENABLE_AUTO_SMELTING.get();
        serverEnableCompression = SERVER_ENABLE_COMPRESSION.get();
        serverEnableStoneGenerator = SERVER_ENABLE_STONE_GENERATOR.get();
        serverEnableStoneworks = SERVER_ENABLE_STONEWORKS.get();
        serverEnableChemicalStorage = SERVER_ENABLE_CHEMICAL_STORAGE.get();
        serverEnableObsidianGenerator = SERVER_ENABLE_OBSIDIAN_GENERATOR.get();
        serverEnableSpongeUpgrade = SERVER_ENABLE_SPONGE_UPGRADE.get();
        serverVoidFullItemsOnPickup = SERVER_VOID_FULL_ITEMS_ON_PICKUP.get();
        serverVoidFullFluidsOnSponge = SERVER_VOID_FULL_FLUIDS_ON_SPONGE.get();
        networkedStorageCompatibility = SERVER_NETWORKED_STORAGE_COMPATIBILITY.get();
        itemCapacityByTier = normalizeIntList(SERVER_ITEM_CAPACITY_BY_TIER.get(), DEFAULT_ITEM_CAPACITY_BY_TIER);
        fluidCapacityByTier = normalizeFluidCapacityByTier(SERVER_FLUID_CAPACITY_BY_TIER.get());
        energyCapacityByTier = normalizeIntList(SERVER_ENERGY_CAPACITY_BY_TIER.get(), DEFAULT_ENERGY_CAPACITY_BY_TIER);
        deepEnergyCapacityByTier = normalizeIntList(SERVER_DEEP_ENERGY_CAPACITY_BY_TIER.get(), DEFAULT_DEEP_ENERGY_CAPACITY_BY_TIER);
        energyTransferByTier = normalizeIntList(SERVER_ENERGY_TRANSFER_BY_TIER.get(), DEFAULT_ENERGY_TRANSFER_BY_TIER);
        deepEnergyTransferByTier = normalizeIntList(SERVER_DEEP_ENERGY_TRANSFER_BY_TIER.get(), DEFAULT_DEEP_ENERGY_TRANSFER_BY_TIER);
        dampNullTankCountByTier = normalizeIntList(SERVER_DAMPNULL_TANK_COUNT_BY_TIER.get(), DEFAULT_DAMPNULL_TANK_COUNT_BY_TIER);
        stoneGenerationRateByTier = normalizeIntList(SERVER_STONE_GENERATION_RATE_BY_TIER.get(), DEFAULT_STONE_GENERATION_RATE_BY_TIER);
        spongeAbsorbLimitByTier = normalizeIntList(SERVER_SPONGE_ABSORB_LIMIT_BY_TIER.get(), DEFAULT_SPONGE_ABSORB_LIMIT_BY_TIER);
    }

    private static int tierValue(int[] configured, DeepNullTier tier) {
        int index = Math.max(0, Math.min(configured.length - 1, tier.id()));
        return configured[index];
    }

    private static ForgeConfigSpec.ConfigValue<List<? extends Integer>> integerListConfig(
            ForgeConfigSpec.Builder builder, String name, final int[] defaults, String comment) {
        return builder.comment(comment).defineListAllowEmpty(Collections.singletonList(name),
                () -> intList(defaults), DeepNullConfig::validateIntegerValue);
    }

    static List<Integer> intList(int[] values) {
        List<Integer> list = new ArrayList<Integer>(values.length);
        for (int value : values) list.add(value);
        return list;
    }

    /** Configs written with the pre-4.2 fluid defaults are moved to the current defaults. */
    public static int[] normalizeFluidCapacityByTier(List<? extends Integer> configured) {
        int[] normalized = normalizeIntList(configured, DEFAULT_FLUID_CAPACITY_BY_TIER);
        if (Arrays.equals(normalized, LEGACY_DEFAULT_FLUID_CAPACITY_BY_TIER)) return DEFAULT_FLUID_CAPACITY_BY_TIER.clone();
        return normalized;
    }

    static int[] normalizeIntList(List<? extends Integer> configured, int[] defaults) {
        int[] normalized = defaults.clone();
        if (configured == null || configured.isEmpty()) return normalized;
        int limit = Math.min(TIER_COUNT, configured.size());
        for (int index = 0; index < limit; index++) {
            Integer value = configured.get(index);
            if (value != null) normalized[index] = Math.max(0, value);
        }
        return normalized;
    }

    private static boolean validateIntegerValue(Object value) {
        return value instanceof Number;
    }

    /** Whether docked slots report their stored amount minus what the extraction setting keeps. */
    public static boolean networkedStorageCompatibility() {
        return networkedStorageCompatibility;
    }

    /** For regression checks: switches the option without touching the config file. Not saved. */
    public static void setNetworkedStorageCompatibilityForTests(boolean enabled) {
        networkedStorageCompatibility = enabled;
    }
}
