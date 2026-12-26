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

The Filter Upgrade decides what a Null lets in. Each filter has three lists of 27 spaces, and a switch for everything you haven't listed.

## Availability

- DeepNulls and DampNulls
- Iron tier and above
- Uses the separate [Filter Item](filter-item.md) in its recipe

## The Three Lists

- **Allowed:** may go into the Null.
- **Blocked:** never goes into the Null. It is left alone, so you still pick it up into your own inventory.
- **Unlisted** is a switch for everything that is on neither of those. On Allow it may go in, on Block it stays out. A new filter has empty lists and Unlisted on Allow, so it lets everything in.
- **Discarded:** destroyed instead of stored, but only if the rest of the filter lets it in. What the filter keeps out is left alone, also when it is on Discarded.

| To do this | Set it up like this |
| --- | --- |
| Keep a few things out (a blacklist) | Put them on Blocked, Unlisted on Allow |
| Let only a few things in (a whitelist) | Put them on Allowed, Unlisted on Block |
| Destroy cobblestone, store the rest | Cobblestone on Discarded, Unlisted on Allow |
| Store only iron ingots, and destroy cobblestone | Iron ingots and cobblestone on Allowed, cobblestone on Discarded too, Unlisted on Block |

An item can be on Allowed or on Blocked, not both: adding it to one takes it off the other. It can be on Discarded as well. Damage, enchantments and names make no difference.

## Filter Screen

Open it with the filter button on the Upgrades screen. Shown in the Legacy Reimagined theme, the default from 5.0.0.

![Empty filter screen with numbered parts](images/ui/ui-deepnull-filter.png)

1. **Back** to the Upgrades screen.
2. **Lists.** Click one to open it. Its colour also outlines the entries on it.
3. **Unlisted.** Click to switch between Allow and Block.
4. **Entries** of the open list. Click a space while carrying an item to add a copy of it. Your item isn't used. Right-click an entry to remove it.
5. **Presets.** Opens the preset groups. A DampNull has no presets.
6. **Your inventory.** Shift-click an item here to add it to the open list.

With JEI installed you can also drag items from its list into the filter. For a DampNull, drag fluids or Mekanism chemicals.

## Presets

A preset covers a whole group of items and takes one space in a list. Click one to add it to the open list.

- **Miner:** ores, stone, sand, gravel, dirt and clay
- **Herbalist:** saplings, flowers, crops, seeds, mushrooms and leaves
- **Hunter:** mob drops
- **Network Engineer:** everything from Applied Energistics 2 and Refined Storage
- **Connections:** pipes, cables, wires, ducts and conduits
- **Builder:** every block
- **Plain Stones:** stone, cobblestone, deepslate, granite, tuff and the like

A single item on a list beats a preset. With Plain Stones on Discarded and Cobblestone on Allowed, the DeepNull keeps the cobblestone. When two presets cover the same item, Blocked beats Allowed.

## What Gets Destroyed

- Discarded items are destroyed when you pick them up off the ground, when a hopper, pipe or storage network pushes them into a docked DeepNull, and when a dock's own Pull side takes them from a chest.
- A Null Controller gives an item to a linked Null that stores it first. If none has room and one of them discards the item, it is destroyed. It is refused only when no linked Null takes it either way.
- When you carry several Nulls, one that stores the item goes before one that discards it.
- Nothing is destroyed while Transfer Lock is on. Items are also safe while auto-pickup is off.
- Nulls are never destroyed.

## DampNull Filters

On a DampNull the lists hold fluids and chemicals. Click a space with a filled bucket, or with a filled Mekanism chemical tank, to add what is in it.

- A discarded fluid is destroyed when the DampNull picks it up from the world, when a pipe pushes it into a docked DampNull, and when a dock's own Pull side drains it from a tank. The Null Controller treats it as it does items.
- A discarded chemical is destroyed when a tube pushes it into a docked DampNull that has the Chemical Upgrade, and when a dock's own Pull side takes it from a tank. The Null Controller treats it as it does items.
- A tank you empty into a held DampNull by hand keeps a discarded fluid or chemical.

## Filters From Older Versions

Filters made before 5.0.0 keep working the same way. A whitelist becomes the Allowed list with Unlisted on Block, a blacklist becomes the Blocked list with Unlisted on Allow, and a preset mode becomes that preset on the Allowed list with Unlisted on Block.

## Crafting

<RecipeFor id="deepnullreforged:filter_upgrade" fallbackText="See JEI for the current recipe." />
