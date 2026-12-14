// 3D view of an item's own model on its wiki page. It turns slowly; drag to turn it by hand.
// Nulls change glass tier on a tap and on each full turn.
import * as THREE from "https://cdn.jsdelivr.net/npm/three@0.181.0/build/three.module.min.js";

// Minecraft face order in three's BoxGeometry: +x east, -x west, +y up, -y down, +z south, -z north.
const FACES = ["east", "west", "up", "down", "south", "north"];
const AXES = { x: new THREE.Vector3(1, 0, 0), y: new THREE.Vector3(0, 1, 0), z: new THREE.Vector3(0, 0, 1) };

function loadTexture(loader, url) {
  return new Promise((ok, fail) => loader.load(url, t => {
    t.magFilter = THREE.NearestFilter;
    t.minFilter = THREE.NearestFilter;
    t.colorSpace = THREE.SRGBColorSpace;
    ok(t);
  }, undefined, fail));
}

function element(el, mats, hidden) {
  const [x1, y1, z1] = el.from, [x2, y2, z2] = el.to;
  const geo = new THREE.BoxGeometry(Math.max(x2 - x1, 0.01), Math.max(y2 - y1, 0.01), Math.max(z2 - z1, 0.01));
  const uv = geo.attributes.uv;
  const materials = FACES.map((name, i) => {
    const face = el.faces && el.faces[name];
    if (!face) return null;
    const [u1, v1, u2, v2] = face.uv || [0, 0, 16, 16];
    let pts = [[u1, v1], [u2, v1], [u1, v2], [u2, v2]];
    for (let k = 0; k < ((face.rotation || 0) / 90 | 0); k++) pts = [pts[2], pts[0], pts[3], pts[1]];
    pts.forEach((p, j) => uv.setXY(i * 4 + j, p[0] / 16, 1 - p[1] / 16));
    return mats[face.texture.replace("#", "")] || null;
  });
  geo.clearGroups();
  FACES.forEach((_, i) => { if (materials[i]) geo.addGroup(i * 6, 6, i); });
  const mesh = new THREE.Mesh(geo, materials.map(m => m || hidden));
  mesh.position.set((x1 + x2) / 2, (y1 + y2) / 2, (z1 + z2) / 2);
  const rot = el.rotation;
  if (rot && rot.angle) {
    const pivot = new THREE.Group();
    pivot.position.fromArray(rot.origin);
    mesh.position.sub(pivot.position);
    pivot.add(mesh);
    pivot.quaternion.setFromAxisAngle(AXES[rot.axis], THREE.MathUtils.degToRad(rot.angle));
    return pivot;
  }
  return mesh;
}

async function start(box) {
  const specUrl = new URL(box.dataset.spec, location.href);
  const spec = await fetch(specUrl).then(r => r.json());
  const loader = new THREE.TextureLoader();
  const translucent = new Set(spec.translucent || []);
  const mats = {};
  for (const [key, url] of Object.entries(spec.textures)) {
    const map = await loadTexture(loader, new URL(url, specUrl).href);
    mats[key] = translucent.has(key)
      ? new THREE.MeshLambertMaterial({ map, transparent: true, depthWrite: false, side: THREE.DoubleSide })
      : new THREE.MeshLambertMaterial({ map, alphaTest: 0.1 });
  }
  const tiers = spec.tiers;
  const tierMaps = tiers ? await Promise.all(tiers.urls.map(u => loadTexture(loader, new URL(u, specUrl).href))) : null;
  const hidden = new THREE.MeshBasicMaterial({ visible: false });

  const model = new THREE.Group();
  for (const el of spec.elements) model.add(element(el, mats, hidden));
  model.traverse(o => { if (o.isMesh && o.material.some(m => translucent.has(Object.keys(mats).find(k => mats[k] === m)))) o.renderOrder = 1; });

  // Centre the model and fit the camera to its size.
  const bounds = new THREE.Box3().setFromObject(model);
  const size = bounds.getSize(new THREE.Vector3());
  model.position.sub(bounds.getCenter(new THREE.Vector3()));
  const radius = size.length() / 2;

  const scene = new THREE.Scene();
  scene.add(new THREE.AmbientLight(0xffffff, 1.7));
  const sun = new THREE.DirectionalLight(0xffffff, 2.1);
  sun.position.set(6, 14, 10);
  scene.add(sun);
  const rim = new THREE.DirectionalLight(0xe60ff9, 1.1);
  rim.position.set(-10, 4, -8);
  scene.add(rim);

  const turn = new THREE.Group();
  turn.add(model);
  const tilt = new THREE.Group();
  tilt.rotation.x = 0.45;
  tilt.add(turn);
  scene.add(tilt);

  const camera = new THREE.PerspectiveCamera(30, 1, 1, 400);
  camera.position.set(0, 0, radius / Math.sin(THREE.MathUtils.degToRad(15)) * 1.02);

  const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
  box.prepend(renderer.domElement);
  box.classList.add("live");
  const resize = () => { const s = box.clientWidth; renderer.setSize(s, s, false); };
  resize();
  new ResizeObserver(resize).observe(box);

  const label = box.querySelector(".m3-tier");
  let tier = 0;
  const setTier = i => {
    if (!tiers) return;
    tier = (i + tierMaps.length) % tierMaps.length;
    mats[tiers.key].map = tierMaps[tier];
    mats[tiers.key].needsUpdate = true;
    const name = tiers.names[tier];
    if (label) label.textContent = name[0].toUpperCase() + name.slice(1);
    box.style.setProperty("--t", getComputedStyle(document.documentElement).getPropertyValue("--tier-" + name));
  };
  setTier(0);

  const still = matchMedia("(prefers-reduced-motion: reduce)");
  const speed = 0.35; // radians per second
  let angle = Math.PI / 4, pitch = 0.45, last = performance.now(), visible = true, drag = null, idleUntil = 0;
  new IntersectionObserver(e => { visible = e[0].isIntersecting; }).observe(box);

  box.addEventListener("pointerdown", e => {
    drag = { x: e.clientX, y: e.clientY, a: angle, p: pitch, moved: false };
    box.setPointerCapture(e.pointerId);
  });
  box.addEventListener("pointermove", e => {
    if (!drag) return;
    const dx = e.clientX - drag.x, dy = e.clientY - drag.y;
    if (Math.abs(dx) + Math.abs(dy) > 4) drag.moved = true;
    angle = drag.a + dx * 0.012;
    pitch = Math.max(-0.2, Math.min(1.2, drag.p + dy * 0.008));
  });
  const end = () => {
    if (drag && !drag.moved) setTier(tier + 1);
    if (drag) idleUntil = performance.now() + 2500;
    drag = null;
  };
  box.addEventListener("pointerup", end);
  box.addEventListener("pointercancel", () => { drag = null; });
  box.addEventListener("keydown", e => {
    if (e.key === "ArrowLeft" || e.key === "ArrowRight") { e.preventDefault(); angle += e.key === "ArrowLeft" ? -0.3 : 0.3; idleUntil = performance.now() + 2500; }
    if ((e.key === "Enter" || e.key === " ") && tiers) { e.preventDefault(); setTier(tier + 1); }
  });

  const loop = now => {
    const dt = Math.max(0, Math.min((now - last) / 1000, 0.1));
    last = now;
    if (visible && !drag && !still.matches && now > idleUntil) {
      const before = Math.floor((angle - Math.PI / 4) / (Math.PI * 2));
      angle += dt * speed;
      if (tiers && Math.floor((angle - Math.PI / 4) / (Math.PI * 2)) !== before) setTier(tier + 1);
    }
    turn.rotation.y = angle;
    tilt.rotation.x = pitch;
    if (visible) renderer.render(scene, camera);
    requestAnimationFrame(loop);
  };
  requestAnimationFrame(loop);
}

document.querySelectorAll(".model3d").forEach(box => start(box).catch(() => box.remove()));
