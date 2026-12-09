# Stoneworks Upgrade

Stoneworks keeps processed stone materials stocked by converting stored cobblestone down a round-robin chain.

## Availability

- DeepNull only
- Every tier

## Monitored Outputs

- Dirt
- Gravel
- Sand
- Dust, if a matching recipe exists in the pack
- Clay, when a carried DampNull has water (250 mB per block). A docked DeepNull draws the water from a DampNull docked in a dock touching its own, corners included
- Glass, when Auto-Smelting is also installed

## Using Stoneworks

- With the upgrade installed, a Stoneworks tab appears on the right edge of the DeepNull screen
- The tab opens a panel with the `Stoneworks Amount` box: type a number or use the - and + buttons (hold Shift for steps of 10)
- Click an output in the panel to turn its monitoring on or off. Monitored outputs have a white frame
- Each block uses one stored cobblestone, and the cobblestone slot's Keep amount is left in place
- It runs about once a second, both in your inventory and in a Docking Station

## Notes

- Uses the `Stoneworks Amount` monitor value
- Monitored outputs stop processing once they hit the configured target amount
- Outputs that aren't monitored keep using cobblestone until it runs out
- Middle-click can set custom extraction minimums for stored items

## Crafting

See JEI or GuideME for the current recipe.
