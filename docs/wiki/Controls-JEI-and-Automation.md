# Controls, JEI, and Automation

This page covers the keys and clicks for DeepNulls and DampNulls, transfers into other storage, recipe viewers and Docking Station automation.

## Key Bindings

Every key below can be changed in **Options > Controls > Key Binds**, under **DeepNull Reforged**. The names in quotes are the names you'll see there.

| Action | Name in Key Binds | Default |
| --- | --- | --- |
| Swap two positions | "DeepNull Swap" | `Tab` |
| Merge matching contents | "DeepNull Merge" | `` ` `` (grave) |
| Clear a slot or tank | "DeepNull Clear" | `Delete` |
| Select a slot or tank | "DeepNull Select" | `Left Alt` |
| Cycle the extraction limit | "DeepNull Cycle Extract Limit" | `Left Ctrl` |
| Sorting and the extraction editor | "DeepNull UI tertiary button" | `Middle Click` |
| Open or close the DeepNull in your hotbar | "Open/close DeepNull in hotbar" | Not set |
| Next or previous stored item | "Cycle to next item in DeepNull", "Cycle to previous item in DeepNull" | Not set |
| Transfer mode and Transfer Lock | "Cycle DeepNull output mode" | Not set |
| Transfer direction | "Cycle DeepNull transfer direction" | Not set |
| HUD, auto-pickup, auto-feeding, auto-smelting, sponge, stone type | "Toggle DeepNull HUD" and similar | Not set |

Select and Cycle also work with either Alt or Ctrl key, not only the left ones.

From 5.0.0 on NeoForge, the three "DeepNull UI" mouse buttons are no longer in Key Binds, so they don't show as conflicts with attack, use and pick block. Left, right and middle click still work the same in the DeepNull and DampNull screens, but can't be changed.

## In Your Hand

- `Shift + Scroll Wheel`: change the selected slot
- `Middle Click` on a block: select a matching stored block when there is one
- Right-click: place or use the selected item, as if it were in your hand
- Right-click with an upgrade in your off-hand: install it, if the Null's Upgrades screen would take it. An upgrade the Null can't take, or one whose slot is already filled, does nothing: no screen opens and the upgrade stays in your off-hand.

## The Shortcut Rail

The DeepNull and DampNull screens show a row of shortcut chips: **Swap**, **Merge**, **Clear**, **Select** and **Cycle**. DampNulls have no Cycle chip, because tanks have no extraction limit.

There are two ways to use a shortcut:

- **Hold** its key and click slots. The shortcut ends when you let go of the key.
- **Arm** it by clicking its chip. It stays on until you click the chip again or press `Esc`. `Esc` also cancels anything half-done.

The rail starts at the **Top** of the screen. The small arrow button at the end of the rail moves it to the Left, Top, Right or Gap position. That choice lasts until you close the screen.

### Swap

Click one slot, then another. The two swap places, along with their extraction, placement and tag settings. The second slot can be empty, which moves the first slot there.

While Swap is held, the arrow keys move the active slot one step at a time. For example, select a slot, hold `Tab`, and press `Right` three times to move it three places to the right.

### Merge

Click the slot to take from, then the slot to fill. Both must hold the same item with the same data. As much as fits moves into the second slot, and anything left stays in the first.

Example: slot 1 holds 100 Cobblestone and slot 5 holds 40. Merge from 1 into 5, and slot 5 now holds 140 while slot 1 is empty. If slot 5 only had room for 60 more, slot 1 would keep the other 40.

### Clear

Clear **voids** a slot or tank permanently, so it asks first:

1. Hold `Delete` (or arm the Clear chip) and left-click the slot. While the key is held the chip shows the key, `Delete`.
2. A prompt names what will be destroyed, for example "This destroys 40 Cobblestone in this slot."
3. Click **Destroy** or press `Enter` to clear it. Click **Cancel**, press `Esc` or click outside the prompt to keep it.

If the slot's contents change while the prompt is open, nothing is cleared. Clicking an empty slot with Clear does nothing.

On a DampNull, `Shift + Left Click` on a tank opens the same prompt for that tank.

### Select

Click a slot or tank to make it the active one. Nothing moves. This is the same as `Alt + Click`.

### Cycle

Click a slot to step its extraction limit forward, or right-click to step it back. The scroll wheel works too: up goes forward, down goes back. This is the same as `Ctrl + Click`.

## DeepNull Screen

### Putting Items In

- Left-click a slot while holding a stack to put the whole stack in.
- Right-click to put in one item.
- An occupied slot only takes the item it already holds, up to the tier's limit per slot.

Example: you carry 64 Iron Ingots and the slot holds 10. Left-click, and the slot holds 74 while your cursor is empty.

### Taking Items Out

Every way of taking items out leaves the slot's extraction limit behind, in your hand or in a dock: clicking, `Shift + Click`, `Ctrl + Q`, and number keys.

- `Shift + Click` moves what the slot can give into your inventory.
- Number keys (and the off-hand key) over a slot swap with that hotbar slot. You get what the slot can give, and the item you held goes into the Null. If it can't all go in, nothing moves. The Null you have open is never moved.

Example: a slot holds 40 Cobblestone set to Keep 16. `Shift + Click` gives you 24 and leaves 16. With 5 Dirt in hotbar slot 1, pressing `1` over the slot gives you the 24 Cobblestone in that hotbar slot and puts the 5 Dirt into the Null.

### Other Slot Clicks

- `Alt + Click`: select the slot
- `Ctrl + Click`: step the extraction limit forward (right-click steps back)
- `P + Click`: change the placement mode
- `O + Click`: turn tag matching on or off, where the slot supports it

### DeepNull Sorting

Middle-click an **empty** slot to sort. Sorting moves every stored entry up to fill the gaps, keeping their order and settings. It never merges entries, so two slots of the same item stay two slots. Use Merge to combine them.

Example: slots 1, 4 and 7 hold Dirt, Sand and Dirt. After sorting, slots 1, 2 and 3 hold Dirt, Sand and Dirt.

### Extraction Editor

Middle-click an **occupied** slot to open its extraction editor. The extraction limit is how many items the slot keeps when you or automation take from it.

- The slider has five stops: **0**, **1**, **16**, **64** and **Keep All** (the lock).
- **0** lets everything out. **Keep All** lets nothing out.
- Type any number into the box for a custom amount, such as 32 or 500.
- **Undo** puts back the settings the slot had when you opened the editor.
- A slot keeps its limit, and its placement mode, after it empties, so the next item put there gets the same settings.
- `Enter` or `Esc` closes the editor and keeps your change.

`Ctrl + Middle Click` opens the editor in **Apply All** mode, or click the **Apply All** toggle on the editor's heading row. Your change then goes to every occupied slot in that Null at once, and Undo restores each of them. Switching the toggle keeps the limit you already picked.

Example: Apply All with the slider on 64 makes every stored item keep at least 64.

#### Void Above

The **Void Above** box in the same window sets how many items the slot stores before it destroys more of them. Leave it empty to turn it off, and the slot fills to the tier's capacity as usual.

- More of that item is destroyed when you pick it up off the ground, and when a hopper, pipe or storage network pushes it into a docked DeepNull. This works whatever `voidFullItemsOnPickup` is set to.
- Items you put in by hand are never destroyed. The slot stops at the number and you keep the rest.
- A dock's own Pull sides, the Null Controller and refills from AE2 or Refined Storage stop at the number and leave the rest where it is.
- Setting it below what the slot already holds destroys nothing. The slot takes no more until it's below the number again.
- If another slot or another Null you carry stores the same item and has room, the item goes there first.
- Transfer Lock, turning auto-pickup off, and a filter that blocks the item all stop it from destroying anything.
- The number is used when you close the window, not while you type. A small red square in the slot shows that it has one.
- Like the other slot settings, it stays when the slot empties. A different item stored there later follows the same number.

Example: set cobblestone's slot to 64 and leave the others empty. You always keep one stack of cobblestone, and everything else fills up as far as it can.

## DampNull Screen

- Left-click a tank to select it. The whole tank is the target, not just its fluid line.
- `Shift + Left Click` on a tank asks to clear it, as described under Clear.
- The rail has Swap, Merge, Clear and Select. There is no Cycle.
- When you fill a DampNull from filled containers such as buckets, you get the empty containers back.

## Picking Items Up

With auto-pickup on, a carried DeepNull takes matching items as you walk over them.

When you drop an item that one of your Nulls would pick straight back up, it can't be picked up for 5 seconds. That gives you time to move away. Items you didn't drop, and items no Null would take, use the normal Minecraft pickup timing.

## Transfer Lock

The lock tab on the Null screen cycles Transfer All, Transfer Matching and Transfer Locked. The "Cycle DeepNull output mode" key does the same from your hand, but it has no default key, so bind it in Key Binds first.

When transfer is unlocked:

- `Shift + Right Click` on a compatible inventory or tank tries to push contents into it.
- If nothing can be pushed, it tries to pull matching contents back in.
- An Applied Energistics 2 terminal (ME Terminal, Crafting Terminal and the like), ME Chest or ME Interface, or a Refined Storage Grid, Crafting Grid, Pattern Grid or Interface, counts as a target while its network is powered. Cables, controllers, drives and energy cells do nothing. The Null pushes into the network's storage, or refills the stacks and fluids it already holds from it.
- If you're aiming at a normal block instead of a transfer target, normal placement still works.
- If you're not aiming at a reachable block, `Shift + Right Click` opens the GUI.

> [!edition fabric-26.1 fabric-1.21.1]
> Applied Energistics 2 has no Fabric release for this Minecraft version, so only Refined Storage blocks and normal inventories are transfer targets.

> [!edition fabric-1.20.1 fabric-1.19.2 fabric-1.18.2]
> Refined Storage has no Fabric release for this Minecraft version, so only AE2 blocks and normal inventories are transfer targets.

> [!edition forge-1.19.2 forge-1.18.2]
> Refined Storage blocks count as normal inventories here. The Null can push into them and pull from them, but it doesn't refill stacks from the whole network.

> [!edition forge-1.16.5]
> AE2 and Refined Storage network transfers aren't on 1.16.5. An ME Chest or interface takes items like any other inventory.

> [!edition fabric-1.16.5]
> AE2 and Refined Storage have no Fabric release for 1.16.5, so only normal inventories and tanks are transfer targets.

## Recipe Viewers

The crafting transfer button can fill a crafting grid from:

- your inventory
- the DeepNulls you carry

It works with the player `2x2` grid, crafting tables, and modded crafting menus that use a normal crafting grid. The Null Workbench has its own recipe category for its reduced-cost recipes.

From 5.0.0 (NeoForge 26.1) it also works with the Crafting Station mod. The station's own + button runs first and uses your inventory and the containers beside the station. If that can't complete the recipe, the button fills the grid from your carried Nulls instead.

If this causes trouble with a modded crafting table, set `enableJeiCraftingTransfer` to `false` in the common config.

> [!edition neoforge forge]
> Crafting transfer works through JEI.

> [!edition fabric-26.1]
> Crafting transfer works through JEI or REI.

> [!edition fabric-1.21.1 fabric-1.20.1 fabric-1.19.2 fabric-1.18.2]
> Crafting transfer works through JEI, EMI or REI.

> [!edition fabric-1.16.5]
> Crafting transfer works through REI. JEI has no Fabric release for 1.16.5.

## Worn Nulls (Trinkets)

<!-- edition: fabric-1.21.1 fabric-1.20.1 fabric-1.19.2 fabric-1.18.2 -->
On Fabric 1.18.2 to 1.21.1 with Trinkets installed, DeepNulls and DampNulls fit the belt and back trinket slots. A worn Null picks up items with auto-pickup, runs its generators and charging, shows on the HUD, answers the toggle and cycle hotkeys when you aren't holding a Null, and opens with the open hotkey when there's no Null in your hotbar. Shift-scroll selection, pick-block and placing still need the Null in your hand.

## Docking Station

The Docking Station exposes the docked Null to pipes, storage buses and other automation:

- item storage
- fluid storage
- energy storage
- chemical storage when the Chemical Upgrade is installed and Mekanism is available

Automation can always put things in and take things out, but only takes what each slot's extraction setting allows. AE2, Refined Storage and other automation see the stored amount minus what is kept. **Auto-Export** is separate: it makes the dock push energy and generator output into touching blocks on its own. It doesn't push stored items yet. It is off by default. Shift-right-click the dock with an empty hand to toggle it. From 5.0.0, Dock Sides replace Auto-Export: each face can Pull, Push, Push/Pull, stay Neutral or be Blocked. See [Docking Station](Docking-Station).

## Related Pages

- [Docking Station](Docking-Station)
- [Config and Settings](Config-and-Settings)
- [Versions and Loaders](Versions-and-Loaders)
