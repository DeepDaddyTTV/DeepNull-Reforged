# Config and Settings

DeepNull Reforged exposes client, common, and server config groups so players and pack authors can tune both quality-of-life behavior and balance.

## Config Scope

- **Client**: visual options, HUD behavior, control preferences, and local integration hints
- **Common**: default values written into newly created Nulls
- **Server**: gameplay toggles, upgrade enable flags, and tier balance values

> [!edition fabric-1.16.5]
> Fabric 1.16.5 doesn't have these settings: `invertDampNullInteraction`, `showGuideMeHint`, `uiTheme`, `enableCraftingTweaksReturnIntegration`, `enableJeiCraftingTransfer`, `disableTagMatching`, `tagBlacklist`, `tagWhitelist`, `enableChemicalStorage`, `dockGeneratorBufferSize`, `spongeRangeWidthByTier` and `spongeRangeHeightByTier`.

## Client Settings

| Setting | What It Does |
| --- | --- |
| `showHud` | Enables the held-null HUD overlay. |
| `hudOffsetX` / `hudOffsetY` | Moves the HUD horizontally or vertically on screen. |
| `hudBackgroundOpacity` | Changes HUD background transparency. |
| `hudDisplayMs` | Controls how long the HUD remains visible after changes. |
| `enableShiftScrollSelection` | Allows `Shift + Scroll` to cycle selected DeepNull slots or DampNull tanks. |
| `invertDampNullInteraction` | Makes DampNulls behave like Mekanism tanks: right click opens the GUI, while `Shift + Right Click` handles fluid interaction. |
| `enableUpdateChecker` | Enables the release-check message that links to the mod download page. |
| `showGuideMeHint` | Shows the GuideME tooltip hint when GuideME is installed. |
| `animateDockedNulls` | Enables the dock hover and spin render animation. |
| `showFullDeepNullCounts` | Shows full stored numbers in the DeepNull GUI instead of compact `1.9K` / `2M` style values. |
| `uiTheme` | Look of the DeepNull screens: `LEGACY`, `VANILLA` or `VANILLA_DARK`. 4.3.0 draws `LEGACY` only and keeps your choice. From 5.0.0, all three themes draw, and the theme button at the bottom of the side rail switches it in game. New installs start on `VANILLA`; installs updated from an earlier version start on `LEGACY`. |
| `shortcutRailPosition` | (5.0.0) Where the shortcut key rail sits: `top`, `left`, `right` or `gap`. The arrow at the end of the rail moves it, and every screen remembers the choice. |

> [!edition 1.16.5]
> The `uiTheme` setting isn't on 1.16.5.

## Common Defaults

| Setting | What It Does |
| --- | --- |
| `defaultTransferLocked` | Sets the initial transfer-lock state for newly created Nulls. |
| `defaultAutoPickupEnabled` | Sets the starting auto-pickup state for new DeepNulls. |
| `defaultAutoFeedingEnabled` | Sets the starting Auto-Feeding state when that upgrade is installed. |
| `defaultAutoSmeltingEnabled` | Sets the starting Auto-Smelting state when that upgrade is installed. |
| `defaultStoneworksAmount` | Sets the initial Stoneworks monitor value for new DeepNulls. |
| `enableCraftingTweaksReturnIntegration` | When Crafting Tweaks clears a grid that JEI filled from a DeepNull, the ingredients go back into the DeepNull. |
| `enableJeiCraftingTransfer` | Lets JEI's transfer button pull ingredients out of carried DeepNulls into crafting grids. Set to `false` to leave crafting grids to JEI's own transfer. Takes effect the next time you join a world. |
| `replaceBlocksWithLegacy` | (From 5.0.0, `blocks` section.) Brings back the original Dock and Null Workbench: their old models, click shapes, placement and crafting recipes. Defaults to `false`. Set the same value on the server and every client, then restart. |

## Server Feature Toggles

| Setting | What It Does |
| --- | --- |
| `disabledItems` | (5.0.0, `items` section.) Turns DeepNull items off, for modpacks. A disabled item can't be crafted or found in chests, a disabled upgrade stops working, and Nulls that already exist keep working. See [Modpacks](Modpacks). |
| `disableTagMatching` | Turns off dictionary-tag matching for DeepNull filters. |
| `tagBlacklist` | Blocks specific tags from being used for tag matching. |
| `tagWhitelist` | If populated, only listed tags are allowed for tag matching. |
| `enableAutoPickup` | Globally enables or disables automatic pickup into matching DeepNulls. |
| `enableAutoFeeding` | Enables or disables Auto-Feeding behavior. |
| `enableAutoSmelting` | Enables or disables Auto-Smelting behavior. |
| `enableCompression` | Enables or disables Basic and Advanced Compression behavior. |
| `enableStoneworks` | Enables or disables Stoneworks processing. |
| `enableStoneGenerator` | Enables or disables DampNull Stone Generator output. |
| `enableObsidianGenerator` | Enables or disables DampNull Obsidian Generator output. |
| `enableSpongeUpgrade` | Enables or disables the DampNull Sponge Upgrade. |
| `voidFullItemsOnPickup` | If enabled, DeepNull auto-pickup will still absorb and void matching items when the matching stored slot capacity is already full. A slot's own Void Above number works either way. |
| `voidFullFluidsOnSponge` | If enabled, the Sponge Upgrade will still absorb and void matching fluids when the matching tank is already full. |
| `enableChemicalStorage` | Enables or disables Mekanism chemical storage and transfer support. |
| `dockGeneratorBufferSize` | Sets the hidden dock output buffer size used by generator DampNulls. |
| `networkedStorageCompatibility` | Networked storage compatibility. On by default: AE2, Refined Storage, hoppers and other automation see each docked slot as its stored amount minus what the slot's extraction setting keeps, so 64 Cobblestone on Keep 1 shows as 63 and kept items are never listed. Turn it off to show the full stored amount. Automation still only takes what the extraction setting allows. |
| `allowDampNullInRecipes` | On by default: a DampNull whose selected tank holds at least 1000 mB of a fluid with a bucket counts as that filled bucket in shaped and shapeless crafting recipes, and comes back with 1000 mB drained. Turn it off if it conflicts with another mod's recipes. |
| `lootInChests` | From 5.0.0. On by default: structure chests can hold DeepNull Panels and empty DeepNulls and DampNulls up to MK III. Early panels and plain Nulls turn up in dungeons, mineshafts and temples; better panels and MK II/III Nulls in strongholds, mansions, buried treasure, ancient cities, End cities and bastions. |
| `lootChanceMultiplier` | From 5.0.0. Multiplies every chance of finding DeepNull loot in a chest (default 1.0, 0 to 20). |
| `enableRareNullCrafting` | From 5.0.0. Lets the Null Workbench make, restyle and reset the rare Nulls. Off by default: they are only found in structure chests, and the Workbench can only add or remove their trim. |
| `controller.baseRange` | (5.0.0) How far a Null Controller reaches with no Range Upgrade, in blocks out from the controller. Default 8. |
| `controller.rangeByTier` | (5.0.0) Reach with each Range Upgrade, Redstone to Emerald. Default 16, 24, 32, 48, 64, 128. |
| `controller.maxRange` | (5.0.0) Upper limit on any controller's reach. Default 128. |
| `controller.memberCap` | (5.0.0) How many docks one controller can link. Default 64. |

## Tier Value Arrays

These server settings are read in tier order:

`Redstone, Lapis, Iron, Gold, Diamond, Emerald, Creative`

| Setting | What It Controls |
| --- | --- |
| `itemCapacityByTier` | DeepNull item capacity per slot. Default 256, 1,024, 4,096, 8,192, 16,384, then 2,147,483,647 for Emerald and Creative. A list still set to the defaults from before 5.0.0 (128, 512, 1,152, 2,048, 3,200) changes to the new ones; to keep the old sizes, change any one number slightly. |
| `fluidCapacityByTier` | DampNull fluid capacity per tank. |
| `energyCapacityByTier` | FE capacity for the Energy Upgrade. |
| `deepEnergyCapacityByTier` | FE capacity for the Deep Energy Upgrade. |
| `energyTransferByTier` | FE transfer rate for the Energy Upgrade. |
| `deepEnergyTransferByTier` | FE transfer rate for the Deep Energy Upgrade. |
| `dampNullTankCountByTier` | Number of DampNull tanks per tier. |
| `stoneGenerationRateByTier` | Stone Generator output rate per tier. |
| `spongeAbsorbLimitByTier` | Legacy setting kept for compatibility. Sponge now absorbs all visible source blocks in range. |
| `spongeRangeWidthByTier` | Horizontal Sponge Upgrade box size by tier. |
| `spongeRangeHeightByTier` | Vertical Sponge Upgrade box size by tier. |
