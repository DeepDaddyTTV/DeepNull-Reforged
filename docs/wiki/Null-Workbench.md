# Null Workbench

The Null Workbench is the dedicated block for special Null crafting, Synchronizer backup and restore, and style customization.

## Tabs

- **Craft**: reduced-cost workbench recipes, and copying a linked Ender Upgrade onto a blank one (see [Ender Upgrade](Ender-Upgrade))
- **Sync**: copy or restore a Null configuration through a Synchronizer
- **Style**: customize frame and glass colors

## Notes

- Automation defaults to the crafting side only. Hoppers and pipes reach the Workbench from either half
- Style output appears in the right output slot. Taking the Null from the output preview applies the style; taking it back from the input slot returns it unstyled
- Shift-click fills the tab you have open
- Sync uses the two large slots on the left for input and the two large slots on the right for output
- Copy and restore both take 3 seconds and return the Null plus Synchronizer on the right side
- Workbench DeepNull recipes use the tier item, coal blocks, glass, and matching dye
- From 5.0.0, the Workbench also makes the Docking Station, Null Controller, Synchronizer, Upgrade Cores and every upgrade except Unlimited Water and Unlimited Lava, mostly for a little less than the crafting table. JEI, EMI and REI show the costs. The crafting table recipes still work
- Empty buckets, and upgrades that were in a used-up Null, come out of the output slot after the crafted item
- Workbench DampNull recipes use a same-tier DeepNull and a Bucket Upgrade. The DeepNull must be empty: a Null that holds anything is refused, so nothing is lost. Its custom name carries over. Installed upgrades carry over too. Any that can't go on a DampNull (an Auto-Smelting Upgrade, for example) come out of the output slot one at a time after you take the DampNull. A Linked Ender Upgrade comes back still on its channel. Breaking the Workbench drops anything still waiting

## Crafting

Pattern:

```text
 F
PPP
I I
```

- `F`: any Null frame
- `P`: any wooden planks
- `I`: iron block
