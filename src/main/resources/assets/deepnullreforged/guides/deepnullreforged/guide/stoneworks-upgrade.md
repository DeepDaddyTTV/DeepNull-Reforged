---
navigation:
  title: Stoneworks Upgrade
  icon: deepnullreforged:stoneworks_upgrade
  parent: upgrades.md
  position: 18
item_ids:
  - deepnullreforged:stoneworks_upgrade
---

# Stoneworks Upgrade

<Column alignItems="center" fullWidth={true}>
  <ItemImage id="deepnullreforged:stoneworks_upgrade" />
</Column>

Stoneworks keeps processed stone materials stocked by converting stored cobblestone down a round-robin chain.

## Availability

- DeepNull only
- Every tier

## Monitored Outputs

- Dirt
- Gravel
- Sand
- Dust, if a matching recipe exists in the pack
- Clay, when a carried DampNull has at least one bucket of water, or, for a docked DeepNull, when a touching Docking Station (corners included) holds a DampNull with at least one bucket of water. The water is not used up.
- Glass, when Auto-Smelting is also installed

## Notes

- Uses the `Stoneworks Amount` monitor value
- Middle-click can set custom extraction minimums for stored items

## Crafting

<RecipeFor id="deepnullreforged:stoneworks_upgrade" fallbackText="See JEI for the current recipe." />

