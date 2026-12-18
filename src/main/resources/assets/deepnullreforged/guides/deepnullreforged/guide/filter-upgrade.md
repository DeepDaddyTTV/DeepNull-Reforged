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

## Filter Screen

Open it with the filter button on the Upgrades screen. Shown in the Legacy Reimagined theme, the default from 5.0.0.

![Empty filter screen with numbered parts](images/ui/ui-deepnull-filter.png)

1. **Back** to the Upgrades screen.
2. **Mode.** Click to cycle Blacklist, Whitelist and the preset modes.
3. **Filter entries.** Click one while carrying an item to add a copy of it. Your item isn't used. Right-click an entry, or click it with an empty hand, to remove it.
4. **Your inventory.** Shift-click an item here to add it to the filter.

## Crafting

<RecipeFor id="deepnullreforged:filter_upgrade" fallbackText="See JEI for the current recipe." />
