"""Gathers the block models and textures that render_blocks.mjs draws as slot icons.

usage: stage_blocks.py STAGE_DIR [TREE]
TREE is a checkout (or unpacked branch) to take the models from; default this one. Render a mod version
whose models differ from the site root's into docs/site/media/blocks/<mod_version>/.
"""
import base64
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from recipes import Vanilla  # noqa: E402

ROOT = Path(sys.argv[2]) if len(sys.argv) > 2 else Path(__file__).resolve().parents[3]
ASSETS = ROOT / "src/main/resources/assets/deepnullreforged"
stage = Path(sys.argv[1])
stage.mkdir(parents=True, exist_ok=True)
mc = next(l.split("=", 1)[1].strip() for l in (ROOT / "gradle.properties").read_text().splitlines() if l.startswith("minecraft_version="))
van = Vanilla(mc, str(Path.home() / ".cache/deepnull-site"))


def tex_url(ref):
    ns, _, p = ref.partition(":")
    if ns == "deepnullreforged":
        data = (ASSETS / f"textures/{p}.png").read_bytes()
    else:
        data = van.read(f"assets/{ns}/textures/{p}.png")
    return "data:image/png;base64," + base64.b64encode(data).decode()


def resolve(path):
    """Model JSON with the parent's elements, textures and display filled in."""
    m = json.loads((ASSETS / f"models/{path}.json").read_text())
    parent = m.get("parent", "")
    if parent.startswith("deepnullreforged:"):
        base = resolve(parent.split(":", 1)[1])
        base_display = dict(base.get("display", {}), **m.get("display", {}))
        m = dict(base, **{k: v for k, v in m.items() if k != "parent"})
        m["display"] = base_display
    return m


jobs = []
for name, item in (("deepnull_dock", "item/deepnull_dock"), ("null_workbench", "item/null_workbench_full"),
                   ("null_controller", "block/null_controller")):
    if not (ASSETS / f"models/{item}.json").exists():
        continue
    model = resolve(item)
    textures = {k: v for k, v in model["textures"].items() if k != "particle"}
    jobs.append({
        "name": name,
        "model": {"elements": model["elements"]},
        "gui": dict({"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625] * 3}, **model["display"]["gui"]),
        "textures": {k: tex_url(v) for k, v in textures.items()},
        "translucent": [k for k, v in textures.items() if "glass" in v or "pane" in v],
    })
(stage / "jobs.json").write_text(json.dumps(jobs))
print("staged", [j["name"] for j in jobs])
