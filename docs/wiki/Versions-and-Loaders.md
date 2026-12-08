# Versions and Loaders

DeepNull Reforged is made for several Minecraft versions and mod loaders. They share the same items, blocks and recipes, but a few features depend on the loader, the Minecraft version or which other mods exist for that version. This page lists those differences. Pages across the wiki point here with a **Version note** wherever something works differently.

The wiki describes **4.3.0-beta**, which is in testing and not released yet. Download pages show which versions are out now.

## Game Versions

| Minecraft | Loader | Latest release | 4.3.0-beta |
| --- | --- | --- | --- |
| 26.1 | NeoForge | 4.2.1-beta | In testing |
| 26.1 | Fabric | 4.2.0-beta | In testing |
| 1.21.1 | NeoForge | 4.2.1 | In testing |
| 1.21.1 | Fabric | 4.2.0-beta | In testing |
| 1.20.1 | Forge | None yet | In development |
| 1.19.2 | Forge | None yet | In development |
| 1.18.2 | Forge | None yet | In development |
| 1.16.5 | Forge | 4.2.1 | Bug fixes only |
| 1.16.5 | Fabric | None yet | In development |

## Feature Differences

| Feature | NeoForge 26.1 and 1.21.1 | Forge 1.20.1 | Forge 1.19.2 and 1.18.2 | Fabric 26.1 | Fabric 1.21.1 | Forge and Fabric 1.16.5 |
| --- | --- | --- | --- | --- | --- | --- |
| Storage controls (Swap, Merge, Clear, Select, Cycle, Sorting) | Yes | Yes | Yes | Yes | Yes | No |
| Extraction editor (presets, Apply All, Undo) | Yes | Yes | Yes | Yes | Yes | No |
| DampNull screen | Yes | Yes | Yes | Yes | Yes | No |
| Null Workbench tabs (Craft, Style, Sync) | Yes | Yes | Yes | Yes | Yes | No |
| Ender Upgrade channels | Yes | Yes | Yes | Yes | Yes | No |
| Docking Station Auto-Export | Yes | Yes | Yes | Yes | Yes | No |
| Mekanism | All chemicals | Gases only | Gases only | No Mekanism | No Mekanism | Forge: planned, gases only. Fabric: no Mekanism |
| Applied Energistics 2 transfer | Yes | Yes | Yes | No AE2 | No AE2 | No |
| Refined Storage transfer | Yes | Yes | Basic only | Yes | Yes | No |
| Recipe viewer crafting transfer | JEI | JEI | JEI | REI | EMI and REI | No |
| GuideME in-game guide | Yes | Yes | No | No | No | No |
| `uiTheme` setting | Yes | Yes | 1.19.2 only | Yes | Yes | No |
| Trinkets slots | No | No | No | No | Yes | No |
| Energy | Forge Energy (FE) | FE | FE | Team Reborn Energy | Team Reborn Energy | Forge: FE. Fabric: Team Reborn Energy |

## Notes On The Differences

### Mekanism Chemicals And Gases

On NeoForge 26.1 and 1.21.1, Mekanism treats every chemical the same way, so a DampNull with the Chemical Upgrade can hold any of them. Mekanism for Minecraft 1.20.1 and earlier keeps gases, infuse types, pigments and slurries apart. On those versions, the Chemical Upgrade works with **gases only**. Infuse types, pigments and slurries can't be stored.

Mekanism has no Fabric release, so the Chemical Upgrade does nothing on Fabric.

### Refined Storage On Forge 1.19.2 And 1.18.2

Shift-right-click transfer treats a Refined Storage block like any other inventory or tank. It can push into the block and pull from it. It does not refill matching stacks from the whole network the way it does on the newer versions.

### Recipe Viewers

The crafting transfer button fills a crafting grid from your inventory and carried DeepNulls. It works through JEI on NeoForge and Forge, through REI on Fabric 26.1, and through EMI or REI on Fabric 1.21.1. The `enableJeiCraftingTransfer` setting turns it off on every version.

### Energy On Fabric

Fabric uses Team Reborn Energy instead of Forge Energy. One unit of Team Reborn Energy equals one FE, so tier capacities and rates are the same.

### Minecraft 1.16.5

The 1.16.5 versions get bug fixes and a smaller feature set. Upgrades go in by right-clicking with the Null in your off hand, and the Null Workbench works like a crafting table. Storage controls, the DampNull screen, Filter, Stoneworks and Ender channels aren't on 1.16.5. Some pages on this wiki describe features 1.16.5 doesn't have.

## Related Pages

- [Home](Home)
- [Controls, JEI, and Automation](Controls-JEI-and-Automation)
- [Config and Settings](Config-and-Settings)
