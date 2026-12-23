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

The Filter Upgrade decides what a Null lets in. Each filter has three lists of 27 spaces, and one switch for everything that is on none of them.

## Availability

- DeepNulls and DampNulls
- Iron tier and above
- Uses the separate [Filter Item](filter-item.md) in its recipe

## The Three Lists

- **Allowed:** goes into the Null.
- **Blocked:** never goes into the Null. It is left alone, so you still pick it up into your own inventory.
- **Discarded:** never goes into the Null, and is destroyed when you pick it up.
- **Others** decides about everything that is on no list. Switch it to Block to let only the Allowed list in. A new filter has empty lists and Others on Allow, so it lets everything in.

An item can only be on one list. Adding it to another list moves it. Damage, enchantments and names make no difference.

## Filter Screen

Open it with the filter button on the Upgrades screen. Shown in the Legacy Reimagined theme, the default from 5.0.0.

![Empty filter screen with numbered parts](images/ui/ui-deepnull-filter.png)

1. **Back** to the Upgrades screen.
2. **Lists.** Click one to open it. Its colour also outlines the entries on it.
3. **Others.** Click to switch between Allow and Block.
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
- **Worn Gear:** damaged tools, weapons and armour. Enchanted or named ones are never included

A single item on a list beats a preset. With Plain Stones on Discarded and Cobblestone on Allowed, the DeepNull keeps the cobblestone. When two presets cover the same item, Discarded beats Blocked, and Blocked beats Allowed.

## What Gets Destroyed

- Items are only destroyed when you pick them up off the ground. Hoppers, pipes and storage networks can't push a discarded item into a docked DeepNull; it stays where it is.
- When you carry several Nulls, one that stores the item goes before one that discards it.
- Nothing is destroyed while Transfer Lock is on. Items are also safe while auto-pickup is off.
- Nulls are never destroyed.

## DampNull Filters

On a DampNull the lists hold fluids and chemicals. Click a space with a filled bucket, or with a filled Mekanism chemical tank, to add what is in it.

- A discarded fluid is removed when the DampNull picks it up from the world, and destroyed when a pipe pushes it into a docked DampNull. The dock's own Pull sides leave it where it is, and a Null Controller only passes fluid to DampNulls that store it.
- A discarded chemical is destroyed when a tube pushes it into a docked DampNull that has the Chemical Upgrade. Pull sides and the Null Controller never take one.
- A tank you empty into a held DampNull by hand keeps a discarded fluid or chemical.

## Filters From Older Versions

Filters made before 5.0.0 keep working the same way. A whitelist becomes the Allowed list with Others on Block, a blacklist becomes the Blocked list with Others on Allow, and a preset mode becomes that preset on the Allowed list with Others on Block.

## Crafting

<RecipeFor id="deepnullreforged:filter_upgrade" fallbackText="See JEI for the current recipe." />
