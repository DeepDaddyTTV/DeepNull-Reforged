# Stoneworks Upgrade

Stoneworks keeps processed stone materials stocked by converting stored cobblestone down a round-robin chain.

> [!edition 1.16.5]
> This upgrade can be crafted on 1.16.5, but it doesn't do anything there yet.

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
- Monitored outputs stop processing once they hit the configured target amount
- Middle-click can set custom extraction minimums for stored items

## Crafting

See JEI or GuideME for the current recipe.
