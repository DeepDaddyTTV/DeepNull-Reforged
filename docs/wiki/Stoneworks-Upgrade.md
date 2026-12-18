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
- Clay, using 250 mB of water per block from a carried DampNull or, for a docked DeepNull, from a DampNull in a touching Docking Station (corners included), or from 5.0.0 in any dock on the same Null Controller. Without that water, Stoneworks makes no clay.
- Glass, when Auto-Smelting is also installed

## Notes

- Uses the `Stoneworks Amount` monitor value
- Monitored outputs stop processing once they hit the configured target amount
- Middle-click can set custom extraction minimums for stored items

## Crafting

See JEI or GuideME for the current recipe.
