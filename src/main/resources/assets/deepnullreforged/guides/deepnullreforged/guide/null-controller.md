---
navigation:
  title: Null Controller
  icon: deepnullreforged:null_controller
  parent: items.md
  position: 33
item_ids:
  - deepnullreforged:null_controller
  - deepnullreforged:controller_range_upgrade_redstone
  - deepnullreforged:controller_range_upgrade_lapis
  - deepnullreforged:controller_range_upgrade_iron
  - deepnullreforged:controller_range_upgrade_gold
  - deepnullreforged:controller_range_upgrade_diamond
  - deepnullreforged:controller_range_upgrade_emerald
  - deepnullreforged:controller_ender_upgrade
---

# Null Controller

<Column alignItems="center" fullWidth={true}>
  <BlockImage id="deepnullreforged:null_controller" />
</Column>

The Null Controller links Docking Stations around it and works them as one storage. Hoppers, pipes, AE2 and Refined Storage can use the controller instead of each dock, and you can open any linked Null from the controller screen.

## Linking Docks

- Placing a controller looks for Docking Stations in its range. Nothing joins on its own: open the controller and press **+** on a dock to link it, or **×** to unlink it. Press **Rescan** after you place more docks
- A dock belongs to one controller at a time. A dock whose controller is gone can be linked again
- The base range is 8 blocks in every direction. Range Upgrades raise it to 16, 24, 32, 48, 64 or 128 blocks (Redstone, Lapis, Iron, Gold, Diamond, Emerald). Each distance can be changed in the server config
- The server config also caps how many docks one controller can link (64 by default)
- Carried Nulls never join a controller. The controller doesn't keep chunks loaded, so a dock in an unloaded chunk shows as Unloaded until its chunk loads again

## Storage

- Items, fluids and energy (from Nulls with an Energy Upgrade) go through the controller as if it were one big Null
- New items go first to a Null that already holds them. After that they go by priority, then to the nearest dock. Change a dock's priority with **-** and **+** (Shift changes it by 10)
- Taking items out follows each slot's extraction setting, the same as at the dock. The arrow button on each row stops the controller from taking anything out of that Null, so it only fills it
- Two docks on the same Ender channel count once

## Controller Screen

- Click an active row to open that Null, even when its dock is out of your reach. It stays open while you stand near the controller and the dock stays linked and in range. **Back** returns to the list
- Shift-click a row to give it a name
- **Access** sets who can use the controller: Private (only the owner), Members (the owner and their FTB Teams team, when FTB Teams is installed) or Public (anyone). Only the owner can change it
- Breaking the controller keeps its upgrades inside the dropped block

## Crafting

See JEI or GuideME for the current recipes. The Controller recipe uses a DeepNull of any tier, which comes back in the grid with everything in it, like a bucket.
