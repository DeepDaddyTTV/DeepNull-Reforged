---
navigation:
  title: Fuzzy Upgrade
  icon: deepnullreforged:fuzzy_upgrade
  parent: upgrades.md
  position: 19
item_ids:
  - deepnullreforged:fuzzy_upgrade
---

# Fuzzy Upgrade

<Column alignItems="center" fullWidth={true}>
  <ItemImage id="deepnullreforged:fuzzy_upgrade" />
</Column>

Lets a DeepNull slot claim more than its exact item. Use it to void unwanted variants automatically, such as worn tools from a mob farm or the different stones a quarry digs up.

## Availability

- Every DeepNull tier. Not for DampNulls
- Crafted with a Filter at the top centre, an Upgrade Core in the middle and wool in the other seven spaces (see JEI)

## Setting It Up

With the upgrade installed, a Fuzzy tab appears on the side rail. Pick a slot with the arrows (it starts on the Null's selected slot), then set:

- **Components: Exact / Ignore.** Exact is the normal behaviour: only the same item with the same damage, enchantments and name goes in this slot. Ignore makes the slot claim the same item with any damage, enchantments or name
- **Tag.** A box with a list under it. While the box is empty (or shows the saved tag), the list shows the slot item's own tags; typing searches every item tag in the game, with the item's own tags first in gold. Click a row, or pick one with the arrow keys and press Enter. Tab copies the highlighted tag into the box, and Enter on an empty box clears the tag. With a tag set, the slot claims every other item in that tag

Each setting explains itself in the tab, and hovering a button shows more.

## What Happens To Claimed Items

- Claimed items are voided. They are never stored as the slot's item, so a Granite block never turns into Cobblestone and a worn axe never becomes a fresh one
- An item that has a slot of its own still goes there first. Only items with nowhere else to go are claimed
- This applies to pickup, inserting by hand and automation into a docked Null
- Settings stay with the slot when it empties or moves, and are saved on the Null

## Example

A Cobblestone slot with the tag `#minecraft:stone_tool_materials` keeps your Cobblestone and voids Cobbled Deepslate and Blackstone, unless they have slots of their own.
