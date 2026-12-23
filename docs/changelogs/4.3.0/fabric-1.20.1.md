<!-- tag: v4.3.0-fabric-1.20.1 | date: 2026-12-14 -->

Feature release for Minecraft `1.20.1` on Fabric.

## What's New

- Added the shortcut rail to the DeepNull and DampNull screens: Swap, Merge, Clear, Select and Cycle. Hold a shortcut's key and click, or click its chip to keep it on. The rail shows the keys you have bound, and can sit at the top, left, right or in the gap.
- Added an extraction editor for setting how much each slot keeps, with presets, custom amounts, Apply All and Undo. Middle-click a filled slot to open it, or Ctrl+Middle-click to open it with Apply All on.
- Added DeepNull Sorting: middle-click an empty slot to sort.
- Added a scrollable Info panel to the DeepNull and DampNull screens.
- All the screen shortcut keys can now be changed under Options > Controls > Key Binds, in a new DeepNull Reforged category.
- Moving a slot with the arrow keys now uses Tab+Arrow instead of Alt+Arrow.
- Added Auto-Export to the Docking Station: the dock pushes the docked Null's stored items (or a DampNull's fluids), energy and generator output into touching blocks on its own, leaving what each slot keeps. Shift-right-click it with an empty hand to turn it on or off. Hoppers, pipes and storage buses can pull from a dock either way.
- Toggle Transfer Lock now defaults to N.
- The shortcut rail now remembers where you put it.
- Placing AE2 cables or parts from a Null now shows AE2's ghost placement preview, as holding the item does.
- Clear now asks first. A prompt names exactly what will be destroyed before a slot or tank is voided.
- Ender Upgrades now link to shared channels. A linked card carries its own channel, so removing it no longer leaves a copy behind. Copy a linked card onto a blank Ender Upgrade in the Null Workbench to link several Nulls to one channel. Right-click the Ender slot to Unlink and return the contents. Linked cards glow, and Advanced Tooltips show the channel code.
- Docking Stations can now be placed on floors, walls and ceilings. The docked Null turns slowly like a globe around the dock's axis.
- Install an upgrade quickly: right-click with an upgrade in your off-hand and the Null in your main hand, or shift-right-click a docked Null with the upgrade. An upgrade that doesn't fit does nothing and stays in your hand.
- Added AE2 shift-click transfer. Shift-right-click a powered ME terminal, ME Chest or ME Interface to move items to and from the whole network.
- Added Trinkets support: a Null can be worn in a Trinkets belt or back slot and keeps working while worn.
- Added EMI and REI crafting transfer, alongside JEI.
- Stoneworks can now make clay, using 250 mB of water per block from a carried DampNull or a docked DampNull touching the dock.
- Number keys now swap items with docked Null slots.
- Shift-click in the Null Workbench now fills the tab you have open.
- Added a config option to turn off JEI crafting transfer.

## Fixes

- Fixed an item duplication bug with the Ender Upgrade. Removing a linked card left a copy of the linked storage in the Null, so the same items existed in two places.
- Fixed a fluid duplication bug with carried DampNulls. Tanks and machines draining or filling a held DampNull changed a copy instead of the DampNull itself, so fluid could be duplicated or lost.
- Fixed a fluid duplication bug with Ender-linked docked DampNulls. Pipes and machines that test a transfer before making it could create or delete fluid on the channel.
- Fixed a fluid duplication bug when clicking a DampNull tank with a stack of buckets.
- Fixed an item duplication bug when auto-pickup filled a nearly full Null with `voidFullItemsOnPickup` turned off. The Null took what fit, and the whole stack still went into your inventory.
- Fixed picked-up items spilling into a second slot of a Null with a Filter Upgrade once their slot was full. The extra is now voided when "Void full items on pickup" is on, or goes to your inventory when it is off.
- Fixed JEI's + button in the Null Workbench putting blank copies of items in the grid, which could wipe a Null's contents, name or upgrades when making a DampNull.
- Fixed every way of taking items out of a Null, including the dock screen, shift-click, number keys and hoppers or pipes on a dock, so each one leaves the slot's keep amount behind.
- Fixed AE2 showing a docked Null's full stored amount. They now show what they can actually take: 64 Cobblestone on Keep 1 shows as 63. Servers can turn this off with the `networkedStorageCompatibility` option.
- Fixed hoppers, pipes and pumps feeding a dock starting a new slot or tank before filling the one that already holds that item or fluid.
- Fixed slots forgetting their extraction setting when they empty.
- Fixed switching directly between a DampNull and a DeepNull while a screen is open, which could leave stale state or crash.
- Fixed the Null Workbench DampNull craft wiping the Null. It now refuses a Null that holds anything, and keeps the Null's upgrades and name. Upgrades a DampNull can't hold, such as a Filter Upgrade, come out of the output slot one at a time after you take the DampNull, and a linked Ender Upgrade keeps its channel. Breaking the Workbench drops anything still waiting.
- Fixed the style Reset in the Null Workbench not returning the style item.
- Fixed shift-right-clicking a dock with an item in hand not taking the Null out.
- Fixed mining a Docking Station losing its stored Null or generator buffer. Both now drop with the dock.
- Fixed Ctrl+Q on a storage slot throwing more than one stack, or ignoring the slot's keep amount.
- Fixed the Info tab showing an old extraction setting after it was changed.
- Fixed docked Nulls' contents spinning when docked animations are turned off.
- Fixed the Docking Station outline to follow the dock and the docked Null. Clicks in the open corners around a docked Null now reach the block behind it.
- Fixed layout problems at GUI scale 3, including the rail, long titles, the Info panel, the Null Workbench tabs and the Unlink button.
- Fixed long upgrade descriptions and the empty upgrade slot hint running off screen.
- Fixed JEI's item list overlapping the side tabs on DeepNull and DampNull screens.
- Fixed linked Null views hiding slot 0.
- Fixed the tick rate lag caused when storage and automation mods access a docked Null's inventory. Docks and their capabilities no longer read the whole Null on every tick or check.
- Improved performance when carrying and rendering Nulls with large amounts stored.
- Fixed items not going into Filter slots when placed from your inventory.
- Fixed an empty Whitelist filter letting every item through. It now lets nothing through until items are added.
- Fixed the Stoneworks amount box, whose number couldn't be read.
- A new Filter upgrade now starts as an empty Blacklist, so it no longer blocks everything until you add items.
- Fixed Shift + Right-click transfers with the AE2 ME Chest, terminals and ME Interface placing the Null's block instead. An unpowered terminal or ME Chest now refuses.
- Fixed tooltips drawing over the Clear confirmation prompt on DeepNull and DampNull screens.
- Shift + Right-click on AE2 blocks that aren't terminals, ME Chests or interfaces now places the Null's block as normal.
- In the Null Workbench Style tab, taking the Null from the output preview now applies the chosen style. Taking it from the input slot returns it unstyled.
- Hoppers, pipes and storage mods can now reach the Null Workbench, from either half.
- Fixed DampNulls deleting fluid sources they couldn't store. Modded fluids such as honey or chocolate are now stored like water, and a source that can't be stored stays in the world.
- Fixed DampNulls replacing the clicked block when placing fluid. Like a bucket, they now place on the clicked face, so grass, snow and modded fluid blocks are left alone. Waterloggable blocks still fill in place.
- Fixed a DampNull refusing a fluid it already holds once that tank is full, or starting a second tank of the same fluid. With `voidFullFluidsOnSponge` on (the default), it tops up the matching tank and voids the rest. A fluid it doesn't hold still needs a free tank.
- Fixed the JEI info pages listing outdated per-slot amounts for each DeepNull tier.
- Fixed the update checker looking for new versions in the old repository.
- Fixed keys typed into the Extract Limit or Stoneworks amount box acting on the screen: numbers swapped the hovered slot with the hotbar, and "e" closed the Null. Typing in the Null Workbench colour boxes no longer closes the screen on "e" or swaps slots either.
- Fixed the Stoneworks amount box keeping focus after typing an amount. Enter or a click elsewhere now lets go of it.
- Fixed clicks on the Extract Limit editor's empty space acting on the Null slot underneath it. A click outside the editor now only closes it.
- Fixed an Auto-Export dock taking energy back from batteries that push to their neighbours, so neither filled. The dock takes no energy in while Auto-Export is on.
- Fixed a crash when opening the inventory with EMI 1.0.
- Fixed a Null made with /give or /item showing no HUD or placement preview until it was first used.
- Fixed the shortcut rail and Info panel covering the EMI and REI item lists, where a click could go through to the list.

## Compatibility

- Supports Minecraft `1.20.1` on Fabric, with Fabric API.
- Optional support for JEI, EMI, REI, Trinkets and AE2.
- Clients and servers must both run 4.3.0, because the screen network messages changed.
- Existing Ender Upgrade links convert to channels the first time they're used. Cards linked to the same dock share one channel.
- Existing Docking Stations load as floor docks.

## Notes

- This is the last major release for Minecraft 1.20.1. Bug fixes and optimizations may still follow.
- The wiki has moved to [deepdaddyttv.github.io/DeepNull-Reforged](https://deepdaddyttv.github.io/DeepNull-Reforged/) and covers every loader and Minecraft version.
- Reusing the last card on an Ender channel without a Null holding the same contents voids them. The wiki explains how to avoid this, and this will be further refined in a future update.
