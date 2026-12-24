# Modpacks: Recipes and Disabled Items

From 5.0.0, a modpack or server can change or remove every DeepNull Reforged recipe, and can turn items off altogether. 5.0.0 is for Minecraft 1.21.1 and 26.1 or newer.

## Turn Items Off

List items under `disabledItems` in the server config, `deepnullreforged-server.toml`:

```toml
[items]
disabledItems = ["unlimited_lava_upgrade", "deep_null_5", "damp_null_5"]
```

- A disabled item can't be crafted or found in chests, and recipe viewers and the creative tab don't show it.
- A disabled upgrade can't be installed. One that is already installed does nothing, but stays in the Null with its settings and works again if you allow it later.
- Nulls and blocks that players already have keep working, so nothing stored in them is lost. A linked Ender Upgrade keeps its link for the same reason.
- To turn off a whole tier, list its DeepNull, its panel and its DampNull, such as `deep_null_5`, `deep_null_panel_5` and `damp_null_5`. Tiers are numbered 0 (Redstone) to 5 (Emerald).

To see an item's name, turn on advanced tooltips with `F3 + H`.

## Change Recipes

Recipes are ordinary recipe files. Data packs work on every version. KubeJS scripts need a KubeJS build for your loader and Minecraft version, which so far means NeoForge 1.21.1 and 26.1.2.

The mod's files are in `data/deepnullreforged/recipe/`, and the ones for the Null Workbench are in its `null_workbench` folder. Most upgrades have two recipes, one for the crafting table and one for the Null Workbench, so change both.

### Null Workbench Recipes

```json
{
  "type": "deepnullreforged:null_workbench",
  "ingredients": [
    { "ingredient": { "item": "minecraft:netherite_ingot" }, "count": 8 },
    { "ingredient": { "tag": "minecraft:logs" }, "count": 32 },
    { "ingredient": { "item": "deepnullreforged:upgrade_core" } }
  ],
  "result": { "id": "deepnullreforged:stoneworks_upgrade", "count": 1 }
}
```

- Use one to four ingredients. Each one fills one slot, in any order, so a count can't be higher than the item's stack size.
- When more than one recipe fits what is in the slots, the one that uses the most items is made.
- Empty buckets come back.
- A Null used as an ingredient keeps everything in it when the result is the same kind of Null and not a lower tier. For any other result it must be empty, and its upgrades are handed back.

### Tier Upgrades

Crafting a Null into the next tier uses `deepnullreforged:null_upgrade`. It is written like a shaped crafting recipe and keeps the Null's contents, upgrades and look:

```json
{
  "type": "deepnullreforged:null_upgrade",
  "pattern": ["ppp", "pnp", "ppp"],
  "key": {
    "p": { "item": "deepnullreforged:deep_null_panel_1" },
    "n": { "item": "deepnullreforged:deep_null_0" }
  },
  "result": { "id": "deepnullreforged:deep_null_1" }
}
```

> Always use `null_upgrade` for recipes that use up a Null to make a better one. A plain `minecraft:crafting_shaped` recipe destroys whatever the Null holds.

### Data Packs

Put a file with the same path in your data pack to replace a recipe, such as `data/deepnullreforged/recipe/null_workbench/stoneworks_upgrade.json`. To remove recipes, block them in your `pack.mcmeta`:

```json
{
  "pack": { "description": "My pack", "pack_format": 48 },
  "filter": {
    "block": [
      { "namespace": "deepnullreforged", "path": "recipe/(null_workbench/)?unlimited_lava_upgrade\\.json" }
    ]
  }
}
```

### KubeJS

```js
ServerEvents.recipes(event => {
  // Remove every recipe for an item
  event.remove({ output: 'deepnullreforged:unlimited_lava_upgrade' })

  // Remove only its Null Workbench recipe
  event.remove({ id: 'deepnullreforged:null_workbench/stoneworks_upgrade' })

  // Add a Null Workbench recipe
  event.recipes.deepnullreforged.null_workbench('deepnullreforged:stoneworks_upgrade',
    ['8x minecraft:netherite_ingot', '32x #minecraft:logs', 'deepnullreforged:upgrade_core'])

  // Make a tier upgrade cost more, keeping the Null's contents
  event.remove({ id: 'deepnullreforged:deep_null_1_upgrade' })
  event.recipes.deepnullreforged.null_upgrade('deepnullreforged:deep_null_1', ['ppp', 'pnp', 'ppp'], {
    p: 'deepnullreforged:deep_null_panel_1',
    n: 'deepnullreforged:deep_null_0'
  })
})
```

## Related Pages

- [Config and Settings](Config-and-Settings)
- [Null Workbench](Null-Workbench)
