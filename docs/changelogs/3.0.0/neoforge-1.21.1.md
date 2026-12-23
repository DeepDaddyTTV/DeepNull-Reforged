<!-- tag: v3.0.0 | date: 2026-03-17 -->

## Requires
- Minecraft `1.21.1`
- NeoForge `21.1.219+`

### New Features
- Added **Auto-Feeding Upgrade**.
- Added **Auto-Smelting Upgrade**.
- Added **Basic Compression Upgrade** for `2x2` compression recipes.
- Added **Advanced Compression Upgrade** for `3x3` compression recipes.
- Added **Upgrade Core** and updated upgrade crafting progression.
- Added **client update notifications** that check GitHub releases and link players to CurseForge.

### JEI and Crafting
- Added JEI crafting transfer support for both `2x2` player crafting and `3x3` crafting tables.
- JEI recipe transfer can now pull ingredients from carried DeepNulls.
- Improved compatibility with normal crafting menus and compatible modded crafting grids.
- Added JEI support for DeepNull and DampNull upgrade recipe handling.

### Transfer and Automation
- Added `Shift + Right Click` push/pull transfer for DeepNulls and DampNulls.
- Added **Transfer Lock** with GUI toggle and hotkey support.
- Added AE2-aware transfer support for both item and fluid movement.
- Improved compatibility with storage inventories, tanks, and other automation mods.

### DeepNull Improvements
- Stored food and drinkables now work properly from inside the DeepNull.
- Auto-feeding now consumes the actual stored food instead of granting free hunger.
- Auto-smelting now only applies to **world pickup**.
- Auto-smelting now excludes ore blocks.
- Added a dedicated auto-smelt filter UI with `Whitelist` / `Blacklist` options.
- Improved shift-right-click behavior so GUI open only happens when not targeting a reachable block.
- Improved block, bucket, potion, and consumable behavior from stored contents.

### DampNull Improvements
- Added **DampNull** as the fluid-storage counterpart to DeepNull.
- Added dedicated DampNull tank storage and tank-based GUIs.
- DampNull can place and pick up source fluids directly in the world.
- Added shift-click tank clearing.
- Improved DampNull transfer behavior with compatible tanks and storage systems.
- Improved DampNull tank alignment, tank interaction, and creative-tier half-full visual behavior.

### Energy and UI
- Added and expanded FE-integrated GUI layouts.
- Improved title alignment, info panels, side-button layouts, and installed-upgrade display.
- Added updated placeholder/button art support and lock button visuals.
- Improved docked null rendering so docked DeepNulls and DampNulls hover and rotate smoothly above the dock.

### Stability and Fixes
- Fixed oversized-stack save crashes caused by NeoForge’s default item handler serialization limit.
- Fixed recipe visibility and crafting output issues for upgrades like Deep Energy.
- Fixed multiple transfer, JEI, rendering, tank, dock, and GUI interaction bugs across the mod.

### Documentation
- Added and expanded the GitHub wiki with player-facing documentation for:
  - DeepNull tiers
  - DampNull
  - Upgrades
  - Controls
  - JEI and automation behavior
