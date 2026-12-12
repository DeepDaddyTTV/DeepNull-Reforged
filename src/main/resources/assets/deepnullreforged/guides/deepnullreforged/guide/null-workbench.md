---
navigation:
  title: Null Workbench
  icon: deepnullreforged:null_workbench
  parent: items.md
  position: 31
item_ids:
  - deepnullreforged:null_workbench
---

# Null Workbench

<Column alignItems="center" fullWidth={true}>
  <BlockImage id="deepnullreforged:null_workbench" />
</Column>

The Null Workbench is the dedicated block for special Null crafting, Synchronizer backup and restore, and style customization.

## Tabs

- **Craft**: reduced-cost workbench recipes, and copying a linked Ender Upgrade onto a blank one (see [Ender Upgrade](ender-upgrade.md))
- **Sync**: copy or restore a Null configuration through a Synchronizer
- **Style**: customize frame and glass colors

## Notes

- Automation defaults to the crafting side only. Hoppers and pipes reach the Workbench from either half
- Style output appears in the right output slot. Taking the Null from the output preview applies the style; taking it back from the input slot returns it unstyled
- Shift-click fills the tab you have open
- Sync uses the two large slots on the left for input and the two large slots on the right for output
- Copy and restore both take 3 seconds and return the Null plus Synchronizer on the right side
- Workbench DeepNull recipes use the tier item, coal blocks, glass, and matching dye
- Workbench DampNull recipes use a same-tier DeepNull and a Bucket Upgrade. The DeepNull must be empty: a Null that holds anything is refused, so nothing is lost. Its custom name carries over. Installed upgrades carry over too. Any that can't go on a DampNull (a Filter Upgrade, for example) come out of the output slot one at a time after you take the DampNull. A Linked Ender Upgrade comes back still on its channel. Breaking the Workbench drops anything still waiting

## Crafting

<RecipeFor id="deepnullreforged:null_workbench" fallbackText="See JEI for the current recipe." />
