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
- **Style**: customize frame and glass colors, and (from 5.0.0) add a trim to the frame

Shown in the Legacy Reimagined theme, the default from 5.0.0.

### Craft

![Workbench Craft tab with numbered parts](images/ui/ui-workbench-craft.png)

1. **Tabs.** Craft, Sync and Style.
2. **Ingredient slots** for Workbench recipes.
3. **Output.**
4. **Progress.** Fills while the Workbench crafts. With JEI installed, click it to see the Workbench recipes.
5. **Your inventory.** Shift-click fills the tab you have open.

### Sync

![Workbench Sync tab with numbered parts](images/ui/ui-workbench-sync.png)

1. **Null slot.** The Null to back up or restore. For an Ender card copy, a linked Ender Upgrade goes here.
2. **Synchronizer slot.** A Synchronizer, or a blank Ender Upgrade to copy onto (a **Copy Card** button appears).
3. **Outputs.** The Null and the Synchronizer come back here after 3 seconds.
4. **Back Up** saves the Null's settings to the Synchronizer.
5. **Restore** applies the Synchronizer's settings to the Null.

### Style

![Workbench Style tab with numbered parts](images/ui/ui-workbench-style.png)

1. **Null slot.** The Null to restyle.
2. **Glass slot.** An item that changes the glass, such as a creeper head or a pickaxe.
3. **Template slot.** Any armor trim smithing template, for a trim on the frame.
4. **Preview.** Take the Null from here to apply the style.
5. **Colour picker.** Shade on the left, hue bar on the right.
6. **Frame** and **Glass** colours. Click a box to pick that colour, or type a hex code.
7. **Trim** colour, with material presets once a template is in.
8. **Apply** and **Reset.** Reset hands back the glass item and the template.

## Notes

- Automation defaults to the crafting side only. Hoppers and pipes reach the Workbench from either half
- Style output appears in the right output slot. Taking the Null from the output preview applies the style; taking it back from the input slot returns it unstyled
- Shift-click fills the tab you have open
- Trims (from 5.0.0): put any armor trim smithing template in the Template slot. Every vanilla trim has its own Null pattern, and a trim template from another mod gives a plain outline trim, pick a Trim colour (or click one of the ten material presets), then Apply. The trim is drawn on the frame of DeepNulls and DampNulls, held or docked. The template is kept in the Null and handed back on Reset, along with any glass item. Applying a different template hands back the old one. Recolouring a trim needs no template
- Sync uses the two large slots on the left for input and the two large slots on the right for output
- Copy and restore both take 3 seconds and return the Null plus Synchronizer on the right side
- Workbench DeepNull recipes use the tier item, coal blocks, glass, and matching dye
- The Workbench also makes the Docking Station, Null Controller, Synchronizer, Upgrade Cores and every upgrade except Unlimited Water and Unlimited Lava, mostly for a little less than the crafting table. JEI, EMI and REI show the costs. The crafting table recipes still work
- Empty buckets, and upgrades that were in a used-up Null, come out of the output slot after the crafted item
- Workbench DampNull recipes use a same-tier DeepNull and a Bucket Upgrade. The DeepNull must be empty: a Null that holds anything is refused, so nothing is lost. Its custom name carries over. Installed upgrades carry over too. Any that can't go on a DampNull (an Auto-Smelting Upgrade, for example) come out of the output slot one at a time after you take the DampNull. A Linked Ender Upgrade comes back still on its channel. Breaking the Workbench drops anything still waiting

## Crafting

<RecipeFor id="deepnullreforged:null_workbench" fallbackText="See JEI for the current recipe." />
