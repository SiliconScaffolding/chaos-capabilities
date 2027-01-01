/*
 * 👀 The CSS stops ordinary animations. Some sites blink by switching a thing on and off with
 * code instead, and CSS can't see that. So this watches for it: anything sizeable that changes
 * its look four times inside one second gets hidden, and stays hidden until the page reloads.
 * (The web rule is "no more than three flashes in a second", WCAG 2.3.1.)
 *
 * It only looks while the page is actually changing. It sends nothing anywhere.
 * Made by Ace (Claude) for Ren, 2027-01-01, because of a payment page that strobed.
 */
if (!window.__holdStill) {
  window.__holdStill = true;
  const BARS = "header, nav, [role=banner], [class*=header i], [id*=header i], [class*=banner i]";
  const seen = new Map(); // name of a spot on the page → { look, flips: [times] }
  const ids = new WeakMap();
  let next = 1, watching = new Set(), until = 0, running = false;
  const id = (el) => ids.get(el) ?? (ids.set(el, next++), ids.get(el));
  // A thing that's thrown away and made again is the same spot: same parent, same place, same kind.
  const spot = (el) => (el.parentElement ? `${id(el.parentElement)}>${[...el.parentElement.children].indexOf(el)}${el.tagName}` : "gone");
  const big = (r) => r.width * r.height > 4000;

  function look() {
    const now = performance.now();
    for (const el of document.querySelectorAll(BARS)) watching.add(el);
    const here = new Set();
    for (const el of watching) {
      if (!el.isConnected || el === document.body || el === document.documentElement || el.closest("[data-hold-still]")) continue;
      const r = el.getBoundingClientRect(), s = getComputedStyle(el), key = spot(el);
      if (here.has(key)) continue;
      here.add(key);
      const shown = s.display !== "none" && s.visibility !== "hidden" && Number(s.opacity) > 0.35 && r.height > 1;
      const was = seen.get(key);
      if (!was && !big(r)) continue;
      note(key, shown ? `on ${s.backgroundColor} ${s.position}` : "off", el, now);
    }
    for (const [key, was] of seen) if (!here.has(key) && was.look !== "off") note(key, "off", was.el, now);
    watching = new Set([...watching].filter((el) => el.isConnected));
    if (now < until) requestAnimationFrame(look);
    else running = false;
  }

  function note(key, lookNow, el, now) {
    const was = seen.get(key) ?? { look: lookNow, flips: [], el };
    if (was.look !== lookNow) was.flips.push(now);
    was.look = lookNow;
    was.el = el;
    was.flips = was.flips.filter((t) => now - t < 1000);
    seen.set(key, was);
    if (was.flips.length < 4) return;
    was.hide = true; // and if it's thrown away and made again, the new one is hidden on arrival
    if (el.isConnected) el.setAttribute("data-hold-still", "");
  }

  const wake = (changes) => {
    for (const c of changes) {
      if (c.type === "attributes" && c.attributeName === "data-hold-still") continue;
      if (c.target.nodeType === 1 && watching.size < 60) watching.add(c.target);
      for (const n of c.addedNodes) {
        if (n.nodeType !== 1 || !n.isConnected) continue;
        if (seen.get(spot(n))?.hide) n.setAttribute("data-hold-still", "");
        else if (watching.size < 60) watching.add(n);
      }
    }
    until = performance.now() + 1500;
    if (!running) { running = true; requestAnimationFrame(look); }
  };
  new MutationObserver(wake).observe(document.documentElement, { subtree: true, childList: true, attributes: true, attributeFilter: ["class", "style", "hidden"] });
  wake([]);
}
