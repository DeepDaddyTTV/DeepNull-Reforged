"""Changelog pages, separated by branch (a loader and Minecraft version, such as Fabric 1.20.1).

The timeline and every version page hold all branches, and a branch menu at the top picks which one shows (site.js).
Notes live in docs/changelogs/<version>/<loader>-<mc>.md. One-line summaries are in summaries.json, under the version
or, where a branch needs its own, under <version>/<loader>-<mc>. A release that is
published on GitHub but has no file yet is read from GitHub at build time, so drafts never show up here.
"""
import html
import json
import os
import re
import urllib.request
from datetime import date

import markdown

LOADERS = {"neoforge": "NeoForge", "forge": "Forge", "fabric": "Fabric"}
API = "https://api.github.com/repos/DeepDaddyTTV/DeepNull-Reforged/releases?per_page=100"
RELEASE = "https://github.com/DeepDaddyTTV/DeepNull-Reforged/releases/tag/"
MONTHS = "January February March April May June July August September October November December".split()

# Which picture goes beside a line: the pattern that matches earliest in the text wins.
TOPICS = [(re.compile(p, re.I), icon) for p, icon in [
    (r"\bender upgrade core", "ender_upgrade_core"), (r"\bender\b", "ender_upgrade"),
    (r"\bstoneworks|\bclay\b", "stoneworks_upgrade"),
    (r"\bauto-?smelt", "auto_smelting_upgrade"), (r"\bauto-?feed|\bfood\b", "auto_feeding_upgrade"),
    (r"\badvanced compression", "advanced_compression_upgrade"), (r"\b(basic )?compression\b", "basic_compression_upgrade"),
    (r"\bfilter|\bwhitelist|\bblacklist", "filter_upgrade"), (r"\bbucket", "fluid_upgrade"),
    (r"\bchemical|\bmekanism|\bgas(es)?\b", "gas_upgrade"), (r"\bsponge", "sponge_upgrade"),
    (r"\bdeep energy", "deep_energy_upgrade"), (r"\benergy\b|\bFE\b|\bcharging", "energy_upgrade"),
    (r"\bobsidian generator", "obsidian_generator_upgrade"), (r"\bgenerator", "stone_generator_upgrade"),
    (r"\bsynchroni[sz]er|\bsync\b", "synchronizer"), (r"\bdock(s|ed|ing)?\b", "block:deepnull_dock"),
    (r"\bworkbench|\bstyl(e|es|ed|ing)\b", "block:null_workbench"),
    (r"\bdampnull|\btanks?\b|\bfluids?\b", "item:dampnull:diamond"),
    (r"\bupgrades?\b", "upgrade_core"),
]]
# Heading pictures, first match wins.
HEADS = [(re.compile(p, re.I), icon) for p, icon in [
    (r"new|highlights|included|ported|restored", "item:deepnull:creative"), (r"fix|stability", "synchronizer"),
    (r"compat|requires|target|integration|jei", "block:deepnull_dock"), (r"note|differences|known|technical", "filter"),
]]


def key(version):
    return tuple(int(x) for x in version.split("."))


def tier(version):
    major, minor = key(version)[:2]
    if major < 4:
        return ["redstone", "lapis", "iron"][major - 1]
    return ["gold", "diamond", "emerald", "creative"][min(minor, 3)] if major == 4 else "creative"


def nice_date(iso):
    d = date.fromisoformat(iso)
    return f"{MONTHS[d.month - 1]} {d.day}, {d.year}"


def slug(version):
    return f"Changelog-{version}"


def edition(name):
    loader, mc = name.split("-", 1)
    return f"{LOADERS[loader]} {mc}"


def branch_key(name):
    loader, mc = name.split("-", 1)
    return list(LOADERS).index(loader), [-x for x in key(mc)]


def load(folder):
    """{version: [release, ...]}, newest version first."""
    found, tags = {}, set()
    for f in sorted(folder.glob("*/*.md")):
        head, _, text = f.read_text().partition("\n")
        m = re.match(r"<!-- tag: (\S+) \| date: (\S+)( \| early)? -->", head)
        if not m:
            raise ValueError(f"{f}: the first line needs a tag and a date")
        tags.add(m.group(1))
        found.setdefault(f.parent.name, []).append(
            {"ed": f.stem, "tag": m.group(1), "date": m.group(2), "early": bool(m.group(3)), "text": text})
    for r in published():
        m = re.fullmatch(r"v(\d+\.\d+\.\d+)-((?:neoforge|forge|fabric)-[\d.]+)", r["tag_name"])
        if m and r["tag_name"] not in tags and not r["draft"]:
            found.setdefault(m.group(1), []).append(
                {"ed": m.group(2), "tag": r["tag_name"], "date": r["published_at"][:10], "early": r["prerelease"],
                 "text": r["body"] or ""})
    for rels in found.values():
        rels.sort(key=lambda r: branch_key(r["ed"]))
    return dict(sorted(found.items(), key=lambda kv: key(kv[0]), reverse=True))


def published():
    req = urllib.request.Request(API, headers={"Accept": "application/vnd.github+json"})
    if os.environ.get("GITHUB_TOKEN"):
        req.add_header("Authorization", "Bearer " + os.environ["GITHUB_TOKEN"])
    try:
        with urllib.request.urlopen(req, timeout=30) as res:
            return json.load(res)
    except (OSError, ValueError) as e:
        print(f"changelogs: could not check GitHub for newer releases ({e})")
        return []


def md(text):
    return markdown.markdown(text, extensions=["sane_lists"])


class Changelogs:
    def __init__(self, folder, icon):
        self.icon = icon  # icon spec -> site path, or None
        self.all = load(folder)
        self.branches = {}  # branch -> its versions, newest first
        for v, rels in self.all.items():
            for r in rels:
                self.branches.setdefault(r["ed"], []).append((v, r))
        self.branches = dict(sorted(self.branches.items(), key=lambda kv: branch_key(kv[0])))
        self.summaries = json.loads((folder / "summaries.json").read_text())

    def nav(self):
        return [(v, slug(v)) for v in self.all]

    def icons(self):
        return {slug(v): f"item:deepnull:{tier(v)}" for v in self.all}

    def img(self, spec, rel, size):
        path = self.icon(spec) or self.icon("item:deepnull:emerald")
        null = ' class="null3d"' if spec.startswith("item:") else ""
        return f'<img{null} src="{rel}{path}" alt="" width="{size}" height="{size}" loading="lazy">'

    def item(self, text, version, rel):
        known = re.match(r"Known issue: *", text)
        if known:
            text = text[known.end():]
            text = text[:1].upper() + text[1:]
        first, _, more = text.partition("\n")
        hits = [(m.start(), i, icon) for i, (rx, icon) in enumerate(TOPICS) if (m := rx.search(first))]
        if re.search(r"\bDeepNull(?! Dock)", first):  # about both kinds of Null, not DampNulls alone
            hits = [h for h in hits if "dampnull" not in h[2]]
        icon = min(hits)[2] if hits else f"item:deepnull:{tier(version)}"
        body = re.sub(r"^<p>(.*?)</p>", r"\1", md(first + ("\n\n" + more if more else "")), count=1, flags=re.S)
        chip = '<span class="cl-known">Known issue</span> ' if known else ""
        return f'<li><span class="cl-ic">{self.img(icon, rel, 32)}</span><div>{chip}{body}</div></li>'

    def notes(self, text, version, rel, prefix):
        """Splits release notes into headed sections with one row per bullet."""
        out, para, items, heads, opened = [], [], [], [], False

        def flush():
            nonlocal para, items
            if para:
                out.append(md("\n".join(para)))
            if items:
                out.append('<ul class="cl-list">' + "".join(self.item("\n".join(i), version, rel) for i in items) + "</ul>")
            para, items = [], []

        for line in text.replace("\r\n", "\n").split("\n"):
            m = re.match(r"(#+)\s+(.+)", line)
            if m:
                if re.search(r"DeepNull Reforged .*\d", m.group(2)):
                    continue
                flush()
                name = m.group(2).strip()
                hid = f"{prefix}-{re.sub(r'[^a-z0-9]+', '-', name.lower()).strip('-')}"
                icon = next((i for rx, i in HEADS if rx.search(name)), None)
                if icon is None:
                    hits = [(m2.start(), i, ic) for i, (rx, ic) in enumerate(TOPICS) if (m2 := rx.search(name))]
                    icon = min(hits)[2] if hits else f"item:deepnull:{tier(version)}"
                out.append(("</section>" if opened else "") + f'<section class="cl-sec"><h2 id="{hid}">{self.img(icon, rel, 40)}<span>{html.escape(name)}</span></h2>')
                heads.append((hid, name))
                opened = True
            elif line.startswith("- "):
                if para:
                    flush()
                items.append([line[2:]])
            elif items and re.match(r"\s+\S", line):
                items[-1].append(line.strip())
            elif line.strip():
                if items:
                    flush()
                para.append(line)
            elif para:
                para.append("")
        flush()
        return "".join(out) + ("</section>" if opened else ""), heads

    def summary(self, v, branch):
        return html.escape(self.summaries.get(f"{v}/{branch}") or self.summaries.get(v, ""))

    def in_branches(self, s):
        """The branches a version page has notes for, for the sidebar."""
        return " ".join(r["ed"] for r in self.all.get(s.removeprefix("Changelog-"), []))

    def menu(self, rel, here):
        """The branch dropdown. Its links work without scripts; site.js keeps the reader on the page where it can."""
        cols = []
        for loader, name in LOADERS.items():
            links = "".join(
                f'<a href="{rel}Changelogs/#{b}" data-branch="{b}"><span>{edition(b)}</span><small>{len(v)} {"release" if len(v) == 1 else "releases"}</small></a>'
                for b, v in self.branches.items() if b.startswith(loader + "-"))
            cols.append(f'<div role="group" aria-label="{name}"><b>{name}</b>{links}</div>')
        first = edition(here)
        return (f'<div class="cl-pick"><span class="cl-lab" id="cl-lab">Branch</span><details><summary aria-labelledby="cl-lab cl-now">'
                f'<span id="cl-now">{first}</span></summary><div class="cl-menu">{"".join(cols)}</div></details></div>')

    def index_page(self, rel):
        body = [self.menu(rel, next(iter(self.branches)))]
        for b, versions in self.branches.items():
            body.append(f'<section class="cl-branch" id="rel-{b}" aria-label="{edition(b)}"><p class="cl-intro">Every release for <strong>{edition(b)}</strong>, newest first.</p><ol class="cl-line">')
            for n, (v, r) in enumerate(versions):
                chip = ('<span class="cl-new">Latest</span>' if n == 0 else "") + ('<span class="cl-early">Early build</span>' if r["early"] else "")
                body.append(f'<li style="--t:var(--tier-{tier(v)})"><span class="cl-node">{self.img(f"item:deepnull:{tier(v)}", rel, 48)}</span>'
                            f'<div class="cl-card"><h2><a href="{rel}{slug(v)}/#{b}">{v}</a>{chip}<time datetime="{r["date"]}">{nice_date(r["date"])}</time></h2>'
                            f'<p>{self.summary(v, b)}</p></div></li>')
            body.append("</ol></section>")
        return "Changelogs", "".join(body), []

    def version_page(self, v, rel):
        rels = self.all[v]
        out = [self.menu(rel, rels[0]["ed"])]
        for r in rels:
            b = r["ed"]
            notes, heads = self.notes(r["text"], v, rel, b)
            jump = ""
            if len(heads) > 1:
                jump = '<nav class="cl-jump" aria-label="Sections">' + "".join(f'<a href="#{i}">{html.escape(n)}</a>' for i, n in heads) + "</nav>"
            old = ('<p class="cl-renamed">These notes mention a 4.4.0 update. That update is now called 5.0.0. '
                   f'<a href="{rel}Upcoming/">See what\'s coming</a></p>') if "4.4.0" in r["text"] else ""
            early = '<span class="cl-early">Early build</span>' if r["early"] else ""
            mine = [x for x, _ in self.branches[b]]
            i = mine.index(v)

            def step(at, label, cls):
                if not 0 <= at < len(mine):
                    return "<span></span>"
                return f'<a class="{cls}" href="{rel}{slug(mine[at])}/#{b}"><small>{label}</small><b>{mine[at]}</b></a>'
            pager = f'<nav class="pager" aria-label="{edition(b)} releases">{step(i - 1, "Newer", "prev")}{step(i + 1, "Older", "next")}</nav>' if len(mine) > 1 else ""
            out.append(f'<div class="cl-rel" id="rel-{b}" style="--t:var(--tier-{tier(v)})"><p class="cl-sum">{self.summary(v, b)}</p>'
                       f'<p class="cl-meta"><b>{edition(b)}</b>{early}<time datetime="{r["date"]}">{nice_date(r["date"])}</time>'
                       f'<a href="{RELEASE}{r["tag"]}">Release on GitHub</a></p>{old}{jump}{notes}{pager}</div>')
        return f"DeepNull Reforged {v}", "".join(out), []

    def page(self, s, rel):
        if s == "Changelogs":
            return self.index_page(rel)
        return self.version_page(s.removeprefix("Changelog-"), rel)
