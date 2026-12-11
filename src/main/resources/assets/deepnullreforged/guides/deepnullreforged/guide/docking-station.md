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
- Hoppers, pipes and storage buses can always put things in and take things out, whether Auto-Export is on or off. They only take what each slot's extraction setting allows: Keep 1 leaves one item, so a docked Stoneworks Null never runs dry. AE2, Refined Storage and other automation see the stored amount minus what is kept, so 64 Cobblestone on Keep 1 shows as 63 (server config `networkedStorageCompatibility`, on by default)
- Fluid automation for docked DampNulls
- Energy automation for docked DeepNulls with an Energy or Deep Energy Upgrade (Team Reborn Energy on Fabric). With Auto-Export on, the dock also pushes energy into touching blocks that accept it, up to the Null's transfer rate per block each tick. Other Docking Stations are skipped.
- Chemical automation for docked DampNulls with the Chemical Upgrade, where Mekanism is available (see [Chemical Upgrade](chemical-upgrade.md))

## Placement

Place the Docking Station on a floor, a wall or a ceiling, the same way as a button. The docked Null stands out from the cradle and turns around the dock's own axis, so on a ceiling it hangs upside down.

The outline around a docked Null covers its spin but leaves the corners open, so you can click past it to the block behind.

## Notes

- Auto-Export is the dock pushing out on its own: energy and stored items into touching blocks, and a generator DampNull's output into touching inventories. It is off by default and doesn't affect what other blocks can pull. Shift-right-click the Docking Station with an empty hand to toggle it
- With Auto-Export on, a docked DeepNull pushes its stored items into touching inventories, up to 64 items per side every half second. Each slot's extraction setting still holds, so Keep 1 leaves one item and Keep All pushes nothing. Other Docking Stations are skipped
- Shift-right-click with an upgrade in hand to install it in the docked Null. An upgrade the Null can't take, or one whose slot is already filled, does nothing and stays in your hand
- Shift-right-click with any other item in hand to retrieve the docked DeepNull or DampNull
- The dock's screen leaves each slot's extraction limit behind, the same as a Null in your hand
- Mining the Docking Station drops its stored Null and generator buffer as well as the dock itself
- Docked generator DampNulls use the dock buffer for generated item output
- A docked DampNull holding water lets touching docked DeepNulls make clay with Stoneworks, using 250 mB of its water per block of clay
- Shift-right-click a docked Null with an Ender Upgrade to start an Ender channel; see [Ender Upgrade](ender-upgrade.md)

## Crafting

<RecipeFor id="deepnullreforged:deepnull_dock" fallbackText="See JEI for the current recipe." />
