---
navigation:
  title: DeepNulls
  icon: deepnullreforged:deep_null_0
  position: 1
item_ids:
  - deepnullreforged:deep_null_0
  - deepnullreforged:deep_null_1
  - deepnullreforged:deep_null_2
  - deepnullreforged:deep_null_3
  - deepnullreforged:deep_null_4
  - deepnullreforged:deep_null_5
  - deepnullreforged:deep_null_6
---

# DeepNulls

<Column alignItems="center" fullWidth={true}>
  <ItemGrid>
    <ItemIcon id="deepnullreforged:deep_null_0" />
    <ItemIcon id="deepnullreforged:deep_null_1" />
    <ItemIcon id="deepnullreforged:deep_null_2" />
    <ItemIcon id="deepnullreforged:deep_null_3" />
    <ItemIcon id="deepnullreforged:deep_null_4" />
    <ItemIcon id="deepnullreforged:deep_null_5" />
    <ItemIcon id="deepnullreforged:deep_null_6" />
  </ItemGrid>
</Column>

![DeepNulls on Docking Stations in many colours, glass designs and trims](images/deepnulls.png)

DeepNulls in their tier colours, and restyled with the Style tab of the [Null Workbench](null-workbench.md).

DeepNulls are the item-storage half of DeepNull Reforged. Each slot locks to one item type and can hold far more than a normal stack, while the selected slot can be placed or used directly from the item in your hand.

## The DeepNull Screen

Shown in the Legacy Reimagined theme, the default from 5.0.0. An empty Gold DeepNull:

![Empty DeepNull screen with numbered parts](images/ui/ui-deepnull.png)

1. **Storage slots.** Each slot holds one item type, far past a normal stack. Click to take or put items. Middle-click or Ctrl-click a slot to change how much automation may take out.
2. **Shortcut rail.** Swap, Merge, Clear, Select and Cycle, each with its key. Hold the key and click slots, or click a chip to arm it. The arrow moves the rail. See [Controls, JEI, and Automation](controls-jei-and-automation.md).
3. **Info.** Opens a panel with this screen's controls.
4. **Transfer Lock.** Cycles Transfer All, Transfer Matching and Transfer Locked.
5. **Upgrades.** Opens the Upgrades screen.
6. **Theme.** Switches to the next UI theme. Your choice is saved in the client config.
7. **Your inventory.**
8. **The DeepNull you're holding.** It can't be moved while its screen is open.

More tabs join the rail when they apply: Charging (Energy Upgrade), Stoneworks, Fuzzy, and on a docked Null, Dock Sides and Dock Access.

![Info panel open beside the DeepNull screen](images/ui/ui-deepnull-info.png)

The Info panel opens beside the screen and lists the clicks and keys this screen understands.

## Core Capabilities

- Large per-slot item storage
- Per-slot extraction and placement rules
- Per-slot Void Above number, to keep some of an item and destroy the rest
- Direct use of stored blocks, buckets, food, potions, and many other right-click items
- Automatic pickup of matching stored items
- Docking station automation support
- JEI crafting transfer support

## Tier Breakdown

| Tier | Slots | Capacity Per Slot |
| --- | ---: | ---: |
| Redstone | 9 | 256 |
| Lapis | 18 | 1,024 |
| Iron | 27 | 4,096 |
| Gold | 36 | 8,192 |
| Diamond | 45 | 16,384 |
| Emerald | 54 | 2,147,483,647 |
| Creative | 54 | 2,147,483,647 |

## Upgrade Access By Tier

| Tier | Supported Upgrades |
| --- | --- |
| Redstone | Bucket, Auto-Feeding, Auto-Smelting, Basic Compression, Advanced Compression, Stoneworks, Ender |
| Lapis | Bucket, Auto-Feeding, Auto-Smelting, Basic Compression, Advanced Compression, Stoneworks, Ender |
| Iron | Filter, Bucket, Auto-Feeding, Auto-Smelting, Basic Compression, Advanced Compression, Stoneworks, Ender |
| Gold | Filter, Bucket, Auto-Feeding, Auto-Smelting, Basic Compression, Advanced Compression, Stoneworks, Ender |
| Diamond | Filter, Bucket, Energy, Auto-Feeding, Auto-Smelting, Basic Compression, Advanced Compression, Stoneworks, Ender |
| Emerald | Filter, Bucket, Energy, Deep Energy, Auto-Feeding, Auto-Smelting, Basic Compression, Advanced Compression, Stoneworks, Ender |
| Creative | Filter, Bucket, Energy, Auto-Feeding, Auto-Smelting, Basic Compression, Advanced Compression, Stoneworks, Ender |

See [Upgrades](upgrades.md) for the full breakdown.

## Crafting

DeepNulls can be crafted directly from tier panels, or upgraded from the previous DeepNull tier by surrounding it with the next panel tier in a cross pattern.

### Base Recipe

<RecipeFor id="deepnullreforged:deep_null_0" fallbackText="See JEI for the current DeepNull recipe." />

### Panel Recipe

<RecipeFor id="deepnullreforged:deep_null_panel_0" fallbackText="See JEI for the current panel recipe." />

## Related Pages

- [DampNulls](dampnulls.md)
- [Upgrades](upgrades.md)
- [Controls, JEI, and Automation](controls-jei-and-automation.md)

