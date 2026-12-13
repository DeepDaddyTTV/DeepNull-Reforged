# Controls, JEI, and Automation

This page covers controls, transfer behavior, JEI integration, and docking automation.

## Hotkeys

- open or close a DeepNull or DampNull from the hotbar
- cycle selected slot while held
- toggle transfer lock for the held Null (`N` by default)

## DeepNull Controls

- `Shift + Scroll`: cycle selected slot
- `Middle Click`: select a matching stored block when possible
- `Alt + Click`: set selected slot in the GUI
- `Alt + Arrow`: move items around in the GUI
- `Ctrl + Click`: cycle extraction mode
- `P + Click`: cycle placement mode
- Right-click with an upgrade in your off-hand: install it, if the Null's Upgrades screen would take it. An upgrade the Null can't take, or one whose slot is already filled, does nothing: no screen opens and the upgrade stays in your off-hand.

### Clear

Clear **voids** a slot permanently, so it asks first:

1. Hold `Delete` (or arm the Clear chip on the shortcut rail) and left-click the slot.
2. A prompt names what will be destroyed, for example "This destroys 40 Cobblestone in this slot."
3. Click **Destroy** or press `Enter` to clear it. Click **Cancel**, press `Esc` or click outside the prompt to keep it.

If the slot's contents change while the prompt is open, nothing is cleared.

### Taking Items Out

Every way of taking items out leaves the slot's extraction limit behind, in your hand or in a dock: clicking, `Shift + Click`, `Ctrl + Q`, and number keys.

- `Shift + Click` moves what the slot can give into your inventory.
- Number keys (and the off-hand key) over a slot swap with that hotbar slot. You get what the slot can give, and the item you held goes into the Null. If it can't all go in, nothing moves. The Null you have open is never moved.

Example: a slot holds 40 Cobblestone set to Keep 16. `Shift + Click` gives you 24 and leaves 16. With 5 Dirt in hotbar slot 1, pressing `1` over the slot gives you the 24 Cobblestone in that hotbar slot and puts the 5 Dirt into the Null.

## DampNull Controls

- `Left Click`: select tank
- `Shift + Left Click`: clear tank
- `Shift + Right Click`: transfer with compatible tanks or chemicals when transfer is unlocked

## Transfer Lock

When transfer is unlocked:

- `Shift + Right Click` on a compatible inventory or tank tries to push contents into it
- if nothing can be pushed, it tries to pull matching contents back in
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

The Null Workbench also has its own JEI recipe category for reduced-cost workbench recipes.

## Docking Station

The Docking Station exposes:

- item storage
- fluid storage
- energy storage
- chemical storage when the Chemical Upgrade is installed

That makes it useful with pipes, storage buses, tanks, and other standard NeoForge automation systems.

## Related Pages

- [Docking Station](Docking-Station)
- [Config and Settings](Config-and-Settings)
