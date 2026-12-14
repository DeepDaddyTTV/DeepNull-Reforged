<p align="center">
  <img src="./deepnull_media_logo_just_text.png" alt="DeepNull Reforged" width="960">
</p>

A modern Forge port and expansion of `/dank/null` by p455w0rd, rebuilt for Minecraft `1.18.2`.

DeepNull Reforged keeps the original fast-access storage concept, then pushes it further with modern automation support, fluid handling, recipe viewer integration, upgrades, configuration, and a full companion fluid variant called the DampNull.

> 4.3.0 is the last major release for Minecraft 1.18.2. Bug fixes and optimizations may still follow. New features go to Minecraft 1.21.1 and 26.x.

## Table of Contents

- [About](#about)
- [Project Links](#project-links)
- [Downloads](#downloads)
- [Installation](#installation)
- [What It Does](#what-it-does)
- [Compatibility](#compatibility)
- [Issues and Support](#issues-and-support)
- [Wiki](https://deepdaddyttv.github.io/DeepNull-Reforged/)
- [Building](#building)
- [License](#license)

## About

DeepNull Reforged adds two core storage tools:

- `DeepNull` for large-capacity item storage and direct item use
- `DampNull` for multi-fluid and chemical storage with direct interaction

The mod is built around:

- fast collection and direct use from your hotbar
- strong automation support through Forge capabilities
- dock-based integration for item, fluid, energy, and compatible chemical systems
- upgrade-driven customization for storage, filtering, feeding, smelting, compression, transfer behavior, generation, and styling
- companion documentation through the online wiki

## Project Links

- [CurseForge](https://www.curseforge.com/minecraft/mc-mods/deepnull-reforged)
- [Modrinth](https://modrinth.com/mod/deepnull-reforged)
- [GitHub Releases](https://github.com/DeepDaddyTTV/DeepNull-Reforged/releases)
- [Wiki](https://deepdaddyttv.github.io/DeepNull-Reforged/)
- [Issue Tracker](https://github.com/DeepDaddyTTV/DeepNull-Reforged/issues)

## Downloads

Stable builds are published on:

- [CurseForge](https://www.curseforge.com/minecraft/mc-mods/deepnull-reforged)
- [Modrinth](https://modrinth.com/mod/deepnull-reforged)
- [GitHub Releases](https://github.com/DeepDaddyTTV/DeepNull-Reforged/releases)

## Installation

1. Install Minecraft `1.18.2`.
2. Install Forge `40.3.12` or newer for `1.18.2`.
3. Place the downloaded `deepnull-reforged-*.jar` file in your `minecraft/mods/` folder.

## What It Does

### DeepNull

- Adds DeepNulls from Redstone through Creative.
- Each DeepNull stores huge amounts of items across a number of slots based on its tier.
- Stored blocks, items, buckets, food, and other right-click items can be used directly from the DeepNull.
- Stored blocks can be selected through the GUI or with `Shift + Scroll Wheel` and placed directly from the item with a live preview.
- Pick Block support can select matching stored materials from the DeepNull.
- DeepNulls automatically absorb matching items if that item already exists inside.
- JEI crafting transfer can pull ingredients from carried DeepNulls.
- The DeepNull screen has a shortcut rail (Swap, Merge, Clear, Select, Cycle), Sorting, and an extraction editor with presets, Apply All and Undo.
- Per-slot behavior includes:
  - extraction rules
  - placement rules
  - tag matching
  - selection
  - slot reordering
  - custom minimum extraction amounts

Tier notes:

- Lower tiers hold smaller amounts per slot.
- Higher tiers dramatically increase capacity.
- Creative-tier Nulls are effectively infinite utility tools.

### DampNull

- Adds DampNulls, a dedicated fluid-storage counterpart to the DeepNull.
- DampNulls store multiple fluids at once in internal tanks.
- Fluids can be selected, placed into the world like a bucket, and picked back up directly from source blocks.
- DampNulls support transfer with compatible fluid inventories and tanks.
- Optional Mekanism support lets DampNulls store and transfer Mekanism gases with the Chemical Upgrade. Mekanism for 1.18.2 keeps infuse types, pigments and slurries separate, and those can't be stored.
- DampNulls support generator-style and utility upgrades that expand them beyond simple tank storage.

### Docking Station

- Adds a Docking Station that can hold either a DeepNull or DampNull, on a floor, wall or ceiling.
- Supports standard Forge capability-based automation for:
  - item transfer
  - fluid transfer
  - energy transfer (FE)
  - Mekanism chemical transfer when the docked Null supports it
- Hoppers, pipes and storage buses can put things in and take things out, but only take what each slot's extraction setting allows.
- Auto-Export makes the dock push energy, stored items and generator output into touching blocks on its own. Stored items follow each slot's extraction setting.

### Upgrades

DeepNulls and DampNulls support a growing upgrade system, including:

- Filter Upgrade
- Bucket Upgrade
- Energy Upgrade
- Deep Energy Upgrade
- Chemical Upgrade
- Auto-Feeding Upgrade
- Auto-Smelting Upgrade
- Basic Compression Upgrade
- Advanced Compression Upgrade
- Stone Generator
- Obsidian Generator
- Sponge Upgrade
- Stoneworks Upgrade
- Ender Upgrade

These upgrades allow features like:

- whitelist / blacklist filtering
- using stored buckets and fluid containers directly from a DeepNull
- energy storage and charging
- automatic eating from stored food
- automatic smelting of supported world pickups
- automatic `2x2` and `3x3` compression recipes
- passive material generation and stone-processing automation
- shared storage across dimensions through Ender Upgrade channels

Install an upgrade from the Null's Upgrades screen, by right-clicking with the upgrade in your off-hand, or by shift-right-clicking a docked Null with it.

### Null Workbench and Synchronizer

- Adds the Null Workbench, a dedicated utility station for crafting, syncing, and styling Nulls.
- Workbench recipes provide balanced alternate progression paths for DeepNull tiers, DampNull tiers, panels, and support items.
- The style tab allows frame and glass recoloring while preserving normal tier defaults until the item is actually customized.
- The sync tab works with the Synchronizer to back up and restore Null configuration.
- The Synchronizer can also be cleared directly, similar to the Ender Upgrade workflow.

### JEI / QoL / Automation

- JEI recipe transfer support for `2x2` and `3x3` crafting, using ingredients from carried DeepNulls
- Recipe pages and transfer for the Null Workbench
- `Shift + Right Click` transfer can push to and pull from compatible inventories and tanks
- Includes configurable transfer locking, hotkeys, and multiple client/common/server config options
- AE2 network transfer: shift-right-click a powered terminal or grid, an ME Chest, or an interface
- Refined Storage blocks work as normal inventories for shift-right-click transfer

## Compatibility

- Minecraft `1.18.2` on Forge, with Java 17 or newer.
- Optional: JEI, Mekanism (gases only), Applied Energistics 2, Refined Storage (as a normal inventory).
- See [Versions and Loaders](https://deepdaddyttv.github.io/DeepNull-Reforged/Versions-and-Loaders/) for what each Minecraft version and loader supports.

## Issues and Support

If you find a bug or want to suggest an improvement:

1. Make sure you are testing on the latest available version.
2. Check whether the issue is already reported.
3. Open an issue on the [GitHub issue tracker](https://github.com/DeepDaddyTTV/DeepNull-Reforged/issues).
4. Include enough detail to reproduce the problem, including modpack, version, logs, and crash reports when relevant.

## Wiki

The full user-facing documentation is on the wiki, which covers every loader and Minecraft version:

- [Home](https://deepdaddyttv.github.io/DeepNull-Reforged/)
- [DeepNulls](https://deepdaddyttv.github.io/DeepNull-Reforged/DeepNulls/)
- [DampNulls](https://deepdaddyttv.github.io/DeepNull-Reforged/DampNulls/)
- [Upgrades](https://deepdaddyttv.github.io/DeepNull-Reforged/Upgrades/)
- [Items](https://deepdaddyttv.github.io/DeepNull-Reforged/Items/)
- [Controls, JEI, and Automation](https://deepdaddyttv.github.io/DeepNull-Reforged/Controls-JEI-and-Automation/)
- [Config and Settings](https://deepdaddyttv.github.io/DeepNull-Reforged/Config-and-Settings/)
- [Versions and Loaders](https://deepdaddyttv.github.io/DeepNull-Reforged/Versions-and-Loaders/)

## Building

This branch targets:

- Minecraft `1.18.2`
- Forge `40.3.12`
- Java `17`

Build with:

```bash
./gradlew build
```

The built jar is written to `build/libs/`.

## License

This repository is licensed under the `MIT` license.

That means you are free to:

- use it in modpacks
- redistribute it
- modify it
- fork it

Credit is appreciated, but not required.
