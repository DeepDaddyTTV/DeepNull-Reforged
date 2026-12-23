<!-- tag: v4.3.0-forge-1.16.5 | date: 2026-12-14 -->

Feature release for Minecraft `1.16.5` on Forge. It brings this version up to 4.3.0, the same as the other loaders.

## What's New

- Added the Null Workbench, with Craft, Sync and Style tabs. Craft makes Nulls, panels and DampNulls. Sync backs up and restores a Null's settings. Style sets frame and glass colours. Shift-click fills the tab you have open.
- Added an Upgrades screen to every Null, plus the Filter, Stoneworks and Bucket upgrades.
- Added the DampNull tank screen. Click a tank with a bucket to pour it in. Shift-right-click the air to open it.
- Added the shortcut rail to the DeepNull and DampNull screens: Swap, Merge, Clear, Select and Cycle. Hold a shortcut's key and click, or click its chip to keep it on. The rail shows the keys you have bound, and its position (top, left, right or in the gap) is remembered for every Null screen.
- Added an extraction editor for setting how much each slot keeps, with presets, custom amounts, Apply All and Undo. Middle-click a filled slot to open it, or Ctrl+Middle-click to open it with Apply All on.
- Added DeepNull Sorting: middle-click an empty slot to sort.
- Added a scrollable Info panel to the DeepNull and DampNull screens.
- All the screen shortcut keys can be changed under Options > Controls, in a DeepNull Reforged category.
- Moving a slot with the arrow keys uses Tab+Arrow.
- Added Shift+Right-click transfers between a Null and the block you click, with transfer modes and a Transfer Lock (`N` by default).
- Added Auto-Export to the Docking Station: the dock pushes energy and the docked Null's stored items into touching blocks on its own, never past a slot's extraction setting. Shift-right-click it with an empty hand to turn it on or off. Hoppers, pipes and storage buses can pull from a dock either way.
- Clear now asks first. A prompt names exactly what will be destroyed before a slot or tank is voided.
- Ender Upgrades link to shared channels. A linked card carries its own channel, so removing it no longer leaves a copy behind. Copy a linked card onto a blank Ender Upgrade in the Null Workbench to link several Nulls to one channel. Right-click the Ender slot to Unlink and return the contents. Linked cards glow, and Advanced Tooltips show the channel code.
- Docking Stations can be placed on floors, walls and ceilings. The docked Null turns slowly like a globe around the dock's axis.
- Install an upgrade quickly: right-click with an upgrade in your off-hand and the Null in your main hand, or shift-right-click a docked Null with the upgrade. An upgrade that doesn't fit does nothing and stays in your hand.
- Stoneworks can make clay, using 250 mB of water per block from a carried DampNull or a docked DampNull touching the dock.
- Number keys swap items with docked Null slots.
- Added the Chemical Upgrade for DampNulls: with Mekanism installed, a DampNull tank can hold a gas instead of a fluid. Shift + Right-click a Mekanism tank to take its gas: a gas you already hold tops up its tank, and a new gas goes into the selected empty tank or the first empty one. Servers can turn this off with `enableChemicalStorage`.
- Added JEI support: Null Workbench recipe pages with the + transfer button, and JEI's + button can take crafting ingredients from a carried Null. Turn that off with `enableJeiCraftingTransfer`.
- Large counts in Null screens are shortened (for example 1.2K). Turn `showFullDeepNullCounts` on to see the full number.
- Added an update checker, which can be turned off with `enableUpdateChecker`.

## Fixes

- Fixed an item duplication bug with the Ender Upgrade. Removing a linked card left a copy of the linked storage in the Null, so the same items existed in two places.
- Fixed an item duplication bug when auto-pickup filled a nearly full Null with `voidFullItemsOnPickup` turned off. The Null took what fit, and the whole stack still went into your inventory.
- Picked-up items that overflow a full slot never start a second slot, with or without a Filter Upgrade. The overflow is voided with `voidFullItemsOnPickup` on, or goes to your inventory with it off.
- Fixed every way of taking items out of a Null, including the dock screen, shift-click, number keys and hoppers or pipes on a dock, so each one leaves the slot's keep amount behind.
- Fixed AE2 showing a docked Null's full stored amount. It now shows what it can actually take: 64 Cobblestone on Keep 1 shows as 63. Servers can turn this off with the `networkedStorageCompatibility` option.
- Fixed hoppers and pipes feeding a dock starting a new slot or tank before filling the one that already holds that item or fluid.
- Fixed slots forgetting their extraction setting when they empty.
- Fixed the Null Workbench DampNull craft wiping the Null. It now refuses a Null that holds anything, and keeps the Null's name and the upgrades a DampNull can hold. Upgrades it can't hold, such as a Filter Upgrade, come out of the output slot one at a time after you take the DampNull, and a linked Ender Upgrade comes back still on its channel.
- Fixed the style Reset in the Null Workbench not returning the style item.
- Fixed shift-right-clicking a dock with an item in hand not taking the Null out.
- Fixed the Info tab showing an old extraction setting after it was changed.
- Fixed the Docking Station outline to follow the dock and the docked Null.
- Fixed long upgrade descriptions and the empty upgrade slot hint running off screen.
- Fixed the extraction amount box showing "Do not extract" again after reopening a screen.
- A new Filter upgrade now starts as an empty Blacklist, so it no longer blocks everything until you add items. An empty Whitelist lets nothing through.
- Shift + Right-click on AE2 and Refined Storage blocks that aren't an ME Chest or an interface (drives, controllers, cells and so on) now places the Null's block as normal.
- In the Null Workbench Style tab, taking the Null from the output preview now applies the chosen style. Taking it from the input slot returns it unstyled.
- Fixed DampNulls deleting fluid sources they couldn't store. Modded fluids such as honey or chocolate are now stored like water, and a source that can't be stored stays in the world. Aiming at one does nothing instead of placing fluid.
- Fixed DampNulls placing fluid somewhere other than the block you aimed at, and replacing the clicked block. Like a bucket, they now place on the clicked face, so grass, snow and modded fluid blocks are left alone. Waterloggable blocks still fill in place.
- Fixed the JEI info pages listing outdated per-slot amounts for each DeepNull tier.
- Fixed the update checker looking for new versions in the old repository.

## Compatibility

- Supports Minecraft `1.16.5` on Forge `36` or newer, with Java 8.
- JEI 7.6 or newer is optional. Mekanism 10.1 or newer is optional (gases only; no infuse types, pigments or slurries).
- Clients and servers must both run 4.3.0, because the screen network messages changed.
- Existing Ender Upgrade links convert to channels the first time they're used.
- Existing Docking Stations load as floor docks.

## Notes

- This is the last major release for Minecraft 1.16.5. Bug fixes and optimizations may still follow.
- Not on Forge 1.16.5: AE2 and Refined Storage network transfers (terminals and grids). The ME Chest and interfaces take items like any other inventory.
- The wiki is at [deepdaddyttv.github.io/DeepNull-Reforged](https://deepdaddyttv.github.io/DeepNull-Reforged/) and covers every loader and Minecraft version.
- Reusing the last card on an Ender channel without a Null holding the same contents voids them. The wiki explains how to avoid this, and this will be further refined in a future update.
