<!-- tag: v4.0.9 | date: 2026-03-25 -->

### Compatibility and Stability
- Relaxed Mekanism compatibility to support `10.7.17+`.
- Fixed several follow-up regressions discovered after `4.0.1` during live pack testing.

### Sponge Upgrade
- Reworked Sponge Upgrade absorption to use a rectangular scan centered on the clicked block instead of the player.
- Sponge now absorbs all visible source blocks in range in a single click, with terrain acting as the blocker instead of fluid.
- Added the `voidFullFluidsOnSponge` server config option, enabled by default.
- Matching fluids aimed at an already full matching DampNull tank can now still be absorbed and voided when that option is enabled.
- Updated Sponge Upgrade config defaults and documentation to match the current box-based behavior.

### Dock and Null Workbench
- DeepNull Docking Station and Null Workbench now always drop themselves when broken.
- Both blocks are now optimized for pickaxe-like tools, including modded pickaxes using standard pickaxe actions.
- Improved their break-speed behavior so pickaxes break them much faster without affecting non-pickaxe behavior.

### Rendering and Style Fixes
- Fixed fresh DeepNulls and DampNulls incorrectly falling into grayscale styled variants during normal use.
- Preserved normal tier-colored defaults until a user explicitly customizes style settings.

### Documentation
- Updated the public GitHub wiki to match the current Sponge Upgrade and config behavior.
- Updated the in-game GuideME pages to match the same behavior and settings.
