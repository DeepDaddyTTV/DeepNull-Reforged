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
