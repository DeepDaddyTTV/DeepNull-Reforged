<!-- tag: v1.0.0 | date: 2026-03-11 -->

First public release of DeepNull Reforged for NeoForge 1.21.1.

## Highlights

- Ported the original DankNull concept to NeoForge 1.21.1 as DeepNull Reforged.
- Renamed in-game text, metadata, and remaining legacy references from DankNull to DeepNull.
- Added per-slot behavior parity, including selection, extraction mode, placement mode, tag matching, locking, and slot reordering.
- Restored DeepNull render parity work for held items, contained-item spinning display, dock rendering, and the timed HUD overlay.
- Brought back DeepNull Dock functionality with item transfer support and standard inventory capability exposure for automation mods.
- Improved compatibility with common item transport systems by exposing the dock as a stable inventory target.
- Added modernized GUI and HUD behavior for NeoForge 1.21.1 while preserving the original workflow.

## User-facing fixes

- DeepNull now holds in-hand with vanilla block positioning.
- Contained item rendering is centered correctly inside the DeepNull.
- Docked DeepNull rendering updates correctly when inserting or removing the item.
- Docking station breaks properly with a pickaxe and supports pipe interaction.
- Tooltip/header text now correctly shows DeepNull instead of legacy /dank/null strings.

## Technical notes

- Built for NeoForge 21.1.219
- Minecraft 1.21.1
- Release: deepnull-reforged-1.0.0.jar
