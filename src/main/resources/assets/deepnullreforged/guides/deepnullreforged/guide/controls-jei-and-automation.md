---
navigation:
  title: Controls, JEI, and Automation
  icon: deepnullreforged:deepnull_dock
  position: 5
---

# Controls, JEI, and Automation

This page covers controls, transfer behavior, JEI, EMI and REI integration, and docking automation.

## Hotkeys

- open / close a DeepNull or DampNull from the hotbar
- cycle selected slot while held
- toggle transfer lock for the held null

## DeepNull Controls

- `Shift + Scroll`: cycle selected slot
- `Middle Click`: select a matching stored block when possible
- `Alt + Click`: set selected slot in the GUI
- `Alt + Arrow`: move items around in the GUI
- `Ctrl + Click`: cycle extraction mode
- A slot keeps its extraction mode and amount after it empties, so the next item put there gets the same limit
- `P + Click`: cycle placement mode
- Hold `Delete` and click a slot to clear it; a prompt names what will be destroyed and asks to confirm
- Right-click with the Null in your main hand and an upgrade in your off-hand to install the upgrade; an upgrade it can't take does nothing
- Taking items out (click, `Shift + Click`, `Ctrl + Q`, number keys), in your hand or in a dock, always leaves the slot's extraction limit behind

## DampNull Controls

- `Left Click`: select tank
- `Shift + Left Click`: clear tank (asks to confirm first)
- `Shift + Right Click`: transfer with compatible tanks when transfer is unlocked

## Transfer Lock

When transfer is unlocked:

- `Shift + Right Click` on a compatible inventory or tank tries to push contents into it
- if nothing can be pushed, it tries to pull matching contents back in
- a Refined Storage Grid, Crafting Grid, Pattern Grid or Interface counts as a target while its network is powered (cables, controllers, drives and other network blocks do nothing): the Null pushes into the network's storage, or refills the stacks and fluids it already holds from it
- if you are aiming at a normal block instead of a transfer target, normal placement still works
- if you are not aiming at a reachable block, `Shift + Right Click` opens the GUI

## Worn Nulls (Trinkets)

With Trinkets installed, DeepNulls and DampNulls fit the belt and back trinket slots. A worn Null:

- picks up items with Auto-Pickup, like one in your inventory
- runs its generators and charging
- shows on the HUD and answers the toggle and cycle hotkeys when you are not holding a Null
- opens with the open hotkey when there is no Null in your hotbar

Shift-scroll selection, pick-block and placing still need the Null in your hand.

## JEI Integration

JEI crafting transfer can use:

- the player inventory
- carried DeepNull contents

Supported targets include:

- the player `2x2` crafting grid
- vanilla crafting tables
- compatible modded crafting menus with a normal crafting matrix

EMI and REI fill the same grids the same way: their recipe fill button takes what it needs from your inventory and carried DeepNulls. With EMI, a fill the inventory can cover on its own, and crafting straight to the cursor or inventory, stay with EMI.

If this causes trouble with a modded crafting table, set `enableJeiCraftingTransfer` to `false` in the common config. JEI, EMI and REI then handle crafting grids on their own, and the Null Workbench keeps its JEI transfer.

## Docking Station

The docking station exposes:

- item storage
- fluid storage
- energy storage

That makes it useful with pipes, storage buses, tanks, and other standard NeoForge automation systems.

## Related Pages

- [Config and Settings](config-and-settings.md)
- [Docking Station](docking-station.md)
