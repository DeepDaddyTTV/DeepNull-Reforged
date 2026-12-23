---
navigation:
  title: Auto-Smelting Upgrade
  icon: deepnullreforged:auto_smelting_upgrade
  parent: upgrades.md
  position: 15
item_ids:
  - deepnullreforged:auto_smelting_upgrade
---

# Auto-Smelting Upgrade

<Column alignItems="center" fullWidth={true}>
  <ItemImage id="deepnullreforged:auto_smelting_upgrade" />
</Column>

Automatically smelts supported world pickups when the raw or cooked result is already stored. It only applies to world pickup, not dock transfer or inventory transfer.

## Availability

- DeepNull only
- Every tier

## Notes

- Has its own whitelist / blacklist filter screen. An empty whitelist smelts everything (from 5.0.0)
- Ore blocks are intentionally excluded
- When the smelted item has no room, the raw item joins a slot that already holds it, if it has room. It only starts a new slot when the DeepNull has a Filter Upgrade that allows it

## Crafting

<RecipeFor id="deepnullreforged:auto_smelting_upgrade" fallbackText="See JEI for the current recipe." />

