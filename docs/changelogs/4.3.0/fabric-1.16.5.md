<!-- tag: v4.3.0-fabric-1.16.5 | date: 2026-12-14 -->

Feature release for Minecraft `1.16.5` on Fabric. This is the first Fabric build for 1.16.5. It brings this version up to 4.3.0, the same as the other loaders.

## What's New

- DeepNull Reforged now runs on Fabric for Minecraft 1.16.5, with the same items, upgrades and screens as the Forge 1.16.5 build.
- Added the Null Workbench, with Craft, Sync and Style tabs. Craft makes Nulls, panels and DampNulls. Sync backs up and restores a Null's settings. Style sets frame and glass colours. Shift-click fills the tab you have open.
- Added an Upgrades screen to every Null, plus the Filter, Stoneworks and Bucket upgrades.
- Added the DampNull tank screen. Click a tank with a bucket to pour it in. Shift-right-click the air to open it.
- Added the shortcut rail to the DeepNull and DampNull screens: Swap, Merge, Clear, Select and Cycle. Hold a shortcut's key and click, or click its chip to keep it on. The rail shows the keys you have bound, and remembers where you moved it.
- Added an extraction editor for setting how much each slot keeps, with presets, custom amounts, Apply All and Undo. Middle-click a filled slot to open it, or Ctrl+Middle-click to open it with Apply All on.
- Added DeepNull Sorting: middle-click an empty slot to sort.
- Added a scrollable Info panel to the DeepNull and DampNull screens.
- Toggle Transfer Lock defaults to N.
- All the screen shortcut keys can be changed under Options > Controls, in a DeepNull Reforged category.
- Moving a slot with the arrow keys uses Tab+Arrow.
- Added Shift+Right-click transfers between a Null and the block you click, with transfer modes and a Transfer Lock.
- Added Auto-Export to the Docking Station: the dock pushes energy, stored items and fluids into touching blocks on its own, leaving each slot's keep amount behind. Shift-right-click it with an empty hand to turn it on or off. Hoppers and pipes can pull from a dock either way.
- Clear now asks first. A prompt names exactly what will be destroyed before a slot or tank is voided.
- Ender Upgrades link to shared channels. A linked card carries its own channel. Copy a linked card onto a blank Ender Upgrade in the Null Workbench to link several Nulls to one channel. Right-click the Ender slot to Unlink and return the contents. Linked cards glow, and Advanced Tooltips show the channel code.
- Docking Stations can be placed on floors, walls and ceilings. The docked Null turns slowly like a globe around the dock's axis.
- Install an upgrade quickly: right-click with an upgrade in your off-hand and the Null in your main hand, or shift-right-click a docked Null with the upgrade. An upgrade that doesn't fit does nothing and stays in your hand.
- Stoneworks can make clay, using 250 mB of water per block from a carried DampNull or a docked DampNull touching the dock.
- Number keys swap items with docked Null slots.
- Added Roughly Enough Items support: Null Workbench recipe pages with the + transfer button, crafting pages, and info pages for each Null tier.
- Large counts in Null screens are shortened (for example 1.2K). Turn `showFullDeepNullCounts` on to see the full number.
- Added an update checker, which can be turned off with `enableUpdateChecker`.

## Fixes

- Fixed an item duplication bug when auto-pickup filled a nearly full Null with `voidFullItemsOnPickup` turned off.
- Fixed every way of taking items out of a Null, including the dock screen, shift-click, number keys and hoppers or pipes on a dock, so each one leaves the slot's keep amount behind.
- Fixed hoppers and pipes feeding a dock starting a new slot or tank before filling the one that already holds that item or fluid.
- Fixed slots forgetting their extraction setting when they empty.
- Fixed the Null Workbench DampNull craft wiping the Null. It now refuses a Null that holds anything, and keeps the Null's upgrades and name. Upgrades a DampNull can't hold, such as a Filter Upgrade, come out of the output slot one at a time after you take the DampNull. A Linked Ender Upgrade comes back still on its channel.
- Fixed the style Reset in the Null Workbench not returning the style item.
- Fixed shift-right-clicking a dock with an item in hand not taking the Null out.
- Fixed mining a Docking Station losing its stored Null.
- Fixed the Info tab showing an old extraction setting after it was changed.
- Fixed the Docking Station outline to follow the dock and the docked Null.
- Fixed long upgrade descriptions and the empty upgrade slot hint running off screen.
- Fixed REI's item list overlapping the side tabs on DeepNull and DampNull screens.
- A DampNull picking up a fluid it already holds only tops up that tank. Once the tank is full the fluid is voided, even if other tanks are free, so it never starts a second tank. Pipes filling a DampNull still use free tanks.
- A new Filter upgrade starts as an empty Blacklist, so it doesn't block everything until you add items. An empty Whitelist lets nothing through.
- In the Null Workbench Style tab, taking the Null from the output preview applies the chosen style. Taking it from the input slot returns it unstyled.
- Fixed a client crash when right-clicking with a DampNull.
- Fixed DampNulls deleting fluid sources they couldn't store. A source that can't be stored stays in the world, and aiming at one does nothing instead of placing fluid.
- Fixed DampNulls placing fluid somewhere other than the block you aimed at, and replacing the clicked block. Like a bucket, they now place on the clicked face, so grass, snow and modded fluid blocks are left alone. Waterloggable blocks still fill in place.
- Typing in the Extract Limit, Stoneworks amount or Style colour boxes no longer acts on the screen. Enter or a click elsewhere lets go of the Stoneworks amount box, and Escape closes the screen.
- Fixed an Auto-Export dock and a battery that sends energy to its neighbours handing energy back and forth. The dock takes no energy in while Auto-Export is on.
- Fixed clicks on the Extract Limit editor reaching the slot underneath. A click outside the editor now only closes it.
- Fixed the tier info text listing outdated per-slot amounts.
- Fixed the update checker looking for new versions in the old repository.

## Compatibility

- Supports Minecraft `1.16.5` on Fabric, with Java 8 or newer.
- Needs Fabric API `0.42.0+1.16` or newer (it has the Transfer API that pipes and hoppers use).
- Forge Config API Port is bundled. Team Reborn Energy is used for energy (1 E = 1 FE).
- Roughly Enough Items 5.x is optional.
- Clients and servers must both run 4.3.0.

## Notes

- This is the last major release for Minecraft 1.16.5. Bug fixes and optimizations may still follow.
- Not available on Fabric 1.16.5: Trinkets (no version of Trinkets for 1.16.5 works with the Fabric API this build needs), and AE2, Refined Storage, JEI and Mekanism, which have no Fabric 1.16.5 builds.
- The wiki is at [deepdaddyttv.github.io/DeepNull-Reforged](https://deepdaddyttv.github.io/DeepNull-Reforged/) and covers every loader and Minecraft version.
- Reusing the last card on an Ender channel without a Null holding the same contents voids them. The wiki explains how to avoid this, and this will be further refined in a future update.
