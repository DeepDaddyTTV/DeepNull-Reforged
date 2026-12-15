// Renders the Docking Station and Null Workbench item models the way Minecraft shows them in a slot,
// for the wiki's crafting grids. Run from the repo root after `python docs/site/tools/stage_blocks.py`:
//   node docs/site/tools/render_blocks.mjs /tmp/blocks-stage docs/site/media/blocks
import { createRequire } from "module";
const { chromium } = createRequire(import.meta.url)("playwright");
import { readFileSync, writeFileSync, mkdirSync } from "fs";
import { join } from "path";

const [stage, out] = process.argv.slice(2);
mkdirSync(out, { recursive: true });
const jobs = JSON.parse(readFileSync(join(stage, "jobs.json"), "utf8"));
const page_html = `<!doctype html><body style="margin:0;background:transparent"><canvas id=c width=128 height=128></canvas>
<script type=module>
import * as THREE from "https://cdn.jsdelivr.net/npm/three@0.181.0/build/three.module.min.js";
const FACES = ["east","west","up","down","south","north"];
const SHADE = {up:1.0, down:0.5, north:0.8, south:0.8, east:0.6, west:0.6};
window.render = async (job) => {
  const loader = new THREE.TextureLoader();
  const tex = {};
  for (const [k, url] of Object.entries(job.textures)) {
    tex[k] = await new Promise(ok => loader.load(url, t => { t.magFilter = t.minFilter = THREE.NearestFilter; t.colorSpace = THREE.SRGBColorSpace; ok(t); }));
  }
  const root = new THREE.Group();
  for (const el of job.model.elements) {
    const [x1,y1,z1] = el.from, [x2,y2,z2] = el.to;
    const geo = new THREE.BoxGeometry(Math.max(x2-x1,.001), Math.max(y2-y1,.001), Math.max(z2-z1,.001));
    const uv = geo.attributes.uv;
    const mats = FACES.map((name, i) => {
      const f = el.faces && el.faces[name];
      if (!f) return null;
      const [u1,v1,u2,v2] = f.uv || [0,0,16,16];
      const o = i*4;
      let pts = [[u1,v1],[u2,v1],[u1,v2],[u2,v2]];
      const r = ((f.rotation||0)/90)|0;
      for (let k=0;k<r;k++) pts = [pts[2],pts[0],pts[3],pts[1]];
      pts.forEach((p,j) => uv.setXY(o+j, p[0]/16, 1-p[1]/16));
      const t = tex[f.texture.replace("#","")];
      const s = SHADE[name];
      return new THREE.MeshBasicMaterial({ map: t, color: new THREE.Color(s,s,s), transparent: true, alphaTest: 0.01, depthWrite: !job.translucent?.includes(f.texture.replace("#","")) });
    });
    geo.clearGroups();
    FACES.forEach((_,i) => { if (mats[i]) geo.addGroup(i*6, 6, i); });
    const mesh = new THREE.Mesh(geo, mats.map(m => m || new THREE.MeshBasicMaterial({visible:false})));
    mesh.position.set((x1+x2)/2-8, (y1+y2)/2-8, (z1+z2)/2-8);
    root.add(mesh);
  }
  const g = job.gui;
  const disp = new THREE.Group();
  disp.add(root);
  disp.rotation.order = "XYZ";
  disp.rotation.set(THREE.MathUtils.degToRad(g.rotation[0]), THREE.MathUtils.degToRad(g.rotation[1]), THREE.MathUtils.degToRad(g.rotation[2]));
  const outer = new THREE.Group();
  outer.add(disp);
  outer.scale.setScalar(g.scale[0]);
  outer.position.set(g.translation[0], g.translation[1], g.translation[2]);
  const scene = new THREE.Scene();
  scene.add(outer);
  const cam = new THREE.OrthographicCamera(-8, 8, 8, -8, -100, 100);
  cam.position.z = 50;
  const r = new THREE.WebGLRenderer({ canvas: document.getElementById("c"), alpha: true, antialias: false, preserveDrawingBuffer: true });
  r.setClearColor(0, 0);
  r.render(scene, cam);
  return r.domElement.toDataURL("image/png");
};
window.ready = true;
</script>`;
const browser = await chromium.launch({ args: ["--use-gl=swiftshader", "--enable-unsafe-swiftshader"] });
const page = await browser.newPage();
await page.setContent(page_html);
await page.waitForFunction(() => window.ready);
for (const job of jobs) {
  const data = await page.evaluate(j => window.render(j), job);
  writeFileSync(join(out, job.name + ".png"), Buffer.from(data.split(",")[1], "base64"));
  console.log("rendered", job.name);
}
await browser.close();
