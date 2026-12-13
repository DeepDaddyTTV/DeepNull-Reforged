# Docking Station

The Docking Station holds one DeepNull or DampNull and exposes it to automation.

## Capabilities

- Item automation for docked DeepNulls
- Hoppers, pipes and storage mods can always put things in and take things out, whether Auto-Export is on or off. They only take what each slot's extraction setting allows: Keep 1 leaves one item, so a docked Stoneworks Null never runs dry. Storage mods see the stored amount minus what is kept, so 64 Cobblestone on Keep 1 shows as 63 (server config `networkedStorageCompatibility`, on by default)
- Fluid automation for docked DampNulls
- Energy automation for docked DeepNulls with Energy Upgrade
- Chemical automation for docked DampNulls with Chemical Upgrade

## Placement

Place the Docking Station on a floor, a wall or a ceiling, the same way as a button. The docked Null stands out from the cradle and turns around the dock's own axis, so on a ceiling it hangs upside down. The outline around a docked Null covers its spin but leaves the corners open, so you can click past it to the block behind.

## Notes

- Auto-Export is the dock pushing out on its own: energy into touching blocks, and the docked Null's stored items (or a DampNull's fluids) into touching inventories, up to a stack or a bucket per neighbour every 8 ticks, leaving each slot's keep amount behind. While it is on, the dock takes no energy in. It is off by default and doesn't affect what other blocks can pull. Shift-right-click the Docking Station with an empty hand to toggle it
- Shift-right-click with an upgrade in hand to install it in the docked Null. An upgrade the Null can't take, or one whose slot is already filled, does nothing and stays in your hand
- Shift-right-click with any other item in hand to retrieve the docked DeepNull or DampNull
- The dock's screen leaves each slot's extraction limit behind, the same as a Null in your hand
- Docked generator DampNulls use the dock buffer for generated item output
- Shift-right-click a docked Null with an Ender Upgrade to put it on an Ender channel (see [Ender Upgrade](Ender-Upgrade))

## Crafting

See JEI or GuideME for the current recipe.
