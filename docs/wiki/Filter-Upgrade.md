# Filter Upgrade

The Filter Upgrade adds ghost-item filtering to DeepNulls. It controls what can enter matching slots and gives access to whitelist, blacklist, and preset filter modes.

Preset modes now include a `Connections` option for common cables, pipes, ducts, conduits, connectors, buses, tunnels, and similar transport or routing parts.

## Using the Filter

Open the Null's Upgrades screen and press **Configure Filter**. Click a ghost slot while holding an item to add it, Shift-click an item in your inventory to add it to the first free slot, and right-click (or click with an empty hand) to remove one. The mode button cycles Whitelist, Blacklist, and the presets (Miner, Herbalist, Hunter, Network Engineer, Connections, Builder); presets ignore the ghost slots.

The Auto-Smelting Upgrade has its own filter behind **Configure Auto-Smelt**. It is a whitelist or blacklist of what auto-smelting may smelt, and starts as an empty blacklist, so everything smelts.

## Availability

- DeepNull only
- Iron tier and above

## Notes

- Uses the separate [Filter Item](Filter-Item) in its recipe
- Lets matching items be accepted more predictably during automation and pickup
- A new filter starts in Blacklist mode with no entries, so it lets everything in until you add items or pick another mode. An empty Whitelist lets nothing in.

## Crafting

See JEI or GuideME for the current recipe.
