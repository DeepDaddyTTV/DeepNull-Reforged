# Controls, JEI, and Automation

This page covers controls, transfer behavior, JEI integration, and docking automation.

## Hotkeys

- open or close a DeepNull or DampNull from the hotbar
- cycle selected slot while held
- toggle transfer lock for the held Null

## DeepNull Controls

- `Shift + Scroll`: cycle selected slot
- `Middle Click`: select a matching stored block when possible
- `Alt + Click`: set selected slot in the GUI
- `Alt + Arrow`: move items around in the GUI
- `Ctrl + Click`: cycle extraction mode
- `P + Click`: cycle placement mode
- `Delete + Click`: clear a slot. Clearing destroys the items, so a prompt names what will be destroyed: **Destroy** or `Enter` clears it, **Cancel**, `Esc` or a click outside keeps it.
- Every way of taking items out (clicking, `Shift + Click`, `Ctrl + Q`, number keys and the off-hand key) leaves the slot's extraction limit, in your hand or in a dock. A number-key swap gives you what the slot can give and puts the hotbar item into the Null.
- Right-click with a Null in your main hand and an upgrade in your off-hand to install the upgrade. An upgrade the Null can't take does nothing.

### Void Above

The **Void Above** box in a slot's Extract Limit window (middle-click an occupied slot) sets how many items the slot stores before it destroys more of them. Leave it empty to turn it off, and the slot fills to the tier's capacity as usual.

- More of that item is destroyed when you pick it up off the ground, and when a hopper, pipe or storage network pushes it into a docked DeepNull. This works whatever `voidFullItemsOnPickup` is set to.
- Items you put in by hand are never destroyed. The slot stops at the number and you keep the rest.
- A dock's own Pull sides, the Null Controller and refills from AE2 or Refined Storage stop at the number and leave the rest where it is.
- Setting it below what the slot already holds destroys nothing. The slot takes no more until it's below the number again.
- If another slot or another Null you carry stores the same item and has room, the item goes there first.
- Transfer Lock, turning auto-pickup off, and a filter that blocks the item all stop it from destroying anything.
- The number is used when you close the window, not while you type. A small red square in the slot shows that it has one.
- Like the other slot settings, it stays when the slot empties. A different item stored there later follows the same number.

Example: set cobblestone's slot to 64 and leave the others empty. You always keep one stack of cobblestone, and everything else fills up as far as it can.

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

## JEI Integration

JEI crafting transfer can use:

- the player inventory
- carried DeepNull contents

Supported targets include:

- the player `2x2` crafting grid
- vanilla crafting tables
- compatible modded crafting menus with a normal crafting matrix

If this causes trouble with a modded crafting table, set `enableJeiCraftingTransfer` to `false` in the common config. JEI then handles crafting grids on its own, and the Null Workbench keeps its JEI transfer.

The Null Workbench also has its own JEI recipe category for reduced-cost workbench recipes.

## Docking Station

The Docking Station exposes:

- item storage
- fluid storage
- energy storage

That makes it useful with pipes, storage buses, tanks, and other standard automation systems on Fabric.

Automation can always put things in and take things out, but only takes what each slot's extraction setting allows. Networked storage and hoppers see the stored amount minus what is kept. **Auto-Export** is separate: it makes the dock push energy and generator output into touching blocks on its own. It is off by default. Shift-right-click the dock with an empty hand to toggle it.

## Related Pages

- [Docking Station](Docking-Station)
- [Config and Settings](Config-and-Settings)
