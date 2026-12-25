const calm = matchMedia("(prefers-reduced-motion: reduce)").matches;
const $ = (s) => document.querySelector(s);

/* Card: leans towards the pointer, spins when dragged, turns over on click. */
{
  const card = $("#card"), solid = card.querySelector(".solid");
  let turn = 0, lean = { x: 0, y: 0 }, drag = null, shown = { rx: 8, ry: -14 }, moved = 0;
  const target = () => ({ rx: 8 - lean.y * 9, ry: turn + (drag ? drag.dx * 0.45 : lean.x * 13) });
  let running = false;
  const draw = () => {
    const to = target(), k = calm ? 1 : 0.13;
    shown.rx += (to.rx - shown.rx) * k;
    shown.ry += (to.ry - shown.ry) * k;
    solid.style.setProperty("--rx", shown.rx + "deg");
    solid.style.setProperty("--ry", shown.ry + "deg");
    solid.style.setProperty("--sheen", Math.sin((shown.ry * Math.PI) / 180) * 90 + "%");
    running = Math.abs(to.rx - shown.rx) + Math.abs(to.ry - shown.ry) > 0.05;
    if (running) requestAnimationFrame(draw);
  };
  const wake = () => { if (!running) { running = true; requestAnimationFrame(draw); } };
  const name = () => card.setAttribute("aria-label", (turn / 180) % 2 ? "Sample card details. Turn it back" : "Sample card. Turn it over");

  if (!calm) addEventListener("pointermove", (e) => {
    if (drag) { drag.dx = e.clientX - drag.x; moved = Math.max(moved, Math.abs(drag.dx)); }
    else if (e.pointerType === "mouse") lean = { x: (e.clientX / innerWidth) * 2 - 1, y: (e.clientY / innerHeight) * 2 - 1 };
    wake();
  });
  card.addEventListener("pointerdown", (e) => { drag = { x: e.clientX, dx: 0 }; moved = 0; });
  const drop = () => {
    if (!drag) return;
    turn = Math.round((turn + drag.dx * 0.45) / 180) * 180;
    drag = null; name(); wake();
  };
  addEventListener("pointerup", drop);
  addEventListener("pointercancel", drop);
  card.addEventListener("click", () => { if (moved < 6) { turn += 180; name(); wake(); } });
  wake();
}

/* Thread: leaves the kite, runs down the margin and ties a knot at every heading. */
{
  const page = $(".page"), svg = $(".thread"), paths = svg.querySelectorAll("path");
  const headings = [...document.querySelectorAll("[data-knot]")];
  const knots = headings.map((h) => {
    const dot = document.createElement("span");
    dot.className = "knot" + (h.closest("[data-dark]") ? " dark" : "");
    dot.style.setProperty("--under", getComputedStyle(h.closest("[data-dark]") || page).getPropertyValue("--under"));
    dot.style.width = dot.style.height = h.dataset.knot * 2 + "px";
    page.append(dot);
    return dot;
  });
  let length = 0, end = 0, start = 0;

  const layout = () => {
    const base = page.getBoundingClientRect();
    const at = (el) => { const r = el.getBoundingClientRect(); return { x: r.left - base.left, y: r.top - base.top, w: r.width, h: r.height, b: r.bottom - base.top }; };
    const spine = at($("#spine")), hero = at($(".hero"));
    const text = at(headings[0]).x;
    const margin = Math.max(14, text - Math.min(48, text * 0.42));
    const stops = headings.map((h) => { const r = at(h); return r.y + parseFloat(getComputedStyle(h).fontSize) * 0.5; });
    const w = base.width, y0 = hero.b, turnY = y0 + Math.min(70, (stops[0] - y0) * 0.6);
    // On a phone the copy fills the width, so the thread slips out to the right edge above it.
    const narrow = w <= 860, far = narrow ? w - 11 : Math.min(w - 16, spine.x + w * 0.1), drop = y0 - spine.y;
    const out = narrow ? 54 : drop * 0.72;
    const d = `M${spine.x} ${spine.y}C${spine.x + 10} ${spine.y + out * 0.62} ${far} ${spine.y + out * (narrow ? 0.2 : 0.55)} ${far} ${spine.y + out}` +
      (narrow ? `V${y0 - 20}` : "") +
      `C${far} ${turnY + 4} ${far - w * 0.12} ${turnY - 12} ${w * 0.5} ${turnY - 10}C${w * 0.24} ${turnY - 8} ${margin} ${turnY - 24} ${margin} ${turnY + 50}V${stops.at(-1)}`;
    paths.forEach((p) => p.setAttribute("d", d));
    length = paths[0].getTotalLength(); start = spine.y; end = stops.at(-1);
    paths.forEach((p) => (p.style.strokeDasharray = length));
    knots.forEach((k, i) => { k.style.left = margin + "px"; k.style.top = stops[i] + "px"; k.dataset.y = stops[i]; });

    const dark = [...document.querySelectorAll("[data-dark]")].map(at);
    const rect = (y, h) => `<rect x="0" y="${y}" width="${w}" height="${Math.max(0, h)}"/>`;
    $("#on-dark").innerHTML = dark.map((r) => rect(r.y, r.h)).join("");
    let y = 0, light = "";
    for (const r of dark) { light += rect(y, r.y - y); y = r.b; }
    $("#on-light").innerHTML = light;
    pull();
  };
  const pull = () => {
    const seen = scrollY + innerHeight * 0.72;
    const vertical = end - knots[0].dataset.y, sweep = length - vertical;
    // The sweep is longer than it is tall, so it unspools faster than the straight run.
    const first = +knots[0].dataset.y;
    const drawn = calm ? length : seen < first ? Math.max(sweep * 0.45, (sweep * (seen - start)) / (first - start)) : sweep + seen - first;
    paths.forEach((p) => (p.style.strokeDashoffset = Math.max(0, length - drawn)));
    knots.forEach((k) => k.classList.toggle("tied", calm || seen >= +k.dataset.y));
  };
  addEventListener("scroll", pull, { passive: true });
  new ResizeObserver(layout).observe(page);
  document.fonts.ready.then(layout);
}

/* Savings: fares are already discounted, so ₹90 paid at 10% off was a ₹100 fare. */
{
  const input = $("#spend"), money = (n) => "₹" + Math.round(n).toLocaleString("en-IN");
  const show = () => {
    const spend = +input.value;
    $("#spend-out").textContent = money(spend);
    $("#saved-out").textContent = money((spend * 12) / 9);
    input.style.setProperty("--at", ((spend - input.min) / (input.max - input.min)) * 100 + "%");
  };
  input.addEventListener("input", show);
  show();
}

/* Release details. The link works without this. */
fetch("https://api.github.com/repos/devnadeemashraf/tapestry/releases/latest")
  .then((r) => (r.ok ? r.json() : Promise.reject(r.status)))
  .then((release) => {
    const apk = release.assets.find((a) => a.name === "tapestry.apk");
    if (apk) $("[data-release]").textContent = `Version ${release.tag_name.replace(/^v/, "")}, ${(apk.size / 1e6).toFixed(1)} MB. Android 8 and newer with NFC`;
  })
  .catch((status) => {
    if (status !== 404) return;
    $("[data-release]").textContent = "The first release isn't out yet";
    document.querySelectorAll("[data-download]").forEach((a) => (a.href = "https://github.com/devnadeemashraf/tapestry/releases"));
  });
