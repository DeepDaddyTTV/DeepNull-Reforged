(() => {
  const root = document.currentScript.dataset.root || "";
  const q = document.getElementById("q");
  const list = document.getElementById("results");
  let index = null, items = [], sel = -1;

  const esc = s => s.replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const mark = (s, terms) => terms.reduce((acc, t) => acc.replace(new RegExp("(" + t.replace(/[.*+?^${}()|[\]\\]/g, "\\$&") + ")", "ig"), "<mark>$1</mark>"), esc(s));

  async function load() {
    if (!index) index = await fetch(root + "search.json").then(r => r.json()).catch(() => []);
    return index;
  }

  function snippet(text, terms) {
    const low = text.toLowerCase();
    let at = -1;
    for (const t of terms) { at = low.indexOf(t); if (at >= 0) break; }
    if (at < 0) return text.slice(0, 120) + "…";
    const start = Math.max(0, at - 50);
    return (start ? "…" : "") + text.slice(start, start + 140) + "…";
  }

  async function search() {
    const raw = q.value.trim().toLowerCase();
    if (!raw) { list.hidden = true; return; }
    const terms = raw.split(/\s+/).filter(Boolean);
    const data = await load();
    items = data.map(p => {
      const t = p.t.toLowerCase(), h = p.h.join(" ").toLowerCase(), x = p.x.toLowerCase();
      let score = 0;
      for (const term of terms) {
        if (t.includes(term)) score += 10;
        else if (h.includes(term)) score += 4;
        else if (x.includes(term)) score += 1;
        else return null;
      }
      return { p, score };
    }).filter(Boolean).sort((a, b) => b.score - a.score).slice(0, 8);
    sel = items.length ? 0 : -1;
    list.innerHTML = items.length
      ? items.map((r, i) => `<li role="option" aria-selected="${i === sel}"><a href="${root}${r.p.u}"><b>${mark(r.p.t, terms)}</b><small>${mark(snippet(r.p.x, terms), terms)}</small></a></li>`).join("")
      : `<li class="none">No pages match “${esc(q.value)}”.</li>`;
    list.hidden = false;
  }

  function move(d) {
    if (!items.length) return;
    sel = (sel + d + items.length) % items.length;
    [...list.children].forEach((li, i) => li.setAttribute("aria-selected", i === sel));
  }

  q.addEventListener("input", search);
  q.addEventListener("focus", () => { load(); if (q.value) search(); });
  q.addEventListener("keydown", e => {
    if (e.key === "ArrowDown") { e.preventDefault(); move(1); }
    else if (e.key === "ArrowUp") { e.preventDefault(); move(-1); }
    else if (e.key === "Enter" && sel >= 0) { location.href = root + items[sel].p.u; }
    else if (e.key === "Escape") { q.value = ""; list.hidden = true; q.blur(); }
  });
  document.addEventListener("click", e => { if (!e.target.closest(".search")) list.hidden = true; });
  document.addEventListener("keydown", e => {
    if (e.key === "/" && document.activeElement !== q && !/input|textarea/i.test(document.activeElement.tagName)) { e.preventDefault(); q.focus(); }
  });

  const menu = document.querySelector(".menu");
  menu.addEventListener("click", () => {
    const open = document.body.classList.toggle("nav-open");
    menu.setAttribute("aria-expanded", open);
  });

  const toc = [...document.querySelectorAll(".toc a")];
  if (toc.length && "IntersectionObserver" in window) {
    const heads = toc.map(a => document.getElementById(decodeURIComponent(a.hash.slice(1)))).filter(Boolean);
    const io = new IntersectionObserver(es => {
      es.forEach(e => {
        if (e.isIntersecting) toc.forEach(a => a.classList.toggle("on", a.hash.slice(1) === e.target.id));
      });
    }, { rootMargin: "-70px 0px -70% 0px" });
    heads.forEach(h => io.observe(h));
  }
})();

// Loader and Minecraft version switch. Shows only the version notes that apply to the chosen edition.
(() => {
  const editions = JSON.parse(document.body.dataset.editions || "[]");
  if (!editions.length) return;
  const names = { neoforge: "NeoForge", forge: "Forge", fabric: "Fabric" };
  const KEY = "dn-edition";
  let state;
  try { state = JSON.parse(localStorage.getItem(KEY)); } catch (e) { state = null; }
  const valid = s => s && editions.some(([l, v]) => l === s.loader && v === s.mc);
  if (!valid(state)) state = { loader: editions[0][0], mc: editions[0][1], all: false };

  const matches = tokens => {
    let positive = false, hit = false;
    for (const raw of tokens) {
      const neg = raw.startsWith("!");
      const t = raw.replace(/^!/, "");
      const m = t === state.loader || t === state.mc || t === `${state.loader}-${state.mc}`;
      if (neg && m) return false;
      if (!neg) { positive = true; hit = hit || m; }
    }
    return !positive || hit;
  };

  const ver = document.querySelector(".ver");
  const baseVer = ver ? ver.textContent.split("·")[0].trim() : "";

  function apply() {
    document.querySelectorAll(".edswitch").forEach(sw => {
      sw.querySelectorAll("[data-loader]").forEach(b => b.setAttribute("aria-pressed", b.dataset.loader === state.loader));
      const sel = sw.querySelector("select.mcver");
      sel.innerHTML = editions.filter(([l]) => l === state.loader).map(([, v]) => `<option value="${v}">Minecraft ${v}</option>`).join("");
      sel.value = state.mc;
      sw.querySelector(".all input").checked = state.all;
      sw.classList.toggle("showing-all", state.all);
    });
    document.querySelectorAll(".ed").forEach(el => {
      const ok = state.all || matches(el.dataset.ed.split(/\s+/));
      el.hidden = !ok;
    });
    if (ver) ver.textContent = `${baseVer} · ${names[state.loader]} ${state.mc}`;
    try { localStorage.setItem(KEY, JSON.stringify(state)); } catch (e) {}
  }

  document.addEventListener("click", e => {
    const b = e.target.closest(".edswitch [data-loader]");
    if (!b) return;
    state.loader = b.dataset.loader;
    if (!editions.some(([l, v]) => l === state.loader && v === state.mc)) {
      state.mc = editions.find(([l]) => l === state.loader)[1];
    }
    apply();
  });
  document.addEventListener("change", e => {
    if (e.target.matches(".edswitch select.mcver")) { state.mc = e.target.value; apply(); }
    if (e.target.matches(".edswitch .all input")) { state.all = e.target.checked; apply(); }
  });
  apply();
})();

// Crafting grids: tier tabs, and tag slots that cycle through their options like a recipe viewer.
(() => {
  document.querySelectorAll(".craft-tiers").forEach(box => {
    const tabs = box.querySelectorAll("[data-tier-tab]");
    tabs.forEach(t => t.addEventListener("click", () => {
      tabs.forEach(o => o.setAttribute("aria-selected", o === t));
      box.querySelectorAll("[data-tier-pane]").forEach(p => { p.hidden = p.dataset.tierPane !== t.dataset.tierTab; });
    }));
  });
  const cyc = document.querySelectorAll(".slot[data-cycle]");
  if (!cyc.length || matchMedia("(prefers-reduced-motion: reduce)").matches) return;
  let i = 0;
  setInterval(() => {
    i++;
    cyc.forEach(s => {
      const imgs = s.querySelectorAll("img");
      imgs.forEach((im, k) => { im.hidden = k !== i % imgs.length; });
    });
  }, 1200);
})();

// Mod-version picker: opens the same page in the chosen mod version's wiki, or its home if the page isn't there.
(() => {
  const vers = JSON.parse(document.body.dataset.modvers || "[]");
  if (vers.length < 2) return;
  const root = document.querySelector("script[data-root]").dataset.root || "";
  document.addEventListener("change", e => {
    const sel = e.target.closest(".edswitch select.modver");
    if (!sel) return;
    const me = vers[sel.querySelector("option[selected]").value];
    const to = vers[sel.value];
    const slug = document.body.dataset.slug;
    const siteRoot = root + "../".repeat((me.d.match(/\//g) || []).length);
    location.href = siteRoot + to.d + (slug && to.s.includes(slug) ? slug + "/" : "") + location.hash;
  });
})();

// Sidebar groups: the toggle opens or closes a group, and the choice is remembered. The current page's group always starts open.
(() => {
  const KEY = "dn-nav-groups";
  let saved = {};
  try { saved = JSON.parse(localStorage.getItem(KEY)) || {}; } catch (e) {}
  const set = (li, open) => {
    li.querySelector(".tog").setAttribute("aria-expanded", open);
    li.querySelector("ul.sub").hidden = !open;
  };
  document.querySelectorAll(".side li.grp").forEach(li => {
    const name = li.dataset.grp;
    if (li.dataset.here !== "true" && name in saved) set(li, saved[name]);
    li.querySelector(".tog").addEventListener("click", () => {
      const open = li.querySelector(".tog").getAttribute("aria-expanded") !== "true";
      set(li, open);
      saved[name] = open;
      try { localStorage.setItem(KEY, JSON.stringify(saved)); } catch (e) {}
    });
  });
})();

// Changelog tabs: one release per loader and Minecraft version. Opens the linked one, else the reader's own edition.
(() => {
  const tabs = [...document.querySelectorAll(".cl-tabs [data-rel]")];
  if (!tabs.length) return;
  const pick = (name, focus) => tabs.forEach(t => {
    const on = t.dataset.rel === name;
    t.setAttribute("aria-selected", on);
    t.tabIndex = on ? 0 : -1;
    document.getElementById("rel-" + t.dataset.rel).hidden = !on;
    if (on && focus) t.focus();
  });
  const fromHash = () => {
    const el = location.hash && document.getElementById(decodeURIComponent(location.hash.slice(1)));
    const rel = el && el.closest(".cl-rel");
    if (!rel) return false;
    pick(rel.id.slice(4));
    el.scrollIntoView();
    return true;
  };
  tabs.forEach((t, i) => {
    t.addEventListener("click", () => { pick(t.dataset.rel); history.replaceState(null, "", "#rel-" + t.dataset.rel); });
    t.addEventListener("keydown", e => {
      const step = { ArrowRight: 1, ArrowLeft: -1 }[e.key];
      if (step) { e.preventDefault(); pick(tabs[(i + step + tabs.length) % tabs.length].dataset.rel, true); }
    });
  });
  addEventListener("hashchange", fromHash);
  let mine = "";
  try { const s = JSON.parse(localStorage.getItem("dn-edition")); mine = `${s.loader}-${s.mc}`; } catch (e) {}
  if (!fromHash()) pick((tabs.find(t => t.dataset.rel === mine) || tabs[0]).dataset.rel);
})();
