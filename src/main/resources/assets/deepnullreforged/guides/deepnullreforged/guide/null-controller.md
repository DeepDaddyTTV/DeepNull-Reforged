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

![Diagram of a Null Controller linking Docking Stations within its range](images/ui/controller-network.png)

## Linking Docks

- Placing a controller looks for Docking Stations in its range. Nothing joins on its own: open the controller and press **+** on a dock to link it, or **×** to unlink it. Press **Rescan** after you place more docks
- A dock belongs to one controller at a time. A dock whose controller is gone can be linked again
- A controller only lists docks whose **Dock Access** allows it (see below)
- The base range is 8 blocks in every direction. Range Upgrades raise it to 16, 24, 32, 48, 64 or 128 blocks (Redstone, Lapis, Iron, Gold, Diamond, Emerald). Each distance can be changed in the server config
- The **Ender Range Upgrade** goes in the same Range slot and removes the limit: the controller links docks anywhere, in any dimension
- Holding a controller or a Range Upgrade shows the range as a green outline, with white boxes round the linked docks. The box button on the controller screen keeps the outline on and shows it through walls. Without the button, walls hide it. It works with shaders
- The server config also caps how many docks one controller can link (64 by default)
- Carried Nulls never join a controller. The controller doesn't keep chunks loaded, so a dock in an unloaded chunk shows as Unloaded until its chunk loads again

## Storage

- Items, fluids, energy (from Nulls with an Energy Upgrade) and Mekanism chemicals (from DampNulls with a Chemical Upgrade) go through the controller as if it were one big Null
- New items go first to a Null that already holds them. After that they go by priority, then to the nearest dock. Change a dock's priority with **-** and **+** (Shift changes it by 10)
- Taking items out follows each slot's extraction setting, the same as at the dock. The arrow button on each row stops the controller from taking anything out of that Null, so it only fills it
- Two docks on the same Ender channel count once

## Controller Screen


Shown in the Legacy Reimagined theme, the default from 5.0.0.

![Null Controller screen with numbered parts](images/ui/ui-controller.png)

1. **Dock list.** Every dock in range, with its Null, name, state and distance. Click an active row to open that Null.
2. **Rename** the docked Null.
3. **Priority.** - and + change it (Shift by 10). Higher numbers fill first.
4. **Extract switch.** Off means the controller only fills that Null and never takes from it.
5. **Unlink** (×). A dock that isn't linked shows **+** to link it.
6. **Range slot** for a Range Upgrade or the Ender Range Upgrade. The range is shown below.
7. **Card slot.** A linked Ender Upgrade here shows its channel's items so you can recover them.
8. **Rescan** after you place more docks.
9. **Access.** Private, Members or Public. Only the owner can change it.
10. **Outline.** Keeps the range outline showing.

- Click an active row to open that Null, even when its dock is out of your reach. It stays open while you stand near the controller and the dock stays linked and in range. **Back** returns to the list
- The pencil on a row renames the docked Null itself, the same as an anvil would. Enter saves, Esc cancels, and an empty name clears it
- **Access** sets who can use the controller: Private (only the owner), Members (the owner and their FTB Teams team, when FTB Teams is installed) or Public (anyone). Only the owner can change it
- Breaking the controller keeps its upgrades inside the dropped block

## Recovering an Ender Card

Put a linked Ender Upgrade in the **Card** slot to get at its channel's items, for example a card whose Null is gone. The list turns into the card's contents:

- Click an item to take a stack. Shift-click fills your inventory with it
- **Take All** moves everything you have room for into your inventory
- Pick a linked Null with the left and right arrow buttons and press **Move** to send the items into that Null instead
- Once the channel is empty, the card turns blank and can be used again. **Back** shows the dock list while the card stays in the slot

## Dock Access

Every docked Null has a **Dock Access** tab under Dock Sides. It decides which controllers can list and use that dock, and which players can open, take or break its Null at the dock:

- **Only me** (the default): only you and controllers you own
- **My team**: you, your FTB Teams team and all your controllers
- **Everyone**: any player, and any player's controller in range

The tab also shows the dock's owner (the player who placed it) and the controller it is linked to, with **Unlink**. Only the owner can change it. When you stop sharing a dock, it unlinks itself from a controller that may no longer use it, so your own controller can find it again. [Ender Upgrades](ender-upgrade.md) that other players linked at the dock stop working too, until you share it with them again. Docks placed before 5.0.0 have no owner and are open to everyone until someone sets their access, which makes that player the owner.

## Crafting

See JEI or GuideME for the current recipes. The Controller recipe uses a DeepNull of any tier, which comes back in the grid with everything in it, like a bucket.
