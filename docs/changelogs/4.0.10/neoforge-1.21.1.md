<!-- tag: v4.0.10 | date: 2026-03-26 -->

### Rendering and Performance
- Reduced unnecessary client-side style rendering overhead for DeepNulls and DampNulls by reading render style data directly from item data instead of constructing full inventories in the hot item-color path.
- Kept default tier colors, custom colors, and hidden style variants on the same visible behavior path while cleaning up the render-side lookup cost.

### JEI Integration
- Restored JEI `+` transfer detection for carried DeepNull inventories in both the player `2x2` crafting grid and the crafting table `3x3` grid.
- Updated the crafting transfer handler to target the actual vanilla crafting menus directly instead of relying on the older generic matching path.
- Improved craft-grid slot discovery so transfer planning follows the live crafting container instead of assuming contiguous slot layout.

### Internal
- Added a dedicated crafting-return insertion path for DeepNulls so returned crafting contents can prefer matching stored slots before falling back elsewhere.
- Added a client/server JEI session return path to support further cleanup of carried-DeepNull crafting workflows.

### Known Issue
- Clearing or closing a JEI-filled crafting grid may still return leftovers to the player inventory instead of always pushing them back into the carried DeepNull. This is not fully resolved in `4.0.10`.
