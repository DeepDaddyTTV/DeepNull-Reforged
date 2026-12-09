---
navigation:
  title: Docking Station
  icon: deepnullreforged:deepnull_dock
  parent: items.md
  position: 30
item_ids:
  - deepnullreforged:deepnull_dock
---

# Docking Station

<Column alignItems="center" fullWidth={true}>
  <BlockImage id="deepnullreforged:deepnull_dock" />
</Column>

The Docking Station holds one DeepNull or DampNull and exposes it to automation.

## Capabilities

- Item automation for docked DeepNulls
- Automation can always see what's stored and put things in, but only takes things out while Auto-Export is on. It leaves behind what each slot's extraction setting keeps: Keep 1 leaves one item, so a docked Stoneworks Null never runs dry
- Fluid automation for docked DampNulls
- Energy automation for docked DeepNulls with an Energy or Deep Energy Upgrade. With Auto-Export on, the dock also pushes energy into touching blocks that accept it, up to the Null's transfer rate per block each tick. Other Docking Stations are skipped.

## Placement

Place the Docking Station on a floor, a wall or a ceiling, the same way as a button. The docked Null stands out from the cradle and turns around the dock's own axis, so on a ceiling it hangs upside down. The outline around a docked Null covers its spin but leaves the corners open, so you can click past it to the block behind.

## Notes

- Hoppers, pipes and storage buses can always put things in and take things out. They only take what each slot's extraction setting allows, and AE2 and Refined Storage show the stored amount minus what is kept (server config `networkedStorageCompatibility`, on by default)
- Auto-Export is the dock pushing out on its own: energy into touching blocks, and a generator DampNull's output into touching inventories. It is off by default and doesn't affect what other blocks can pull. Shift-right-click the Docking Station with an empty hand to toggle it
- Shift-right-click with an upgrade in hand to install it in the docked Null. An upgrade the Null can't take, or one whose slot is already filled, does nothing
- Shift-right-click with any other item in hand to retrieve the docked DeepNull or DampNull
- The dock's screen leaves each slot's extraction limit behind, the same as a Null in your hand
- Mining the Docking Station drops its stored Null and generator buffer as well as the dock itself
- Docked generator DampNulls use the dock buffer for generated item output
- Ender Upgrades can link to docked Nulls across dimensions

## Crafting

<RecipeFor id="deepnullreforged:deepnull_dock" fallbackText="See JEI for the current recipe." />

