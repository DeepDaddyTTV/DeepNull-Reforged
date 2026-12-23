<!-- tag: v4.1.1 | date: 2026-03-30 -->

### Automation, Transfer, and Sponge Controls
- Added a full transfer output mode system for DeepNulls and DampNulls with three item/fluid push states: `Transfer All`, `Transfer Matching`, and `Transfer Locked`.
- Added a separate transfer direction mode so shift-right-click transfer behavior can be constrained to omni-directional, insert-only, or extract-only behavior.
- The GUI lock/output button and the transfer hotkey now cycle the same output mode states, with mode text shown above the hotbar.
- Pull behavior remains matching-only, while push behavior now respects the selected output mode.
- Added a dedicated Sponge Upgrade toggle state for DampNulls so the sponge behavior can be enabled or disabled directly and persist with the item.

### DeepNull and DampNull Fixes
- Fixed a long-running regression where middle-click extraction combined with inventory-sorting behavior could corrupt DeepNull storage into normal 64-stack inventory entries.
- Hardened extraction state handling so invalid custom extraction values are sanitized safely and empty slots still reset to their default extraction behavior.
- Fixed stateful stored-item interactions so tools that change state while used from inside a DeepNull behave properly instead of breaking the held Null.
- Fixed DampNull labeling issues so the HUD and upgrade-related text use the correct DampNull naming.
- Fixed held DampNull fluid capability behavior so capability-based fills target only the selected tank instead of spreading across every available tank.

### World Interaction and Block Fixes
- Restored faster pickaxe breaking behavior for the DeepNull Docking Station and Null Workbench while keeping normal non-pickaxe behavior unchanged.
- Fixed Jade harvest-tooltip crashes and errors caused by the Dock and Null Workbench custom break-speed path.
- Improved block/tool tagging around pickaxe mining so Dock and Workbench behavior is more consistent with expected tool interactions.
- Tightened Stoneworks handling so its target amount is treated as a literal item count again.
- Fixed Stoneworks dust resolution so it ignores redstone dust but still recognizes real modded block dust outputs such as `ftbstuff:dust`.

### JEI, Workbench, and Integration Improvements
- Reworked JEI transfer support around real crafting-container slot discovery and added backend session tracking for carried-DeepNull crafting transfer.
- Improved crafting return handling so returned crafting items prefer matching DeepNull storage instead of falling through blindly.
- Added JEI-side automation exposure for the Null Workbench recipe flow and related processing visibility.
- Expanded AE2 and Mekanism transfer compatibility coverage on the backend so matching-only transfer rules stay consistent across supported integrations.
