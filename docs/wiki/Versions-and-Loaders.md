# Versions and Loaders

DeepNull Reforged is made for twelve combinations of Minecraft version and mod loader. They all have the same 4.3.0 items, blocks, recipes, screens and controls. What changes from one to another is which other mods exist for that version, and so which integrations are there. This page lists those differences. Pages across the wiki show a **Version note** wherever something works differently, and the switch at the top of each page picks the version you play.

## Game Versions

| Minecraft | Loader | Java | 4.3.0 | Future updates |
| --- | --- | --- | --- | --- |
| 26.1 and 26.1.2 | NeoForge | 25 | Released | 4.4.0 and later |
| 26.1.x | Fabric | 25 | In testing | 4.4.0 and later |
| 1.21.1 | NeoForge | 21 | In testing | 4.4.0 |
| 1.21.1 | Fabric | 21 | In testing | 4.4.0 |
| 1.20.1 | Forge | 17 | In testing | Bug fixes only |
| 1.20.1 | Fabric | 17 | In testing | Bug fixes only |
| 1.19.2 | Forge | 17 | In testing | Bug fixes only |
| 1.19.2 | Fabric | 17 | In testing | Bug fixes only |
| 1.18.2 | Forge | 17 | In testing | Bug fixes only |
| 1.18.2 | Fabric | 17 | In testing | Bug fixes only |
| 1.16.5 | Forge | 8 | In testing | Bug fixes only |
| 1.16.5 | Fabric | 8 | In testing | Bug fixes only |

4.3.0 is the last major release for Minecraft 1.16.5, 1.18.2, 1.19.2 and 1.20.1. Bug fixes and optimizations may still follow, starting with a 4.3.1 hotfix. New features go to 1.21.1 and the 26.x versions. Support for Minecraft 26.2 is planned for 4.4.0.

Download pages show which versions are out now.

## What Every Version Has

- DeepNulls and DampNulls in every tier, with the same default capacities
- The shortcut rail (Swap, Merge, Clear with its confirm prompt, Select and Cycle), DeepNull Sorting and the extraction editor
- The DampNull tank screen
- The Null Workbench with its Craft, Sync and Style tabs
- Every upgrade, including Filter, Stoneworks, Bucket and Ender channels
- Docking Stations on floors, walls and ceilings, with Auto-Export and automation that respects each slot's keep amount
- Installing upgrades from your off-hand or onto a docked Null
- `Shift + Right Click` transfers with a Transfer Lock

## Mod Integrations

| Version | Mekanism | AE2 transfer | Refined Storage transfer | Recipe viewers | In-game guide | Worn Nulls |
| --- | --- | --- | --- | --- | --- | --- |
| NeoForge 26.1 | All chemicals | Yes | Yes (Refined Storage 3) | JEI | GuideME | No |
| NeoForge 1.21.1 | All chemicals | Yes | Yes (Refined Storage 2) | JEI | GuideME | No |
| Forge 1.20.1 | Gases only | Yes | Yes | JEI | GuideME | No |
| Forge 1.19.2 | Gases only | Yes | Basic | JEI | No | No |
| Forge 1.18.2 | Gases only | Yes | Basic | JEI | No | No |
| Forge 1.16.5 | Gases only | No | No | JEI | No | No |
| Fabric 26.1 | No | No | Yes | JEI, REI | No | No |
| Fabric 1.21.1 | No | No | Yes (Refined Storage 2) | JEI, EMI, REI | No | Trinkets |
| Fabric 1.20.1 | No | Yes | No | JEI, EMI, REI | No | Trinkets |
| Fabric 1.19.2 | No | Yes | No | JEI, EMI, REI | No | Trinkets |
| Fabric 1.18.2 | No | Yes | No | JEI, EMI, REI | No | Trinkets |
| Fabric 1.16.5 | No | No | No | REI | No | No |

A "No" usually means that mod has no release for that loader and Minecraft version.

## Notes On The Differences

### Mekanism Chemicals And Gases

On NeoForge 26.1 and 1.21.1, Mekanism treats every chemical the same way, so a DampNull with the Chemical Upgrade can hold any of them. Mekanism for Minecraft 1.20.1 and earlier keeps gases, infuse types, pigments and slurries apart. On those versions the Chemical Upgrade works with **gases only**. Infuse types, pigments and slurries can't be stored.

Mekanism has no Fabric release, so the Chemical Upgrade does nothing on Fabric.

### AE2 And Refined Storage

Where transfer is supported, `Shift + Right Click` on a powered terminal or grid, an ME Chest, or an AE2 or Refined Storage interface moves items to and from the whole network. Cables, controllers and drives aren't targets, so the Null places its block there as normal.

"Basic" on Forge 1.19.2 and 1.18.2 means a Refined Storage block is treated like any other inventory or tank: the Null can push into it and pull from it, but it doesn't refill stacks from the whole network.

On 1.16.5, an ME Chest or interface takes items like any other inventory.

A docked Null works with AE2 and Refined Storage automation on every version where those mods exist. Storage buses and importers see each slot's stored amount minus what it keeps.

### Recipe Viewers

The crafting transfer button fills a crafting grid from your inventory and carried DeepNulls, through whichever recipe viewers that version supports. The `enableJeiCraftingTransfer` setting turns it off.

### Energy On Fabric

Fabric uses Team Reborn Energy instead of Forge Energy. One unit of Team Reborn Energy equals one FE, so tier capacities and rates are the same.

### Minecraft 1.16.5

Both 1.16.5 versions have the full 4.3.0 feature set. The `uiTheme` setting isn't on 1.16.5, and Fabric 1.16.5 has a few fewer settings than the others; see [Config and Settings](Config-and-Settings).

## Known Issues In 4.3.0

These are planned for 4.4.0 on 26.1 and 1.21.1, and for the 4.3.1 hotfix on 1.20.1 and older.

- Auto-Export pushes energy and generator output only. It doesn't push stored items into touching inventories yet. Put a hopper, pipe or storage bus on the dock instead.
- The shortcut rail's position resets each time a Null screen is opened.
- Placing a block such as an AE2 or Refined Storage cable from a Null doesn't show that mod's ghost placement preview. Placement itself works.
- With Crafting Station, JEI's + button can't use items inside a carried Null. Dock the Null next to the station instead. This affects NeoForge, and Forge 1.18.2 and newer.
- Transfer Lock has no default key. Bind "Cycle DeepNull output mode" in Key Binds, or use the lock tab on the Null screen.

## Related Pages

- [Home](Home)
- [Controls, JEI, and Automation](Controls-JEI-and-Automation)
- [Config and Settings](Config-and-Settings)
