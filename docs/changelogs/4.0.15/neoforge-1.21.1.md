<!-- tag: v4.0.15 | date: 2026-03-27 -->

### Critical Fixes
- Fixed DeepNull middle-click extraction UI causing catastrophic storage corruption when Inventory Sorter attempted to sort DeepNull storage slots.
- Added explicit Inventory Sorter compatibility blacklists for the DeepNull menu and storage slot classes.
- Fixed custom extraction/Stoneworks text entry regressions on the 1.21.1 line.

### DeepNull and DampNull Behavior
- Fixed stateful single-item interactions from inside a DeepNull, including entity-target tools such as Mob Imprisonment Tool.
- Fixed DampNull info-panel labeling so the fluid view now shows the correct DampNull title instead of DeepNull.

### Extraction and Slot Behavior
- Empty storage slots now reset back to the default extraction mode correctly.
- Invalid custom extraction values are sanitized instead of leaving storage in a broken state.
