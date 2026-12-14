"""Builds the DeepNull Reforged documentation site from docs/wiki.

Usage: python docs/site/build.py [output-dir]   (default: _site)
Needs: markdown, pillow. Downloads the Minecraft client jar once for vanilla item textures (cached in ~/.cache/deepnull-site, or DN_MC_CACHE).
"""
import html
import json
import os
import re
import shutil
import sys
from pathlib import Path

import markdown
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from recipes import Grids  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
WIKI = ROOT / "docs" / "wiki"
SITE = Path(__file__).resolve().parent
TEX = ROOT / "src/main/resources/assets/deepnullreforged/textures"
OUT = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else ROOT / "_site"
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


def edition_switch():
    loaders = "".join(f'<button type="button" data-loader="{k}">{v}</button>' for k, v in LOADER_NAMES.items())
    return (f'<div class="edswitch" role="group" aria-label="Loader and Minecraft version">'
            f'<div class="seg" role="group" aria-label="Loader">{loaders}</div>'
            f'<select aria-label="Minecraft version"></select>'
            f'<label class="all"><input type="checkbox"> Show all versions</label></div>')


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
    "Versions-and-Loaders": "null:deepnull:diamond",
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


def icon_file(spec):
    """Writes the icon PNG (16x16, scaled later with pixelated rendering) and returns its site path."""
    dest = OUT / "icons"
    dest.mkdir(parents=True, exist_ok=True)
    if spec.startswith("null:"):
        _, kind, tier = spec.split(":")
        name = f"{kind}-{tier}.png"
        frame = Image.open(TEX / f"item/{kind}/frame.png").convert("RGBA")
        glass = Image.open(TEX / f"item/{kind}/glass_{tier}.png").convert("RGBA")
        Image.alpha_composite(frame, glass).save(dest / name)
    elif spec.startswith("block:"):
        # In-game slot render of a 3D block model (docs/site/tools/render_blocks.mjs).
        name = spec[6:] + ".png"
        Image.open(SITE / f"media/blocks/{name}").convert("RGBA").resize((48, 48), Image.LANCZOS).save(dest / name)
    else:
        name = spec + ".png"
        shutil.copy(TEX / f"item/{spec}.png", dest / name)
    return "icons/" + name


# Pages that show a 3D view of the item's own model: (model file, label, glass tiers or None).
MODELS = {
    "DeepNulls": ("deepnull", "DeepNull"),
    "DampNulls": ("dampnull", "DampNull"),
    "Docking-Station": ("deepnull_dock", "Docking Station"),
    "Null-Workbench": ("null_workbench", "Null Workbench"),
}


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
                shutil.copy(TEX / f"{p}.png", dest / name)
            else:
                img = vanilla.texture(ref)
                if img is None:
                    return None
                img.save(dest / name)
        return "tex/" + name

    def write(name, model_file, textures, tiers=None, translucent=()):
        m = json.loads((models / model_file).read_text())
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
    dock = json.loads((models / "block/deepnull_dock.json").read_text())["textures"]
    write("deepnull_dock", "block/deepnull_dock.json", {k: v for k, v in dock.items() if k != "particle"})
    bench = json.loads((models / "item/null_workbench_full.json").read_text())["textures"]
    write("null_workbench", "item/null_workbench_full.json", {k: v for k, v in bench.items() if k != "particle"}, translucent=["1"])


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
        if re.match(r"^[a-z]+:|^#|^/", url):
            return m.group(0)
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


def main():
    p = props()
    version = p.get("mod_version", "")
    mc = p.get("minecraft_version", "")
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
    order = [slug for _, slug, _ in nav]
    titles = {slug: title for title, slug, _ in nav}
    pages = sorted(x.stem for x in WIKI.glob("*.md") if not x.stem.startswith("_"))
    icons = {slug: icon_file(spec) for slug, spec in ICONS.items()}
    grids = Grids(ROOT, OUT, mc)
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
        crafts = grids.html_for(slug, rel)
        if crafts:
            body, n = re.subn(r'(<h2 id="crafting">.*?</h2>)', lambda m: m.group(1) + crafts, body, count=1, flags=re.S)
            if not n:
                body += '<h2 id="crafting">Crafting</h2>' + crafts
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

        navhtml = []
        for t, s, depth in nav:
            cur = ' aria-current="page"' if s == slug else ""
            ic = f'<img src="{rel}{icons[s]}" alt="" width="16" height="16">' if s in icons else '<span class="dot"></span>'
            href = rel + ("" if s == "Home" else s + "/")
            navhtml.append(f'<li class="d{depth}"><a href="{href}"{cur}>{ic}<span>{html.escape(t)}</span></a></li>')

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
                     .replace("{{nav}}", "".join(navhtml))
                     .replace("{{toc}}", f'<nav class="toc" aria-label="On this page"><b>On this page</b><ul>{tochtml}</ul></nav>' if tochtml and not is_home else "")
                     .replace("{{hero}}", hero(rel, version, mc) if is_home else "")
                     .replace("{{hicon}}", head_icon)
                     .replace("{{edswitch}}", edition_switch())
                     .replace("{{content}}", body)
                     .replace("{{pager}}", pager)
                     .replace("{{edit}}", f"{REPO}/blob/{BRANCH}/docs/wiki/{slug}.md")
                     .replace("{{version}}", html.escape(version))
                     .replace("{{mc}}", html.escape(mc))
                     .replace("{{repo}}", REPO))
        dest = OUT if is_home else OUT / slug
        dest.mkdir(parents=True, exist_ok=True)
        (dest / "index.html").write_text(page_html)
        index.append({"t": title, "u": "" if is_home else slug + "/",
                      "h": [t["name"] for t in h2s], "x": plain(body)[:4000]})

    (OUT / "search.json").write_text(json.dumps(index, separators=(",", ":")))
    base = os.environ.get("SITE_BASE", "/DeepNull-Reforged/")
    nf = (template.replace("{{title}}", "Page not found").replace("{{doctitle}}", "Page not found · DeepNull Reforged Wiki")
          .replace("{{editions}}", html.escape(json.dumps(EDITIONS, separators=(",", ":")))).replace("{{rel}}", base).replace("{{bodyclass}}", "page").replace("{{hero}}", "").replace("{{hicon}}", "").replace("{{edswitch}}", "")
          .replace("{{toc}}", "").replace("{{pager}}", "").replace("{{repo}}", REPO)
          .replace("{{version}}", html.escape(version)).replace("{{mc}}", html.escape(mc))
          .replace("{{edit}}", f"{REPO}/issues")
          .replace("{{nav}}", "".join(f'<li class="d{d}"><a href="{base}{"" if s == "Home" else s + "/"}"><span>{html.escape(t)}</span></a></li>' for t, s, d in nav))
          .replace("{{content}}", f'<p class="notfound">That page does not exist. It may have moved: try the search above, or go back to the <a href="{base}">wiki home</a>.</p>'))
    (OUT / "404.html").write_text(nf.replace("Edit this page on GitHub", "Report a broken link"))
    print(f"Built {len(index)} pages into {OUT}")


if __name__ == "__main__":
    main()
