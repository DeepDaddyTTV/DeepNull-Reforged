"""Crafting grids for the wiki, drawn from the mod's own recipe files.

Mod items use the mod's textures. Minecraft items use the textures from the official
Minecraft client jar for the same game version, downloaded at build time and kept in a
cache folder (they are never committed). If the jar can't be fetched, those slots show
the item's name instead of a picture.
"""
import html
import io
import json
import os
import urllib.request
import zipfile
from pathlib import Path

from PIL import Image

MOD = "deepnullreforged"
TIERS = ["redstone", "lapis", "iron", "gold", "diamond", "emerald", "creative"]
TIER_NAMES = ["Redstone", "Lapis", "Iron", "Gold", "Diamond", "Emerald"]
# Shown while a tag slot cycles through its options, like a recipe viewer does.
TAG_ITEMS = {
    "minecraft:planks": ["minecraft:oak_planks", "minecraft:spruce_planks", "minecraft:birch_planks",
                         "minecraft:jungle_planks", "minecraft:acacia_planks", "minecraft:dark_oak_planks"],
}
TAG_NAMES = {
    "minecraft:planks": "Any Planks",
    f"{MOD}:null_frames": "Any DeepNull Panel",
    f"{MOD}:deepnulls": "Any DeepNull",
    "minecraft:wool": "Any Wool",
    "c:ingots/osmium": "Osmium Ingot",
    "forge:ingots/osmium": "Osmium Ingot",
    "mekanism:alloys/atomic": "Atomic Alloy",
}
OTHER_NAMES = {
    "mekanism:ingot_refined_obsidian": "Refined Obsidian Ingot",
    "mekanism:ultimate_chemical_tank": "Ultimate Chemical Tank",
}

# Which recipes each wiki page shows, under its Crafting heading.
PAGES = {
    "Filter-Item": ["filter"],
    "Filter-Upgrade": ["filter_upgrade"],
    "Bucket-Upgrade": ["fluid_upgrade"],
    "Energy-Upgrade": ["energy_upgrade"],
    "Deep-Energy-Upgrade": ["deep_energy_upgrade"],
    "Auto-Feeding-Upgrade": ["auto_feeding_upgrade"],
    "Auto-Smelting-Upgrade": ["auto_smelting_upgrade"],
    "Basic-Compression-Upgrade": ["basic_compression_upgrade"],
    "Advanced-Compression-Upgrade": ["advanced_compression_upgrade"],
    "Stoneworks-Upgrade": ["stoneworks_upgrade"],
    "Stone-Generator": ["stone_generator_upgrade"],
    "Obsidian-Generator": ["obsidian_generator_upgrade"],
    "Sponge-Upgrade": ["sponge_upgrade"],
    "Balloon-Upgrade": ["balloon_upgrade"],
    "Unlimited-Water-Upgrade": ["unlimited_water_upgrade"],
    "Unlimited-Lava-Upgrade": ["unlimited_lava_upgrade"],
    "Chemical-Upgrade": ["gas_upgrade"],
    "Ender-Upgrade": ["ender_upgrade"],
    "Ender-Upgrade-Core": ["ender_upgrade_core"],
    "Upgrade-Core": ["upgrade_core"],
    "Synchronizer": ["synchronizer", "synchronizer_clear"],
    "Fuzzy-Upgrade": ["fuzzy_upgrade"],
    "Null-Controller": ["null_controller"] + [f"controller_range_upgrade_{t}" for t in TIERS[:6]] + ["controller_ender_upgrade"],
    "Docking-Station": ["deepnull_dock"],
    "Null-Workbench": ["null_workbench"],
    "DeepNulls": ["tiers:deep"],
    "DampNulls": ["tiers:damp"],
}


class Vanilla:
    def __init__(self, mc, cache):
        self.jar = None
        self.lang = {}
        path = Path(cache) / f"client-{mc}.jar"
        try:
            if not path.exists():
                path.parent.mkdir(parents=True, exist_ok=True)
                manifest = json.load(urllib.request.urlopen("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json", timeout=30))
                ver = next(v for v in manifest["versions"] if v["id"] == mc)
                client = json.load(urllib.request.urlopen(ver["url"], timeout=30))["downloads"]["client"]
                tmp = path.with_suffix(".part")
                urllib.request.urlretrieve(client["url"], tmp)
                tmp.rename(path)
            self.jar = zipfile.ZipFile(path)
            self.lang = json.loads(self.jar.read("assets/minecraft/lang/en_us.json"))
        except Exception as e:  # no network: names only
            print(f"recipes: Minecraft textures unavailable ({e}); vanilla slots show names")

    def read(self, path):
        try:
            return self.jar.read(path) if self.jar else None
        except KeyError:
            return None

    def json(self, path):
        data = self.read(path)
        return json.loads(data) if data else None

    def texture(self, ref):
        ns, _, p = ref.partition(":") if ":" in ref else ("minecraft", "", ref)
        data = self.read(f"assets/{ns}/textures/{p}.png")
        if not data:
            return None
        img = Image.open(io.BytesIO(data)).convert("RGBA")
        return img.crop((0, 0, img.width, img.width))  # first frame of animated textures

    def model(self, ref):
        ns, _, p = ref.partition(":") if ":" in ref else ("minecraft", "", ref)
        textures, parent = {}, f"{ns}:{p}"
        chain = []
        while parent:
            pns, _, pp = parent.partition(":") if ":" in parent else ("minecraft", "", parent)
            m = self.json(f"assets/{pns}/models/{pp}.json")
            if not m:
                break
            chain.append(pp)
            for k, v in m.get("textures", {}).items():
                textures.setdefault(k, v)
            parent = m.get("parent")
        def res(v):
            seen = 0
            while v and v.startswith("#") and seen < 8:
                v, seen = textures.get(v[1:]), seen + 1
            return v
        return chain, {k: res(v) for k, v in textures.items()}


def iso(top, left, right, size=64):
    """A block drawn the way Minecraft draws it in a slot: top, front-left and right faces."""
    out = Image.new("RGBA", (size, size))
    s = size / 64
    faces = [
        (top, (0, 16), (32, 0), (32, 32), 1.0),
        (left, (0, 16), (32, 32), (0, 48), 0.8),
        (right, (32, 32), (64, 16), (32, 64), 0.6),
    ]
    for tex, o, pu, pv, shade in faces:
        if tex is None:
            continue
        w = tex.width
        ax, ay = (pu[0] - o[0]) * s / w, (pu[1] - o[1]) * s / w
        bx, by = (pv[0] - o[0]) * s / w, (pv[1] - o[1]) * s / w
        det = ax * by - bx * ay
        ia, ib, id_, ie = by / det, -bx / det, -ay / det, ax / det
        ox, oy = o[0] * s, o[1] * s
        data = (ia, ib, -(ia * ox + ib * oy), id_, ie, -(id_ * ox + ie * oy))
        face = tex.transform((size, size), Image.AFFINE, data, resample=Image.NEAREST)
        if shade != 1.0:
            r, g, b, a = face.split()
            r, g, b = (c.point(lambda x, f=shade: int(x * f)) for c in (r, g, b))
            face = Image.merge("RGBA", (r, g, b, a))
        out = Image.alpha_composite(out, face)
    return out


class Grids:
    def __init__(self, root, out, mc, blocks=None):
        self.root = Path(root)
        self.res = self.root / "src/main/resources"
        self.tex = self.res / f"assets/{MOD}/textures"
        self.out = Path(out) / "items"
        self.out.mkdir(parents=True, exist_ok=True)
        self.site = Path(__file__).resolve().parent
        # Slot renders of 3D blocks, newest match first (see tools/render_blocks.mjs).
        self.blocks = blocks or [self.site / "media" / "blocks"]
        cache = os.environ.get("DN_MC_CACHE", str(Path.home() / ".cache" / "deepnull-site"))
        self.vanilla = Vanilla(mc, cache)
        self.lang = json.loads((self.res / f"assets/{MOD}/lang/en_us.json").read_text())
        rdir = next(d for d in (self.res / f"data/{MOD}/recipe", self.res / f"data/{MOD}/recipes") if d.exists())
        self.recipes = {p.stem: json.loads(p.read_text()) for p in rdir.glob("*.json")}
        self.bench_recipes = {p.stem: json.loads(p.read_text()) for p in rdir.glob("null_workbench/*.json")}
        for tag in (self.res / f"data/{MOD}/tags/item").glob("*.json"):
            TAG_ITEMS[f"{MOD}:{tag.stem}"] = json.loads(tag.read_text())["values"]
        self.icons = {}

    # ---------- names and pictures ----------
    def name(self, item):
        ns, _, p = item.partition(":")
        for key in (f"item.{ns}.{p}", f"block.{ns}.{p}"):
            if key in self.lang:
                return self.lang[key]
            if key in self.vanilla.lang:
                return self.vanilla.lang[key]
        return OTHER_NAMES.get(item, p.replace("_", " ").title())

    def icon(self, item):
        """Site path of the item's picture, or None."""
        if item in self.icons:
            return self.icons[item]
        ns, _, p = item.partition(":")
        img = None
        if ns == MOD:
            img = self.mod_icon(p)
        elif ns == "minecraft" and self.vanilla.jar:
            img = self.vanilla_icon(p)
        path = None
        if img is not None:
            fname = f"{ns}-{p}.png"
            img.save(self.out / fname)
            path = "items/" + fname
        self.icons[item] = path
        return path

    def mod_icon(self, p):
        for kind, prefix in (("deepnull", "deep_null_"), ("dampnull", "damp_null_")):
            if p.startswith(prefix) and p[len(prefix):].isdigit():
                t = TIERS[int(p[len(prefix):])]
                frame = Image.open(self.tex / f"item/{kind}/frame.png").convert("RGBA")
                glass = Image.open(self.tex / f"item/{kind}/glass_{t}.png").convert("RGBA")
                return Image.alpha_composite(frame, glass)
        flat = self.tex / f"item/{p}.png"
        if flat.exists():
            return Image.open(flat).convert("RGBA")
        for d in self.blocks:
            if (d / f"{p}.png").exists():
                return Image.open(d / f"{p}.png").convert("RGBA")
        return None

    def vanilla_icon(self, p):
        item = self.vanilla.json(f"assets/minecraft/items/{p}.json")
        ref = item["model"].get("model") if item and isinstance(item.get("model"), dict) else None
        ref = ref or f"minecraft:item/{p}"
        chain, tex = self.vanilla.model(ref)
        if "layer0" in tex:
            return self.vanilla.texture(tex["layer0"])
        pick = lambda *keys: next((tex[k] for k in keys if tex.get(k)), None)
        top = pick("up", "top", "end", "all", "particle")
        left = pick("front", "north", "side", "all", "particle")
        right = pick("east", "side", "all", "particle")
        if not top:
            return None
        return iso(*(self.vanilla.texture(t) for t in (top, left, right)))

    # ---------- HTML ----------
    def slot(self, rel, choices, label=None, count=1, out=False):
        cls = "slot out" if out else "slot"
        if not choices:
            return f'<span class="{cls}"></span>'
        title = html.escape(label or self.name(choices[0]))
        imgs = []
        for i, item in enumerate(choices):
            path = self.icon(item)
            if path:
                imgs.append(f'<img src="{rel}{path}" alt="{html.escape(self.name(item))}" loading="lazy"{" hidden" if i else ""}>')
        if not imgs:
            short = "".join(w[0] for w in (label or self.name(choices[0])).split()[:3])
            imgs = [f'<b class="txt">{html.escape(short)}</b>']
        cyc = ' data-cycle' if len(imgs) > 1 else ""
        n = f'<i class="n">{count}</i>' if count > 1 else ""
        return f'<span class="{cls}" title="{title}" role="img" aria-label="{title}"{cyc}>{"".join(imgs)}{n}</span>'

    def ingredient(self, v):
        if isinstance(v, dict):
            v = v.get("item") or ("#" + v["tag"] if "tag" in v else None)
        if isinstance(v, list):
            v = v[0]
        if not v:
            return [], None
        if v.startswith("#"):
            tag = v[1:]
            if tag not in TAG_ITEMS and tag.startswith("minecraft:"):
                data = self.vanilla.json(f"data/minecraft/tags/item/{tag[10:]}.json")
                if data:
                    TAG_ITEMS[tag] = [x for x in data["values"] if isinstance(x, str) and not x.startswith("#")]
            return TAG_ITEMS.get(tag, [tag]), TAG_NAMES.get(tag, tag)
        return [v], None

    def grid(self, rel, cells, result, count=1, caption=None, shapeless=False):
        """cells: 9 entries of (choices, label)."""
        slots = "".join(self.slot(rel, c, l) for c, l in cells)
        if shapeless:
            caption = f"{caption} (shapeless)" if caption else "Shapeless: any arrangement works"
        cap = f'<figcaption>{html.escape(caption)}</figcaption>' if caption else ""
        tag = ""
        return (f'<figure class="craft">{cap}<div class="craft-row"><div class="grid3">{slots}</div>'
                f'<span class="arrow" aria-hidden="true"></span>{self.slot(rel, [result], count=count, out=True)}{tag}</div></figure>')

    def bench(self, rel, key):
        """The Null Workbench recipe for the same item: up to four counted slots in a row."""
        r = self.bench_recipes.get(key)
        if not r:
            return ""
        slots = "".join(self.slot(rel, *self.ingredient(i["ingredient"]), count=i.get("count", 1)) for i in r["ingredients"])
        res = r["result"]
        return (f'<figure class="craft"><figcaption>Null Workbench</figcaption><div class="craft-row"><div class="grid4">{slots}</div>'
                f'<span class="arrow" aria-hidden="true"></span>{self.slot(rel, [res["id"]], count=res.get("count", 1), out=True)}</div></figure>')

    def from_json(self, rel, key, caption=None):
        r = self.recipes.get(key)
        if not r:
            return ""
        if "recipes" in r:  # Forge conditional wrapper
            r = r["recipes"][0]["recipe"]
        res = r.get("result", {})
        result = res.get("id") or res.get("item")
        count = res.get("count", 1)
        if r["type"] == f"{MOD}:keep_null_shaped" and not caption:
            caption = "The DeepNull comes back with everything in it, like a bucket"
        if "pattern" in r:
            pat = r["pattern"]
            w, h = max(len(x) for x in pat), len(pat)
            # Centre small patterns the way the crafting table shows them in recipe viewers.
            ox, oy = (3 - w) // 2, (3 - h) // 2
            cells = [([], None)] * 9
            for y, row in enumerate(pat):
                for x, ch in enumerate(row):
                    if ch != " ":
                        cells[(y + oy) * 3 + x + ox] = self.ingredient(r["key"][ch])
            return self.grid(rel, cells, result, count, caption)
        if "ingredients" in r:
            cells = [self.ingredient(v) for v in r["ingredients"]] + [([], None)] * 9
            return self.grid(rel, cells[:9], result, count, caption, shapeless=True)
        if key == "synchronizer_clear":
            syn = f"{MOD}:synchronizer"
            cells = [([], None)] * 9
            cells[4] = ([syn], "Synchronizer with saved settings")
            return self.grid(rel, cells, syn, 1, caption or "Clear a Synchronizer's saved settings", shapeless=True)
        return ""

    def tier_upgrade(self, rel, kind, n):
        """Previous tier in the middle, next tier's panels around it (and buckets in the corners for DampNulls)."""
        prefix = "deep_null_" if kind == "deep" else "damp_null_"
        panel = ([f"{MOD}:deep_null_panel_{n}"], None)
        cells = [([], None)] * 9
        for i in (1, 3, 5, 7):
            cells[i] = panel
        if kind == "damp":
            for i in (0, 2, 6, 8):
                cells[i] = (["minecraft:bucket"], None)
        cells[4] = ([f"{MOD}:{prefix}{n - 1}"], None)
        return self.grid(rel, cells, f"{MOD}:{prefix}{n}", 1, f"Upgrade from {TIER_NAMES[n - 1]}, keeping the contents")

    def tiered(self, rel, kind):
        tabs, panes = [], []
        for n, tname in enumerate(TIER_NAMES):
            parts = []
            if kind == "deep":
                parts.append(self.from_json(rel, f"deep_null_panel_{n}", "Panel"))
                parts.append(self.from_json(rel, f"deep_null_{n}", "New"))
            else:
                parts.append(self.from_json(rel, f"damp_null_{n}", "New"))
            if n > 0:
                parts.append(self.tier_upgrade(rel, kind, n))
            col = TIERS[n]
            tabs.append(f'<button type="button" role="tab" aria-selected="{"true" if n == 0 else "false"}" data-tier-tab="{n}" style="--tc:var(--tier-{col})">{tname}</button>')
            panes.append(f'<div class="craft-set" data-tier-pane="{n}" role="tabpanel"{" hidden" if n else ""}>{"".join(parts)}</div>')
        return f'<div class="craft-tiers"><div class="craft-tabs" role="tablist" aria-label="Tier">{"".join(tabs)}</div>{"".join(panes)}</div>'

    def html_for(self, slug, rel):
        keys = PAGES.get(slug)
        if not keys:
            return ""
        parts = []
        for k in keys:
            if k.startswith("tiers:"):
                parts.append(self.tiered(rel, k.split(":")[1]))
            else:
                bench = self.bench(rel, k)
                parts.append(self.from_json(rel, k, "Crafting table" if bench and k != "null_controller" else None))
                parts.append(bench)
        body = "".join(p for p in parts if p)
        return f'<div class="crafts">{body}</div>' if body else ""
