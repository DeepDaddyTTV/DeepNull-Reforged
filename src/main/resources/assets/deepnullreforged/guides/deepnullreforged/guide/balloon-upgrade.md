---
navigation:
  title: Balloon Upgrade
  icon: deepnullreforged:balloon_upgrade
  parent: upgrades.md
  position: 25
item_ids:
  - deepnullreforged:balloon_upgrade
---

# Balloon Upgrade

<Column alignItems="center" fullWidth={true}>
  <ItemImage id="deepnullreforged:balloon_upgrade" />
</Column>

Lets a DampNull throw its fluid. Each balloon carries one bucket and bursts where it lands.

## How It Works

- Right-click with nothing in reach to throw a balloon of the selected tank's fluid. With a block in reach, the DampNull places and picks up fluid as usual.
- The balloon places its fluid where it bursts, by the same rules as a bucket. A waterloggable block, such as a slab or fence, fills in place.
- The 1000 mB leaves the tank when the fluid is placed. If it can't be placed, for example in a protected area, nothing is lost.
- The DampNull has to be in your inventory, with the fluid still in it, when the balloon lands. Otherwise nothing is placed.
- A balloon that hits a mob or player bursts without placing or using anything.

## Availability

- DampNull only
- Every tier
- Not together with the [Chemical Upgrade](chemical-upgrade.md)

## Recipe

<RecipeFor id="deepnullreforged:balloon_upgrade" />
