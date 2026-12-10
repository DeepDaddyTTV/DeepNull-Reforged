---
navigation:
  title: Filter Upgrade
  icon: deepnullreforged:filter_upgrade
  parent: upgrades.md
  position: 10
item_ids:
  - deepnullreforged:filter_upgrade
---

# Filter Upgrade

<Column alignItems="center" fullWidth={true}>
  <ItemImage id="deepnullreforged:filter_upgrade" />
</Column>

The Filter Upgrade adds ghost-item filtering to DeepNulls. It controls what can enter matching slots and gives access to whitelist, blacklist, and preset filter modes.

Preset modes now include a `Connections` option for common cables, pipes, ducts, conduits, connectors, buses, tunnels, and similar transport or routing parts.

## Availability

- DeepNull only
- Iron tier and above

## Notes

- Uses the separate [Filter Item](filter-item.md) in its recipe
- Lets matching items be accepted more predictably during automation and pickup
- A new filter starts in Blacklist mode with no entries, so it lets everything in until you add items or pick another mode. An empty Whitelist lets nothing in.

## Crafting

<RecipeFor id="deepnullreforged:filter_upgrade" fallbackText="See JEI for the current recipe." />
