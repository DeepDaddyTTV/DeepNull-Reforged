# Docking Station

The Docking Station holds one DeepNull or DampNull and exposes it to automation.

## Capabilities

- Item automation for docked DeepNulls
- Hoppers, pipes and storage buses can always put things in and take things out, whether Auto-Export is on or off (from 5.0.0: through every face that isn't Blocked). They only take what each slot's extraction setting allows: Keep 1 leaves one item, so a docked Stoneworks Null never runs dry. AE2, Refined Storage and other automation see the stored amount minus what is kept, so 64 Cobblestone on Keep 1 shows as 63 (server config `networkedStorageCompatibility`, on by default)
- Fluid automation for docked DampNulls
- Energy automation for docked DeepNulls with an Energy or Deep Energy Upgrade (Team Reborn Energy on Fabric). With Auto-Export on, the dock also pushes energy into touching blocks that accept it, up to the Null's transfer rate per block each tick. Other Docking Stations are skipped.
- Chemical automation for docked DampNulls with the Chemical Upgrade, where Mekanism is available (see [Chemical Upgrade](Chemical-Upgrade))

## Placement

Place the Docking Station on a floor, a wall or a ceiling, the same way as a button. The docked Null stands out from the cradle and turns around the dock's own axis, so on a ceiling it hangs upside down.

The outline around a docked Null covers its spin but leaves the corners open, so you can click past it to the block behind.

## Notes

- Up to 4.3.x, Auto-Export is the dock pushing out on its own: energy into touching blocks, and a generator DampNull's output into touching inventories. It is off by default and doesn't affect what other blocks can pull. Shift-right-click the Docking Station with an empty hand to toggle it. From 5.0.0, Dock Sides replace it (see below) and shift-right-click with an empty hand retrieves the docked Null
- In 4.3.0, Auto-Export doesn't push stored items. To move items out of a docked Null, put a hopper, pipe or storage bus on the dock. Pushing items is planned for a later update
- Shift-right-click with an upgrade in hand to install it in the docked Null. An upgrade the Null can't take, or one whose slot is already filled, does nothing and stays in your hand
- Shift-right-click with any other item in hand to retrieve the docked DeepNull or DampNull
- The dock's screen leaves each slot's extraction limit behind, the same as a Null in your hand
- Mining the Docking Station drops its stored Null and generator buffer as well as the dock itself
- Docked generator DampNulls use the dock buffer for generated item output
- A docked DampNull holding water lets touching docked DeepNulls (and, from 5.0.0, docked DeepNulls on the same Null Controller) make clay with Stoneworks, using 250 mB of its water per block of clay
- Shift-right-click a docked Null with an Ender Upgrade to start an Ender channel; see [Ender Upgrade](Ender-Upgrade)

## Dock Screen

Right-click a Docking Station that holds a Null to open the Null's own screen. Shown in the Legacy Reimagined theme, the default from 5.0.0.

![Docked DeepNull screen with numbered parts](images/ui/ui-dock.png)

1. **Storage.** The docked Null's slots, the same as when you hold it.
2. **Dock Sides.** Sets what each face of the dock does (below).
3. **Dock Access.** Sets who can use this dock and its Null (below).

![A slot on Keep 1 with 64 Cobblestone gives 63 to a hopper, and AE2 shows 63](images/ui/keep-rules.png)

## Dock Sides (from 5.0.0)

From 5.0.0, Auto-Export is replaced by Dock Sides. Open a docked Null and click the Dock Sides tab on its side rail. The panel shows the dock's six faces as a cross: Front in the middle (the face the Null sits on), Top, Bottom, Left and Right around it, and Back (the side the dock is mounted on) at the bottom right. Each face shows the block touching it, in its mode's colour. Hold the mouse on a face to see which face it is, its compass direction, its mode and what it touches.


![Diagram of the five Dock Sides modes around a Docking Station](images/ui/dock-sides.png)

![Dock Sides panel open beside a docked Diamond DeepNull, with all five modes in use](images/ui/ui-dock-sides.png)

In this example, Front pushes, Top pulls and Right does both. Left and Bottom are Neutral, and Back is Blocked.

Left-click a face to step forward through the modes, right-click to step back:

- **Push** (orange): the dock pushes stored items, fluid, energy and a generator DampNull's output into the block there. Each slot's extraction setting still holds, so Keep 1 leaves one item and Keep All pushes nothing.
- **Pull** (blue): the dock pulls items from the inventory there, fluid from the tank there (DampNull) and energy from the block there, up to the dock's Transfer Rate per face every tick, and energy at the Null's transfer rate.
- **Push/Pull** (purple): both. For energy a Push/Pull face only pushes, so a battery is never filled and drained through the same face.
- **Neutral** (gray): touching blocks can put things in and take things out, but the dock does nothing on its own. New docks start Neutral on every face.
- **Blocked** (red X): the face exposes nothing at all.

The **Transfer Rate** row at the bottom of the panel sets how much each Push or Pull face moves a tick. With a DeepNull docked it is items, 1 to 64 (default 64). With a DampNull docked it is millibuckets, 1 to 1,000 (default 1,000). Type a value, or use - and + (1 item or 10 mB at a time; Shift jumps to the minimum or maximum). The dock keeps both values, and the Synchronizer copies them with the sides. Energy isn't limited by the Transfer Rate: it always moves at the docked Null's own energy transfer rate.

Every face that isn't Blocked lets hoppers, pipes and storage buses in and out. Energy only comes in through Neutral and Pull faces, so a battery the dock pushes into can't hand the energy straight back. Other Docking Stations are never pushed into or pulled from.

On a wall dock, Top is up. On a floor or ceiling dock, Top is the direction you faced when you placed it; docks placed before 5.0.0 use North. Docks that had Auto-Export on load with every face on Push; the rest load Neutral.

A Synchronizer copies Dock Sides: crouch right-click a dock to copy its faces (the Synchronizer glows), right-click other docks to paste them, and crouch right-click the air to clear it.

## Dock Access (from 5.0.0)

The Dock Access tab on a docked Null's screen sets who can use the docked Null, by hand or through a Null Controller: Only me (default), My team (FTB Teams) or Everyone. Only the owner can change it. It also shows the owner and the linked controller, with Unlink. See [Null Controller](Null-Controller).

A player you haven't shared the dock with can't open the Null's screen, take the Null out, install an upgrade, paste Dock Sides or break the dock. Hoppers, pipes and Dock Sides still work for everyone. An operator in Creative can always break a dock. Docks placed before 5.0.0 have no owner and stay open to everyone until someone sets their access.


![Dock Access panel open beside a docked Null](images/ui/ui-dock-access.png)

## Crafting

Recipe viewers such as JEI show this recipe in game too.
