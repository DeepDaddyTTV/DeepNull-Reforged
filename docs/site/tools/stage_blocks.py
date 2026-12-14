"""Gathers the item models and textures that render_blocks.mjs draws. usage: stage_blocks.py STAGE_DIR"""
import base64
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from recipes import Vanilla  # noqa: E402

ROOT = Path(__file__).resolve().parents[3]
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


jobs = []
for name, item_model, block_model in (("deepnull_dock", "item/deepnull_dock", "block/deepnull_dock"),
                                      ("null_workbench", "item/null_workbench_full", "item/null_workbench_full")):
    item = json.loads((ASSETS / f"models/{item_model}.json").read_text())
    model = json.loads((ASSETS / f"models/{block_model}.json").read_text())
    jobs.append({
        "name": name,
        "model": {"elements": model["elements"]},
        "gui": item["display"]["gui"],
        "textures": {k: tex_url(v) for k, v in model["textures"].items() if k != "particle"},
        "translucent": ["1"] if name == "null_workbench" else [],
    })
(stage / "jobs.json").write_text(json.dumps(jobs))
print("staged", len(jobs))
