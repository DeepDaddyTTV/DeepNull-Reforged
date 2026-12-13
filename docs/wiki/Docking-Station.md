# Docking Station

The Docking Station holds one DeepNull or DampNull and exposes it to automation.

## Capabilities

- Item automation for docked DeepNulls
- Fluid automation for docked DampNulls
- Energy automation for docked DeepNulls with Energy Upgrade
- Chemical automation for docked DampNulls with Chemical Upgrade

## Notes

- Place the Docking Station on a floor, a wall or a ceiling, like a button. It points out of the block you placed it on, and the docked Null turns around that axis
- The docked Null's outline is a cross that leaves the four corners open, so clicks there reach the block behind the dock
- Auto-Export is off by default. Shift-right-click the Docking Station with an empty hand to toggle it. Auto-Export makes the dock push energy, and the docked Null's stored items, into touching blocks on its own. Items never go past a slot's extraction setting, and other Docking Stations are skipped
- Hoppers, pipes and storage buses can always pull items, fluids and energy out of a docked Null, Auto-Export on or off, but never past a slot's extraction setting
- Automation and storage grids see each slot as its stored amount minus what it keeps, so 64 Cobblestone on Keep 1 shows as 63. The `networkedStorageCompatibility` server option turns this off to show the full amount
- Shift-right-click with an upgrade in hand to install it in the docked Null. An upgrade the Null can't take, or one whose slot is already filled, does nothing and stays in your hand
- Shift-right-click with any other item in hand to retrieve the docked DeepNull or DampNull
- The dock's screen leaves each slot's extraction limit behind, the same as a Null in your hand
- Docked generator DampNulls use the dock buffer for generated item output
- Shift-right-click a docked Null with an Ender Upgrade to put it on an Ender channel (see [Ender Upgrade](Ender-Upgrade))

## Crafting

See JEI or GuideME for the current recipe.
