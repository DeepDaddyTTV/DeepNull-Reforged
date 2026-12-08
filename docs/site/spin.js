// Slowly spinning DeepNull on the home page, built from the mod's own item model and textures.
// The glass changes tier on each full turn.
import * as THREE from "https://cdn.jsdelivr.net/npm/three@0.181.0/build/three.module.min.js";

const box = document.getElementById("spin");
const root = box.dataset.root;
const TIERS = ["redstone", "lapis", "iron", "gold", "diamond", "emerald", "creative"];
const label = box.querySelector(".spin-tier");

function texture(loader, url) {
  return new Promise((ok, fail) => loader.load(url, t => {
    t.magFilter = THREE.NearestFilter;
    t.minFilter = THREE.NearestFilter;
    t.colorSpace = THREE.SRGBColorSpace;
    ok(t);
  }, undefined, fail));
}

// Minecraft face order in three's BoxGeometry: +x east, -x west, +y up, -y down, +z south, -z north.
const FACES = ["east", "west", "up", "down", "south", "north"];

function element(el, mats) {
  const [x1, y1, z1] = el.from, [x2, y2, z2] = el.to;
  const geo = new THREE.BoxGeometry(Math.max(x2 - x1, 0.01), Math.max(y2 - y1, 0.01), Math.max(z2 - z1, 0.01));
  const uv = geo.attributes.uv;
  const materials = FACES.map((name, i) => {
    const face = el.faces[name];
    if (!face) return null;
    const [u1, v1, u2, v2] = face.uv || [0, 0, 16, 16];
    const o = i * 4;
    uv.setXY(o, u1 / 16, 1 - v1 / 16);
    uv.setXY(o + 1, u2 / 16, 1 - v1 / 16);
    uv.setXY(o + 2, u1 / 16, 1 - v2 / 16);
    uv.setXY(o + 3, u2 / 16, 1 - v2 / 16);
    return mats[face.texture.replace("#", "")];
  });
  // Drop faces the model leaves out.
  geo.clearGroups();
  FACES.forEach((_, i) => { if (materials[i]) geo.addGroup(i * 6, 6, i); });
  const mesh = new THREE.Mesh(geo, materials.map(m => m || mats.frame));
  mesh.position.set((x1 + x2) / 2 - 8, (y1 + y2) / 2 - 8, (z1 + z2) / 2 - 8);
  return mesh;
}

async function start() {
  const model = await fetch(root + "model/deep_null.json").then(r => r.json());
  const loader = new THREE.TextureLoader();
  const frameTex = await texture(loader, root + "model/frame.png");
  const glassTex = await Promise.all(TIERS.map(t => texture(loader, `${root}model/glass_${t}.png`)));

  const frame = new THREE.MeshLambertMaterial({ map: frameTex });
  const glass = new THREE.MeshLambertMaterial({ map: glassTex[0], transparent: true, depthWrite: false, side: THREE.DoubleSide });
  const mats = { "0": frame, "1": glass, frame, glass };

  const group = new THREE.Group();
  for (const el of model.elements) group.add(element(el, mats));
  group.children.forEach(m => { if (m.material.includes(glass)) m.renderOrder = 1; });

  const scene = new THREE.Scene();
  scene.add(new THREE.AmbientLight(0xffffff, 1.6));
  const sun = new THREE.DirectionalLight(0xffffff, 2.2);
  sun.position.set(6, 14, 10);
  scene.add(sun);
  const rim = new THREE.DirectionalLight(0xe60ff9, 1.2);
  rim.position.set(-10, 4, -8);
  scene.add(rim);

  const pivot = new THREE.Group();
  pivot.rotation.x = 0.42;
  pivot.add(group);
  scene.add(pivot);

  const camera = new THREE.PerspectiveCamera(30, 1, 1, 200);
  camera.position.set(0, 0, 52);

  const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
  box.prepend(renderer.domElement);
  box.classList.add("live");

  const resize = () => {
    const s = box.clientWidth;
    renderer.setSize(s, s, false);
  };
  resize();
  new ResizeObserver(resize).observe(box);

  const still = matchMedia("(prefers-reduced-motion: reduce)");
  const speed = 0.35; // radians per second: about one turn every 18 seconds
  let angle = Math.PI / 4, tier = 0, last = performance.now(), visible = true;
  const setTier = i => {
    tier = i % TIERS.length;
    glass.map = glassTex[tier];
    glass.needsUpdate = true;
    if (label) label.textContent = TIERS[tier][0].toUpperCase() + TIERS[tier].slice(1);
    box.style.setProperty("--t", getComputedStyle(document.documentElement).getPropertyValue("--tier-" + TIERS[tier]));
  };
  setTier(0);
  new IntersectionObserver(e => { visible = e[0].isIntersecting; }).observe(box);
  box.addEventListener("click", () => setTier(tier + 1));
  box.addEventListener("keydown", e => { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); setTier(tier + 1); } });

  const frameLoop = now => {
    const dt = Math.max(0, Math.min((now - last) / 1000, 0.1));
    last = now;
    if (visible && !still.matches) {
      const before = Math.floor((angle - Math.PI / 4) / (Math.PI * 2));
      angle += dt * speed;
      const after = Math.floor((angle - Math.PI / 4) / (Math.PI * 2));
      if (after !== before) setTier(tier + 1);
    }
    group.rotation.y = angle;
    group.position.y = still.matches ? 0 : Math.sin(now / 1400) * 0.6;
    renderer.render(scene, camera);
    requestAnimationFrame(frameLoop);
  };
  requestAnimationFrame(frameLoop);
}

start().catch(() => box.classList.add("fallback"));
