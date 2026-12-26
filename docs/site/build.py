"""Builds the DeepNull Reforged documentation site from docs/wiki.

Usage: python docs/site/build.py [output-dir]   (default: _site)
Needs: markdown, pillow, git. Downloads the Minecraft client jar once for vanilla item textures (cached in ~/.cache/deepnull-site, or DN_MC_CACHE).

The site root is this checkout's mod version. Each entry in versions.json with a git ref is fetched and built
into its own folder with the same generator, and every page gets a mod-version picker.
"""
import html
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

import markdown
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from changelogs import Changelogs  # noqa: E402
from recipebook import RecipeBook
from recipes import Grids  # noqa: E402

SITE = Path(__file__).resolve().parent
CHECKOUT = SITE.parents[1]
SITE_OUT = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else CHECKOUT / "_site"
# The tree being built (this checkout, or another mod version's files) and where its pages go.
ROOT = WIKI = TEX = OUT = None


def use_tree(root, out):
    global ROOT, WIKI, TEX, OUT
    ROOT = Path(root)
    WIKI = ROOT / "docs" / "wiki"
    TEX = ROOT / "src/main/resources/assets/deepnullreforged/textures"
    OUT = Path(out)
REPO = "https://github.com/DeepDaddyTTV/DeepNull-Reforged"
BRANCH = "26.1"

# Loader and Minecraft version pairs the wiki covers. The first one is the default.
EDITIONS = [
    ("neoforge", "26.1"), ("neoforge", "1.21.1"),
    ("forge", "1.20.1"), ("forge", "1.19.2"), ("forge", "1.18.2"), ("forge", "1.16.5"),
    ("fabric", "26.1"), ("fabric", "1.21.1"), ("fabric", "1.20.1"), ("fabric", "1.19.2"),
    ("fabric", "1.18.2"), ("fabric", "1.16.5"),
]
LOADER_NAMES = {"neoforge": "NeoForge", "forge": "Forge", "fabric": "Fabric"}

# A blockquote that starts with [!edition tokens] only shows for matching editions.
# Tokens: a loader (fabric), a Minecraft version (1.16.5), or both (forge-1.20.1). A leading ! excludes.
EDITION_NOTE = re.compile(r"<blockquote>\s*<p>\[!edition ([^\]]+)\]\s*", re.S)


def edition_label(tokens):
    def one(t):
        neg = t.startswith("!")
        t = t.lstrip("!")
        if "-" in t:
            loader, mc = t.split("-", 1)
            name = f"{LOADER_NAMES.get(loader, loader)} {mc}"
        else:
            name = LOADER_NAMES.get(t, t)
        return ("Not on " if neg else "") + name
    return ", ".join(one(t) for t in tokens)


def edition_notes(body):
    def fix(m):
        tokens = m.group(1).split()
        return (f'<blockquote class="ed" data-ed="{html.escape(" ".join(tokens))}">'
                f'<span class="ed-tag">{html.escape(edition_label(tokens))}</span><p>')
    return EDITION_NOTE.sub(fix, body)


def edition_switch(ctx):
    loaders = "".join(f'<button type="button" data-loader="{k}">{v}</button>' for k, v in LOADER_NAMES.items())
    mod = ""
    if len(ctx["versions"]) > 1:
        opts = "".join(f'<option value="{i}"{" selected" if i == ctx["me"] else ""}>DeepNull {html.escape(v["label"])}</option>'
                       for i, v in enumerate(ctx["versions"]))
        mod = f'<select class="modver" aria-label="Mod version">{opts}</select>'
    return (f'<div class="edswitch" role="group" aria-label="Mod, loader and Minecraft version">{mod}'
            f'<div class="seg" role="group" aria-label="Loader">{loaders}</div>'
            f'<select class="mcver" aria-label="Minecraft version"></select>'
            f'<label class="all"><input type="checkbox"> Show all versions</label></div>')


def version_banner(ctx, rel):
    me = ctx["versions"][ctx["me"]]
    if not me.get("unreleased"):
        return ""
    main = ctx["versions"][0]
    up = "../" * me["dir"].count("/")
    return (f'<p class="unreleased"><b>DeepNull {html.escape(me["version"])} isn\'t released yet.</b> '
            f'These pages describe it as it stands and may change before release. '
            f'<a href="{rel}{up}">Read the {html.escape(main["version"])} wiki</a></p>')


TIERS = ["redstone", "lapis", "iron", "gold", "diamond", "emerald", "creative"]

# Page icon: a texture under textures/item, or a composed Null shell.
ICONS = {
    "DeepNulls": "null:deepnull:emerald",
    "DampNulls": "null:dampnull:diamond",
    "Upgrades": "upgrade_core",
    "Filter-Upgrade": "filter_upgrade",
    "Bucket-Upgrade": "fluid_upgrade",
    "Energy-Upgrade": "energy_upgrade",
    "Deep-Energy-Upgrade": "deep_energy_upgrade",
    "Auto-Feeding-Upgrade": "auto_feeding_upgrade",
    "Auto-Smelting-Upgrade": "auto_smelting_upgrade",
    "Basic-Compression-Upgrade": "basic_compression_upgrade",
    "Advanced-Compression-Upgrade": "advanced_compression_upgrade",
    "Stoneworks-Upgrade": "stoneworks_upgrade",
    "Stone-Generator": "stone_generator_upgrade",
    "Obsidian-Generator": "obsidian_generator_upgrade",
    "Sponge-Upgrade": "sponge_upgrade",
    "Chemical-Upgrade": "gas_upgrade",
    "Fuzzy-Upgrade": "fuzzy_upgrade",
    "Ender-Upgrade": "ender_upgrade",
    "Items": "deep_null_panel_5",
    "Synchronizer": "synchronizer",
    "Filter-Item": "filter",
    "Upgrade-Core": "upgrade_core",
    "Ender-Upgrade-Core": "ender_upgrade_core",
    "Controls-JEI-and-Automation": "null:deepnull:redstone",
    "Config-and-Settings": "null:deepnull:creative",
    "Docking-Station": "block:deepnull_dock",
    "Null-Workbench": "block:null_workbench",
    "Null-Controller": "block:null_controller",
    "Versions-and-Loaders": "null:deepnull:diamond",
    "Modpacks": "null:deepnull:iron",
    "Recipes": "null:deepnull:gold",
    "Changelogs": "synchronizer",
    "Upcoming": "null:deepnull:creative",
}

# Old slugs that only say "this page has moved".
REDIRECTS = {"DampNull": "DampNulls", "DeepNull-and-Tiers": "DeepNulls"}


def props():
    values = {}
    for line in (ROOT / "gradle.properties").read_text().splitlines():
        if "=" in line and not line.lstrip().startswith("#"):
            k, v = line.split("=", 1)
            values[k.strip()] = v.strip()
    return values


def number(version):
    return tuple(int(x) for x in re.findall(r"\d+", version)[:3])


def block_dirs(modver):
    """Slot renders of 3D blocks: this mod version's own first, then the default set."""
    base = SITE / "media" / "blocks"
    return [d for d in (base / modver, base) if d.is_dir()]


def icon_file(spec, modver=""):
    """Writes the icon PNG (16x16, scaled later with pixelated rendering) and returns its site path, or None."""
    dest = OUT / "icons"
    dest.mkdir(parents=True, exist_ok=True)
    if spec.startswith("null:"):
        _, kind, tier = spec.split(":")
        name = f"{kind}-{tier}.png"
        frame = Image.open(TEX / f"item/{kind}/frame.png").convert("RGBA")
        glass = Image.open(TEX / f"item/{kind}/glass_{tier}.png").convert("RGBA")
        Image.alpha_composite(frame, glass).save(dest / name)
    elif spec.startswith("item:"):
        # In-game render of a Null as it looks in a slot: item:deepnull:gold.
        name = spec[5:].replace(":", "-") + "-3d.png"
        shutil.copy(SITE / "media" / "nulls" / name.replace("-3d", ""), dest / name)
    elif spec.startswith("block:"):
        # In-game slot render of a 3D block model (docs/site/tools/render_blocks.mjs).
        name = spec[6:] + ".png"
        src = next((d / name for d in block_dirs(modver) if (d / name).exists()), None)
        if src is None:
            return None
        Image.open(src).convert("RGBA").resize((48, 48), Image.LANCZOS).save(dest / name)
    else:
        name = spec + ".png"
        if not (TEX / f"item/{spec}.png").exists():
            return None
        shutil.copy(TEX / f"item/{spec}.png", dest / name)
    return "icons/" + name


# Pages that show a 3D view of the item's own model: (model file, label, glass tiers or None).
MODELS = {
    "DeepNulls": ("deepnull", "DeepNull"),
    "DampNulls": ("dampnull", "DampNull"),
    "Docking-Station": ("deepnull_dock", "Docking Station"),
    "Null-Workbench": ("null_workbench", "Null Workbench"),
    "Null-Controller": ("null_controller", "Null Controller"),
}
# Block models for the 3D views: (name, model file). Glass and panes draw see-through.
BLOCK_MODELS = [("deepnull_dock", "block/deepnull_dock.json"), ("null_workbench", "item/null_workbench_full.json"),
                ("null_controller", "block/null_controller.json")]


def stage_models(vanilla):
    """Writes model/<name>.json for viewer.js: the model's elements plus texture URLs (vanilla ones from the game jar)."""
    models = ROOT / "src/main/resources/assets/deepnullreforged/models"
    dest = OUT / "model" / "tex"
    dest.mkdir(parents=True, exist_ok=True)

    def tex(ref):
        ns, _, p = ref.partition(":")
        name = f"{ns}-{p.replace('/', '-')}.png"
        if not (dest / name).exists():
            if ns == "deepnullreforged":
                if not (TEX / f"{p}.png").exists():
                    return None
                shutil.copy(TEX / f"{p}.png", dest / name)
            else:
                img = vanilla.texture(ref)
                if img is None:
                    return None
                img.save(dest / name)
        return "tex/" + name

    def write(name, model_file, textures, tiers=None, translucent=()):
        m = json.loads((models / model_file).read_text())
        if "elements" not in m:
            return
        spec = {"elements": m["elements"], "textures": {}, "translucent": list(translucent)}
        for k, ref in textures.items():
            url = tex(ref)
            if url is None:
                return
            spec["textures"][k] = url
        if tiers:
            spec["tiers"] = tiers
        (OUT / "model" / f"{name}.json").write_text(json.dumps(spec))

    for kind in ("deepnull", "dampnull"):
        glass = {t: tex(f"deepnullreforged:item/{kind}/glass_{t}") for t in TIERS}
        write(kind, "item/deep_null.json", {"0": f"deepnullreforged:item/{kind}/frame", "1": f"deepnullreforged:item/{kind}/glass_redstone"},
              tiers={"key": "1", "names": TIERS, "urls": [glass[t] for t in TIERS]}, translucent=["1"])
    for name, model_file in BLOCK_MODELS:
        if not (models / model_file).exists():
            continue
        textures = {k: v for k, v in json.loads((models / model_file).read_text())["textures"].items() if k != "particle"}
        write(name, model_file, textures, translucent=[k for k, v in textures.items() if "glass" in v or "pane" in v])


def model_figure(slug, rel):
    if slug not in MODELS or not (OUT / "model" / f"{MODELS[slug][0]}.json").exists():
        return ""
    name, label = MODELS[slug]
    tiered = name in ("deepnull", "dampnull")
    hint = "Drag to turn it. Tap to change tier." if tiered else "Drag to turn it."
    cap = f'<span class="m3-tier">Redstone</span> {label}' if tiered else label
    return (f'<figure class="model3d" data-spec="{rel}model/{name}.json" tabindex="0" role="img" '
            f'aria-label="3D view of the {label}. {hint}"><figcaption>{cap}</figcaption></figure>'
            f'<script type="module" src="{rel}viewer.js"></script>')


def nav_tree(items, current):
    """Sidebar list: a top-level page with sub-pages becomes a group that opens and closes."""
    out, i = [], 0
    while i < len(items):
        depth, slug, link = items[i]
        kids = []
        j = i + 1
        while j < len(items) and items[j][0] > depth:
            kids.append(items[j])
            j += 1
        if kids:
            here = current == slug or any(k[1] == current for k in kids)
            # Groups start open, apart from the long list of versions; site.js applies what the reader chose before.
            open_ = here or slug != "Changelogs"
            sub = "".join(f'<li class="d1">{k[2]}</li>' for k in kids)
            gid = "grp-" + slug
            out.append(f'<li class="d0 grp" data-grp="{slug}" data-here="{str(here).lower()}"><div class="grow">{link}'
                       f'<button type="button" class="tog" aria-expanded="{str(open_).lower()}" aria-controls="{gid}" aria-label="Show or hide {html.escape(slug.replace("-", " "))}"></button></div>'
                       f'<ul class="sub" id="{gid}"{"" if open_ else " hidden"}>{sub}</ul></li>')
        else:
            out.append(f'<li class="d{depth}">{link}</li>')
        i = j
    return "".join(out)


def read_sidebar():
    """Returns [(title, slug, depth)] from _Sidebar.md."""
    nav = []
    for line in (WIKI / "_Sidebar.md").read_text().splitlines():
        m = re.match(r"^(\s*)- \[(.+?)\]\((.+?)\)", line)
        if m:
            nav.append((m.group(2), m.group(3), len(m.group(1)) // 2))
    return nav


LINK = re.compile(r'(href|src)="([^"]+)"')


def rewrite_links(body, rel):
    def fix(m):
        attr, url = m.groups()
        if re.match(r"^[a-z]+:|^#|^/|^\{\{", url):
            return m.group(0)
        if url.startswith("images/") and (WIKI / url).is_file() and not (SITE / "media" / f"{Path(url).stem}.jpg").exists():
            # Pictures kept with the wiki pages (UI callouts, diagrams) are published as they are.
            (OUT / url).parent.mkdir(parents=True, exist_ok=True)
            shutil.copy(WIKI / url, OUT / url)
            return f'{attr}="{rel}{url}"'
        if url.startswith("images/"):
            stem = Path(url).stem
            if stem == "upgrades":
                stem = "deepnull-and-tiers"
            return f'{attr}="{rel}media/{stem}.jpg"'
        page, _, anchor = url.partition("#")
        page = REDIRECTS.get(page, page)
        target = "" if page == "Home" else page + "/"
        return f'{attr}="{rel}{target}{"#" + anchor if anchor else ""}"'
    return LINK.sub(fix, body)


def render_md(text):
    md = markdown.Markdown(extensions=["tables", "fenced_code", "toc", "sane_lists"],
                           extension_configs={"toc": {"permalink": "#", "permalink_class": "anchor"}})
    out = md.convert(text)
    return out, md.toc_tokens


def plain(html_text):
    html_text = re.sub(r'<a class="anchor"[^>]*>.*?</a>', "", html_text)
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", html_text))).strip()


TIER_INFO = [("Redstone", "DeepNull", "#c62121"), ("Lapis", "MK II", "#3a63cf"), ("Iron", "MK III", "#ebebeb"),
             ("Gold", "MK IV", "#eae31c"), ("Diamond", "MK V", "#29afce"), ("Emerald", "MK VI", "#0fdd74"),
             ("Creative", "Creative", "#9718e4")]


def hero(rel, version, mc):
    cells = "".join(
        f'<li style="--t:{c}"><span class="slot"><img src="{rel}tiers/deepnull-{n.lower()}.png" alt="" width="64" height="64">'
        f'<img class="damp" src="{rel}tiers/dampnull-{n.lower()}.png" alt="" width="64" height="64"></span>'
        f'<b>{n}</b><small>{mk}</small></li>' for n, mk, c in TIER_INFO)
    return f"""<section class="hero">
  <video class="hero-bg" autoplay muted loop playsinline poster="{rel}media/home-poster.jpg" aria-hidden="true"><source src="{rel}media/home.mp4" type="video/mp4"></video>
  <div class="hero-in">
    <div class="hero-top">
    <div class="hero-copy">
    <h1 class="sr">DeepNull Reforged</h1>
    <img class="logo" src="{rel}media/logo.png" alt="DeepNull Reforged" width="820" height="284">
    <p class="lede">Portable item and fluid storage you actually use: pick a slot, place it, swap it, dock it, automate it. A modern port and expansion of <code>/dank/null</code> by p455w0rd.</p>
    <div class="cta"><a class="btn primary" href="{rel}DeepNulls/">Start with DeepNulls</a><a class="btn" href="{rel}Controls-JEI-and-Automation/">Controls</a><a class="btn" href="https://www.curseforge.com/minecraft/mc-mods/deepnull-reforged">Download</a></div>
    </div>
    <figure class="spin" id="spin" data-root="{rel}" role="button" tabindex="0" aria-label="Spinning DeepNull. Tap to change tier.">
      <figcaption><span class="spin-tier">Redstone</span> DeepNull</figcaption>
    </figure>
    <script type="module" src="{rel}spin.js"></script>
    </div>
    <ol class="lineup" aria-label="The seven tiers">{cells}</ol>
  </div>
</section>"""


def build(ctx):
    p = props()
    version = p.get("mod_version", "")
    mc = p.get("minecraft_version", "")
    me = ctx["versions"][ctx["me"]]
    if OUT.exists():
        shutil.rmtree(OUT)
    OUT.mkdir(parents=True)
    shutil.copytree(SITE / "media", OUT / "media")
    shutil.copy(ROOT / "deepnull_media_logo_just_text.png", OUT / "media" / "logo.png")
    shutil.copy(SITE / "style.css", OUT / "style.css")
    shutil.copy(SITE / "site.js", OUT / "site.js")
    shutil.copy(SITE / "spin.js", OUT / "spin.js")
    shutil.copy(SITE / "viewer.js", OUT / "viewer.js")
    model_dir = OUT / "model"
    model_dir.mkdir()
    shutil.copy(ROOT / "src/main/resources/assets/deepnullreforged/models/item/deep_null.json", model_dir / "deep_null.json")
    shutil.copy(TEX / "item/deepnull/frame.png", model_dir / "frame.png")
    for t in TIERS:
        shutil.copy(TEX / f"item/deepnull/glass_{t}.png", model_dir / f"glass_{t}.png")
    (OUT / ".nojekyll").write_text("")

    tiers_dir = OUT / "tiers"
    tiers_dir.mkdir()
    for kind in ("deepnull", "dampnull"):
        for t in TIERS:
            frame = Image.open(TEX / f"item/{kind}/frame.png").convert("RGBA")
            glass = Image.open(TEX / f"item/{kind}/glass_{t}.png").convert("RGBA")
            Image.alpha_composite(frame, glass).save(tiers_dir / f"{kind}-{t}.png")

    template = (SITE / "template.html").read_text()
    nav = read_sidebar()
    # Changelog pages are made from docs/changelogs, and only on the main site.
    logs = None
    if any(s == "Changelogs" for _, s, _ in nav) and (ROOT / "docs" / "changelogs").is_dir():
        logs = Changelogs(ROOT / "docs" / "changelogs", lambda spec: icon_file(spec, version))
        at = [s for _, s, _ in nav].index("Changelogs") + 1
        nav[at:at] = [(v, s, 1) for v, s in logs.nav()]
    order = [slug for _, slug, _ in nav if not slug.startswith("Changelog-")]  # version pages link their own neighbours
    titles = {slug: title for title, slug, _ in nav}
    pages = sorted(x.stem for x in WIKI.glob("*.md") if not x.stem.startswith("_"))
    icons = {slug: icon_file(spec, version) for slug, spec in ICONS.items()}
    if logs:
        pages += ["Changelogs"] + [s for _, s in logs.nav()]
        icons.update({s: icon_file(spec, version) for s, spec in logs.icons().items()})
    icons = {k: v for k, v in icons.items() if v}
    grids = Grids(ROOT, OUT, mc, block_dirs(version))
    book = RecipeBook(grids)
    stage_models(grids.vanilla)
    index = []

    for slug in pages:
        if slug in REDIRECTS:
            target = REDIRECTS[slug]
            d = OUT / slug
            d.mkdir()
            (d / "index.html").write_text(
                f'<!DOCTYPE html><meta charset="utf-8"><title>Moved</title>'
                f'<meta http-equiv="refresh" content="0; url=../{target}/">'
                f'<link rel="canonical" href="../{target}/"><p>This page moved to <a href="../{target}/">{target}</a>.</p>')
            continue
        is_home = slug == "Home"
        rel = "" if is_home else "../"
        log = logs is not None and slug.startswith("Changelog")
        if log:
            title, body, heads = logs.page(slug, rel)
            toc = [{"level": 2, "id": i, "name": html.escape(n)} for i, n in heads]
        else:
            src = (WIKI / f"{slug}.md").read_text()
            m = re.match(r"#\s+(.+)\n", src)
            title = m.group(1).strip() if m else titles.get(slug, slug)
            src = src[m.end():] if m else src
            if is_home:
                src = re.sub(r"^\s*!\[[^\]]*\]\(images/home\.gif\)\s*", "", src)
            # Keep neighbouring version notes apart; Markdown would join them into one quote.
            src = re.sub(r"\n\s*\n(?=> \[!edition )", "\n\n<!-- -->\n\n", src)
            body, toc = render_md(src)
            body = rewrite_links(body, rel)
            body = edition_notes(body)
            # A notice with data-until goes away by itself once the wiki reaches that mod version.
            body = re.sub(r'<p class="unreleased" data-until="([\d.]+)">.*?</p>\s*',
                          lambda m: m.group(0) if number(version) < number(m.group(1)) else "", body, flags=re.S)
            # Pages may point into the site root ({{root}}) or the newest unreleased version ({{unreleased}}).
            upcoming = next((v for v in ctx["versions"] if v.get("unreleased")), None)
            body = body.replace("{{root}}", rel).replace("{{unreleased}}", rel + (upcoming["dir"] if upcoming else ""))
            crafts = grids.html_for(slug, rel)
            if crafts:
                body, n = re.subn(r'(<h2 id="crafting">.*?</h2>)', lambda m: m.group(1) + crafts, body, count=1, flags=re.S)
                if not n:
                    body += '<h2 id="crafting">Crafting</h2>' + crafts
            body = book.fill(body, rel)
            body = body.replace("<table>", '<div class="tbl"><table>').replace("</table>", "</table></div>")
            for name, _, colour in TIER_INFO:
                body = body.replace(f"<td>{name}</td>", f'<td data-tier style="--tc:{colour}">{name}</td>')
            body = re.sub(r'<p><img alt="([^"]*)" src="([^"]+)" ?/?></p>',
                          r'<figure class="shot"><img src="\2" alt="\1" loading="lazy"></figure>', body)

            # The 3D view floats beside the first paragraph, after any lead screenshot.
            fig = model_figure(slug, rel)
            if fig:
                i = body.find("<p>")
                body = body[:i] + fig + body[i:] if i >= 0 else fig + body
        body = version_banner(ctx, rel) + body

        navhtml = []
        for t, s, depth in nav:
            cur = ' aria-current="page"' if s == slug else ""
            ic = f'<img src="{rel}{icons[s]}" alt="" width="16" height="16">' if s in icons else '<span class="dot"></span>'
            href = rel + ("" if s == "Home" else s + "/")
            eds = f' data-branches="{logs.in_branches(s)}"' if logs and s.startswith("Changelog-") else ""
            navhtml.append((depth, s, f'<a href="{href}"{cur}{eds}>{ic}<span>{html.escape(t)}</span></a>'))
        navhtml = nav_tree(navhtml, slug)

        h2s = [t for t in toc for t in ([t] + t.get("children", []))] if toc else []
        tochtml = "".join(f'<li class="l{t["level"]}"><a href="#{t["id"]}">{t["name"]}</a></li>' for t in h2s if t["level"] in (2, 3))

        pager = ""
        if slug in order:
            i = order.index(slug)
            prev = order[i - 1] if i > 0 else None
            nxt = order[i + 1] if i + 1 < len(order) else None
            def link(s, label, cls):
                if not s:
                    return "<span></span>"
                href = rel + ("" if s == "Home" else s + "/")
                return f'<a class="{cls}" href="{href}"><small>{label}</small><b>{html.escape(titles[s])}</b></a>'
            pager = f'<nav class="pager" aria-label="Pages">{link(prev, "Previous", "prev")}{link(nxt, "Next", "next")}</nav>'

        head_icon = f'<img class="hicon" src="{rel}{icons[slug]}" alt="" width="48" height="48">' if slug in icons else ""
        page_html = (template
                     .replace("{{title}}", html.escape(title))
                     .replace("{{doctitle}}", "DeepNull Reforged Wiki" if is_home else f"{html.escape(title)} · DeepNull Reforged Wiki")
                     .replace("{{editions}}", html.escape(json.dumps(EDITIONS, separators=(",", ":"))))
                     .replace("{{rel}}", rel)
                     .replace("{{bodyclass}}", "home" if is_home else "page")
                     .replace("{{nav}}", navhtml)
                     .replace("{{toc}}", f'<nav class="toc" aria-label="On this page"><b>On this page</b><ul>{tochtml}</ul></nav>' if tochtml and not is_home else "")
                     .replace("{{hero}}", hero(rel, version, mc) if is_home else "")
                     .replace("{{hicon}}", head_icon)
                     .replace("{{edswitch}}", "" if log else edition_switch(ctx))
                     .replace("{{content}}", body)
                     .replace("{{pager}}", pager)
                     .replace("{{edit}}", f"{REPO}/blob/{(me.get('ref') or BRANCH).split('refs/tags/')[-1].split('refs/heads/')[-1]}/docs/{'changelogs' if log else 'wiki/' + slug + '.md'}")
                     .replace("{{modvers}}", html.escape(json.dumps(ctx["public"], separators=(",", ":"))))
                     .replace("{{slug}}", "" if is_home else slug)
                     .replace("{{version}}", html.escape(version))
                     .replace("{{mc}}", html.escape(mc))
                     .replace("{{repo}}", REPO))
        dest = OUT if is_home else OUT / slug
        dest.mkdir(parents=True, exist_ok=True)
        (dest / "index.html").write_text(page_html)
        index.append({"t": title, "u": "" if is_home else slug + "/",
                      "h": [t["name"] for t in h2s], "x": plain(body)[:4000]})

    (OUT / "search.json").write_text(json.dumps(index, separators=(",", ":")))
    print(f"Built {len(index)} pages into {OUT}")
    if me["dir"]:
        return
    base = os.environ.get("SITE_BASE", "/DeepNull-Reforged/")
    nf = (template.replace("{{title}}", "Page not found").replace("{{doctitle}}", "Page not found · DeepNull Reforged Wiki")
          .replace("{{editions}}", html.escape(json.dumps(EDITIONS, separators=(",", ":")))).replace("{{rel}}", base).replace("{{bodyclass}}", "page").replace("{{hero}}", "").replace("{{hicon}}", "").replace("{{edswitch}}", "")
          .replace("{{toc}}", "").replace("{{pager}}", "").replace("{{repo}}", REPO)
          .replace("{{version}}", html.escape(version)).replace("{{mc}}", html.escape(mc))
          .replace("{{edit}}", f"{REPO}/issues").replace("{{modvers}}", "[]").replace("{{slug}}", "")
          .replace("{{nav}}", "".join(f'<li class="d{d}"><a href="{base}{"" if s == "Home" else s + "/"}"><span>{html.escape(t)}</span></a></li>' for t, s, d in nav))
          .replace("{{content}}", f'<p class="notfound">That page does not exist. It may have moved: try the search above, or go back to the <a href="{base}">wiki home</a>.</p>'))
    (OUT / "404.html").write_text(nf.replace("Edit this page on GitHub", "Report a broken link"))


def fetch_tree(ref, dest):
    """Unpacks the files at a git branch or tag of this repository into dest. Returns False if it can't."""
    try:
        subprocess.run(["git", "-C", str(CHECKOUT), "fetch", "--quiet", "--depth=1", "origin", ref], check=True)
        archive = subprocess.run(["git", "-C", str(CHECKOUT), "archive", "FETCH_HEAD", "docs/wiki", "gradle.properties",
                                  "deepnull_media_logo_just_text.png", "src/main/resources"], check=True, capture_output=True).stdout
        subprocess.run(["tar", "-x", "-C", str(dest)], input=archive, check=True)
        return True
    except (subprocess.CalledProcessError, OSError) as e:
        print(f"versions: skipping {ref} ({e})")
        return False


def write_redirects(dest, alias, v):
    """Old folder name of a renamed version: every page forwards to the same page under the new name."""
    up = "../" * alias.count("/")
    for slug in [""] + v["slugs"]:
        d = dest / slug if slug else dest
        d.mkdir(parents=True, exist_ok=True)
        target = f"{up}{'../' if slug else ''}{v['dir']}{slug + '/' if slug else ''}"
        (d / "index.html").write_text(
            f'<!DOCTYPE html><meta charset="utf-8"><title>Moved</title>'
            f'<meta http-equiv="refresh" content="0; url={target}">'
            f'<link rel="canonical" href="{target}"><p>This page moved to <a href="{target}">{target}</a>.</p>')


def main():
    """Builds every mod version in versions.json: the first is this checkout, at the site root."""
    versions = json.loads((SITE / "versions.json").read_text())
    tmp = Path(tempfile.mkdtemp(prefix="dn-site-"))
    ready = []
    try:
        for i, v in enumerate(versions):
            root = CHECKOUT
            if v.get("ref"):
                root = tmp / str(i)
                root.mkdir()
                if not fetch_tree(v["ref"], root):
                    continue
            use_tree(root, SITE_OUT / v.get("dir", ""))
            version = props().get("mod_version", "")
            ready.append(dict(v, root=root, version=version, dir=v.get("dir", ""),
                              label=v.get("label") or version + (" (unreleased)" if v.get("unreleased") else ""),
                              slugs=sorted(x.stem for x in WIKI.glob("*.md") if not x.stem.startswith("_"))))
        public = [{"l": v["label"], "d": v["dir"], "s": v["slugs"]} for v in ready]
        for i, v in enumerate(ready):
            use_tree(v["root"], SITE_OUT / v["dir"])
            build({"versions": ready, "me": i, "public": public})
        for v in ready:
            for alias in v.get("aliases", []):
                write_redirects(SITE_OUT / alias, alias, v)
    finally:
        shutil.rmtree(tmp, ignore_errors=True)


if __name__ == "__main__":
    main()
