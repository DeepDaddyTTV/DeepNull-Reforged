"""The Recipes page: every recipe as a card, crafting table and Null Workbench side by side.

A wiki page lists the items of a section in a comment such as

    <!-- recipes: deepnull_dock null_controller -->

and each name becomes a card. A card shows all of an item's recipes, read from the mod's recipe
files: the crafting table one (<name>.json), the Null Workbench one (null_workbench/<name>.json),
the one that raises a Null by a tier (<name>_upgrade.json) and the original one that a config option
brings back (<name>_legacy.json).
"""
import html
import re

from PIL import Image

from recipes import MOD, PAGES, TIER_NAMES

MARK = re.compile(r"<!--\s*recipes:\s*(.*?)\s*-->", re.S)
EXTRA = {"synchronizer": ["synchronizer_clear"]}
NOTES = {"gas_upgrade": "Needs NeoForge with Mekanism."}
# Pickaxes count as the diamonds and netherite in them when two recipes are compared.
PARTS = {
    "minecraft:diamond_pickaxe": {"minecraft:diamond": 3},
    "minecraft:netherite_pickaxe": {"minecraft:diamond": 3, "minecraft:netherite_ingot": 1},
}


class RecipeBook:
    def __init__(self, grids):
        self.g = grids
        self.pages = {k: slug for slug, keys in PAGES.items() for k in keys if ":" not in k}
        self.shown = set()

    def screen(self):
        """The Workbench's own Craft screen, cut down to its four slots, the arrow and the output."""
        Image.open(self.g.tex / "gui/null_workbench_crafting_gui.png").convert("RGBA").crop((40, 66, 200, 124)).save(self.g.out / "workbench-craft.png")

    def fill(self, body, rel):
        """Replaces the page's recipe comments with cards."""
        if not MARK.search(body):
            return body
        self.screen()
        body = MARK.sub(lambda m: '<div class="rbook">' + "".join(self.card(k, rel) for k in m.group(1).split()) + "</div>", body)
        left = (set(self.g.recipes) | {"null_workbench/" + k for k in self.g.bench}) - self.shown
        if left:
            print("recipes: not on the Recipes page:", ", ".join(sorted(left)))
        return body

    # ---------- costs ----------
    def key(self, v):
        if isinstance(v, dict):
            v = v.get("item") or "#" + v["tag"]
        return v

    def label(self, v):
        ids, label = self.g.ingredient(v)
        return label or self.g.name(ids[0])

    def table_cost(self, r):
        cells = [r["key"][c] for row in r["pattern"] for c in row if c != " "] if "pattern" in r else r["ingredients"]
        cost = {}
        for v in cells:
            cost[self.key(v)] = cost.get(self.key(v), 0) + 1
        return cost

    def bench_cost(self, r):
        cost = {}
        for v in r["ingredients"]:
            k = self.key(v["ingredient"])
            cost[k] = cost.get(k, 0) + v.get("count", 1)
        return cost

    def parts(self, item, n):
        """What an ingredient counts as in a comparison. n is the recipe being compared."""
        p = item.removeprefix(MOD + ":")
        if item in PARTS:
            return PARTS[item]
        if p == "filter" or (p.startswith("deep_null_panel_") and n.startswith("deep_null_")):
            return self.table_cost(self.g.recipes[p])
        if re.fullmatch(r"deep_null_\d", p) and n.startswith("damp_null_"):
            return self.table_cost(self.g.recipes[p])
        return None

    def changes(self, key):
        """How the Workbench recipe's cost differs from the crafting table's, for the same number made."""
        table, bench = self.g.recipes[key], self.g.bench[key]
        made, per = bench["result"].get("count", 1), table["result"].get("count", 1)
        size = max(made, per)
        sums = []
        for cost, n in ((self.table_cost(table), per), (self.bench_cost(bench), made)):
            total = {}
            for item, c in cost.items():
                for part, q in (self.parts(item, key) or {item: 1}).items():
                    total[part] = total.get(part, 0) + q * c * size // n
            sums.append(total)
        old, new = sums
        out = []
        for k in list(old) + [k for k in new if k not in old]:
            a, b = old.get(k, 0), new.get(k, 0)
            if a == b:
                continue
            if k == f"#{MOD}:deepnulls":
                out.append(("less", "no DeepNull needed (the table gives it back with everything in it)"))
                continue
            name = self.label(k)
            text = f"{name}: {a} → {b}" if a and b else f"no {name} (was {a})" if a else f"{b} {name} added"
            out.append(("less" if b < a else "more", text))
        return size, out

    # ---------- HTML ----------
    def figure(self, caption, inner):
        return f'<figure class="rfig"><figcaption>{html.escape(caption)}</figcaption>{inner}</figure>'

    def table(self, rel, key, caption):
        self.shown.add(key)
        return self.figure(caption, self.g.from_json(rel, key, ""))

    def workbench(self, rel, key):
        self.shown.add("null_workbench/" + key)
        r = self.g.bench[key]
        slots = []
        for i, v in enumerate(r["ingredients"]):
            choices, label = self.g.ingredient(v["ingredient"])
            slots.append(f'<span class="at" style="left:{9.375 + 13.125 * i:g}%">{self.g.slot(rel, choices, label, v.get("count", 1))}</span>')
        res = r["result"]
        slots.append(f'<span class="at" style="left:88.125%">{self.g.slot(rel, [res["id"]], count=res.get("count", 1))}</span>')
        return self.figure("Null Workbench", f'<div class="rbench" style="background-image:url({rel}items/workbench-craft.png)">{"".join(slots)}</div>')

    def card(self, key, rel):
        r = self.g.recipes.get(key)
        if not r:
            raise SystemExit(f"recipes: there is no recipe called {key}")
        g = self.g
        name = g.name(r["result"]["id"])
        title = html.escape(name)
        slug = self.pages.get(key) or ("DampNulls" if key.startswith("damp_null_") else "DeepNulls" if key.startswith("deep_null_") else None)
        if slug:
            title = f'<a href="{rel}{slug}/">{title}</a>'
        tier = re.fullmatch(r"d(?:ee|am)p_null_(\d)", key)
        if tier:
            title += f" <small>{TIER_NAMES[int(tier.group(1))]}</small>"
        figs = [self.table(rel, key, "Crafting table (any order)" if "ingredients" in r else "Crafting table")]
        text = ""
        if key in g.bench:
            figs.append(self.workbench(rel, key))
            cost = self.bench_cost(g.bench[key])
            size, diff = self.changes(key)
            made = g.bench[key]["result"].get("count", 1)
            many = f" for {made}" if made > 1 else ""
            text = f'<p><b>In the Workbench{many}:</b> {html.escape(", ".join(f"{n} {self.label(v)}" for v, n in cost.items()))}</p>'
            items = "".join(f'<li class="{c}">{html.escape(t)}</li>' for c, t in diff) or '<li class="same">Same cost as the crafting table</li>'
            text += f'<ul class="rdiff">{items}</ul>'
        up = key + "_upgrade"
        if up in g.recipes and g.recipes[up]["type"] == f"{MOD}:null_upgrade":
            figs.append(self.table(rel, up, "Upgrade from tier below"))
        notes = [NOTES[key]] if key in NOTES else []
        if key + "_legacy" in g.recipes:
            figs.append(self.table(rel, key + "_legacy", "Original recipe"))
            notes.append("The original recipe is used instead when the replaceBlocksWithLegacy config option is on.")
        for extra in EXTRA.get(key, []):
            figs.append(self.table(rel, extra, "Clear saved settings"))
        text += "".join(f'<p class="rnote">{html.escape(n)}</p>' for n in notes)
        text = f'<div class="rtext">{text}</div>' if text else ""
        return f'<article class="rcard" id="{key.replace("_", "-")}"><h3>{title}</h3><div class="rfigs">{"".join(figs)}{text}</div></article>'
