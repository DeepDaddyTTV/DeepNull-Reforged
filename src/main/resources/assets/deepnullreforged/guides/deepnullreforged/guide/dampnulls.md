---
navigation:
  title: DampNulls
  icon: deepnullreforged:damp_null_0
  position: 2
item_ids:
  - deepnullreforged:damp_null_0
  - deepnullreforged:damp_null_1
  - deepnullreforged:damp_null_2
  - deepnullreforged:damp_null_3
  - deepnullreforged:damp_null_4
  - deepnullreforged:damp_null_5
  - deepnullreforged:damp_null_6
---

# DampNulls

<Column alignItems="center" fullWidth={true}>
  <ItemGrid>
    <ItemIcon id="deepnullreforged:damp_null_0" />
    <ItemIcon id="deepnullreforged:damp_null_1" />
    <ItemIcon id="deepnullreforged:damp_null_2" />
    <ItemIcon id="deepnullreforged:damp_null_3" />
    <ItemIcon id="deepnullreforged:damp_null_4" />
    <ItemIcon id="deepnullreforged:damp_null_5" />
    <ItemIcon id="deepnullreforged:damp_null_6" />
  </ItemGrid>
</Column>

![DampNulls on Docking Stations in many colours, glass designs and trims](images/dampnulls.png)

DampNulls in their tier colours, and restyled with the Style tab of the [Null Workbench](null-workbench.md).

DampNulls are the fluid-storage half of the mod. They store fluids by tank, can place and pick up source fluids in the world, and can interact with tanks and automation through the Docking Station or shift-right-click transfers.

## Core Capabilities

- Multi-tank fluid storage
- Source fluid placement and pickup
- Docking station fluid and chemical automation
- Shift-right-click transfer with compatible tanks
- Optional Mekanism chemical support through the Chemical Upgrade

Mekanism support differs by version: gases only on Forge 1.20.1 and earlier, and none on Fabric. See Chemical Upgrade.

## Placing And Picking Up Fluids

- Right-click a fluid source to pick it up into a tank that already holds that fluid, or an empty tank. Modded fluids are stored the same way as water. A source the DampNull can't store stays in the world.
- Right-click a block to place the selected tank's fluid. Like a bucket, the fluid goes on the face you clicked, so grass, snow and other blocks there are left alone. A waterloggable block, such as a slab or fence, fills in place.

## Tank Screen


Shown in the Legacy Reimagined theme, the default from 5.0.0. An empty Gold DampNull:

![Empty DampNull screen with numbered parts](images/ui/ui-dampnull.png)

1. **Tanks.** Each tank holds one fluid (128,000 mB each on Gold). The tank with the gold border is selected, and it's the one the DampNull places from.
2. **Shortcut rail.** Swap, Merge, Clear and Select. Tanks have no Cycle.
3. **Rail tabs.** Info, Transfer Lock, Upgrades and Theme, the same as on a DeepNull.
4. **Your inventory.**

- Shift-right-click the air, or right-click a docked DampNull, to open the tank screen.
- Left-click a tank to select it. The selected tank is the one the DampNull places from.
- Right-click a tank while holding a bucket or other filled container to pour it into that tank. You get the empty container back.
- Left-click a tank while holding an empty bucket or other fluid container to fill it from that tank. A bucket needs a full 1000 mB; other containers take as much as they hold. With a stack, one container is filled at a time and goes to your inventory.
- The shortcut rail has Swap, Merge, Clear and Select. Clearing a tank asks you to confirm first. See [Controls, JEI, and Automation](controls-jei-and-automation.md).

## Tier Breakdown

These are the default tank counts and capacities. Servers can configure different values.

| Tier | Tanks | Capacity Per Tank |
| --- | ---: | ---: |
| Redstone | 9 | 16,000 mB |
| Lapis | 9 | 32,000 mB |
| Iron | 9 | 64,000 mB |
| Gold | 18 | 128,000 mB |
| Diamond | 18 | 256,000 mB |
| Emerald | 18 | 512,000 mB |
| Creative | 18 | Infinite-style behavior |

## Upgrade Access By Tier

All DampNull tiers support:

- Stone Generator
- Obsidian Generator
- Sponge Upgrade
- Chemical Upgrade
- Balloon Upgrade
- Ender Upgrade

Iron and above also take the Filter Upgrade. Every tier but Creative takes the Unlimited Water Upgrade, and Emerald takes the Unlimited Lava Upgrade.

## Crafting

DampNulls can be crafted directly, upgraded from the previous DampNull tier, or converted inside the Null Workbench from a same-tier DeepNull plus a Bucket Upgrade.

### Base Recipe

<RecipeFor id="deepnullreforged:damp_null_0" fallbackText="See JEI for the current DampNull recipe." />

## Using A DampNull As A Bucket

A DampNull can stand in for a filled bucket in crafting recipes. If its selected tank holds at least 1000 mB of a fluid that has a bucket, such as water or lava, put the DampNull in the grid where the recipe wants that bucket. When you take the result, the DampNull comes back with 1000 mB drained instead of an empty bucket. Shift-clicking the result keeps crafting until the tank has less than a full bucket left. Ender-linked DampNulls don't count. Server owners can turn this off with `allowDampNullInRecipes`.

## Related Pages

- [DeepNulls](deepnulls.md)
- [Upgrades](upgrades.md)
- [Controls, JEI, and Automation](controls-jei-and-automation.md)
