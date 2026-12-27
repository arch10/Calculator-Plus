// Every frame is a pure function of t, in seconds. Words on the left, the app on the right, for the whole video.
const S = document.getElementById('stage'), TAU = Math.PI * 2;
const E = { lin: x => x, in: x => x ** 3, out: x => 1 - (1 - x) ** 3, io: x => x < .5 ? 4 * x ** 3 : 1 - (-2 * x + 2) ** 3 / 2 };
const seg = (t, a, b, e = 'io') => E[e](clamp((t - a) / (b - a)));
const spring = (t, f, z) => { if (t <= 0) return 0; const w = TAU * f, d = w * Math.sqrt(1 - z * z); return 1 - Math.exp(-z * w * t) * (Math.cos(d * t) + z * w / d * Math.sin(d * t)); };
const sp = (t, a, f = 1.9, z = .72) => spring(t - a, f, z);
const hit = (t, a, decay = 6) => t < a ? 0 : Math.min(1, (t - a) / .04) * Math.exp(-Math.max(0, t - a - .04) * decay);
const show = (e, on) => { const v = on ? '' : 'none'; if (e.style.display !== v) e.style.display = v; return on; };
const INK = '#17140F', MARK = '#FFE23D';
const svgEl = (parent, css, box) => { const s = document.createElementNS('http://www.w3.org/2000/svg', 'svg'); s.style.cssText = 'position:absolute;overflow:visible;' + css; s.setAttribute('viewBox', box); parent.append(s); return s; };

// ---------- background ----------
const bg = el('div', 'full', S), BG = [[0, '#CFE0FF'], [TL.missed, '#FFE58F'], [TL.open, '#BDEBD0'], [TL.typo, '#DCD0FF'], [TL.science, '#BFE3FF'], [TL.history, '#FFCFE1'], [TL.colors, '#D8E2FF']];
const accentAt = t => { let k = -1; const list = [...TL.accents, { t: TL.dark, a: '' }]; list.forEach((a, i) => { if (t >= a.t) k = i; }); return k < 0 ? ['', '', 0] : [k ? list[k - 1].a : '', list[k].a, seg(t, list[k].t, list[k].t + .3)]; };
const darkAt = t => seg(t, TL.dark, TL.dark + .3) * (1 - seg(t, TL.outro - .1, TL.outro + .4));
function drawBg(t) { let c = BG[0][1]; for (const [at, col] of BG.slice(1)) c = mixc(c, col, seg(t, at - .15, at + .35)); if (t > TL.colors + .4) { const [a, z, m] = accentAt(t), d = darkAt(t), q = n => mix(COLORS.light['primaryContainer' + n], COLORS.dark['primaryContainer' + n], d); c = mixc(mixc(q(a), q(z), m), '#CFE0FF', seg(t, TL.outro - .1, TL.outro + .4)); } bg.style.background = c; }

// ---------- words: a label with the feature, a question, the answer ----------
const X = 130, SIZE = 142, caps = [];
function cap(a, b, text, y, mark, size = SIZE) { const e = el('div', 'cap abs', S, `left:${X}px;top:${y}px;transform-origin:0 50%;color:${INK};font-size:${Math.min(size, 900 / measure(text, 1) * .985)}px`); if (mark) el('div', 'abs', e, `inset:.05em -.17em -.04em;background:${mark};border-radius:.2em`); const s = el('span', '', e, 'position:relative'); s.textContent = text; caps.push({ e, a, b }); }
const tags = [], tag = (a, b, text) => { const e = el('div', 'abs mid', S, `left:${X}px;top:268px;height:78px;padding:0 34px;border-radius:39px;background:${INK};color:${MARK};font-size:46px;line-height:1;white-space:pre;transform-origin:0 50%`); e.textContent = text; tags.push({ e, a, b }); };
cap(-1, TL.missed, 'Autocorrect', 392); cap(-1, TL.missed, 'for math.', 562, MARK);
tag(TL.missed + .1, TL.typo, 'Smart Calculation'); tag(TL.typo + .1, TL.science, 'Edit anywhere'); tag(TL.science + .1, TL.history, 'Scientific keys'); tag(TL.history + .1, TL.colors, 'History'); tag(TL.colors + .1, TL.outro, 'Colors');
const scene = (a, b, l1, l2, ans, at) => { cap(a + .12, b, l1, 378); cap(a + .2, b, l2, 526); cap(at, b, ans, 706, '#fff', 128); };
scene(TL.missed, TL.open, 'Missed', 'the ×?', 'Fixed.', TL.missedFix); scene(TL.open, TL.typo, 'Forgot a', 'bracket?', 'Fixed.', TL.openFix);
scene(TL.typo, TL.science, 'Made a', 'typo?', 'Tap and fix it.', TL.typo + .75); scene(TL.science, TL.history, 'Need', 'more keys?', 'Pull down.', TL.science + .6);
scene(TL.history, TL.colors, 'Need an', 'old answer?', 'Swipe down.', TL.history + .6); scene(TL.colors, TL.outro, 'Make it', 'yours.', 'Light or dark.', TL.dark);
const fade = (t, a, b) => (a < 0 ? 1 : clamp((t - a) / .2)) * (1 - seg(t, b - .22, b, 'in'));
function drawCaps(t) { for (const { e, a, b } of caps) if (show(e, t >= a && t < b)) { const k = a < 0 ? 1 : sp(t, a); e.style.opacity = fade(t, a, b); e.style.transform = `translateY(${(1 - k) * 46}px)`; } for (const { e, a, b } of tags) if (show(e, t >= a && t < b)) { e.style.opacity = fade(t, a, b); e.style.transform = `scale(${lerp(.85, 1, sp(t, a))})`; }
  const l = t >= TL.dark ? mixc(INK, '#FFFFFF', darkAt(t)) : INK; for (const c of caps) if (c.b === TL.outro) c.e.style.color = c.a === TL.dark ? INK : l; }

// ---------- the phone ----------
const U = 1.47, PY = 44, rig = el('div', 'full', S), P = buildPhone(rig, U), PX = 1440 - P.W / 2;
const G0 = geometry(0), GAP = (G0.dispB - TOP - 170) / 3, EY = TOP + GAP + 60 - 18; // middle of the expression line
const touch = (t, a, d, from, to, on, off, tapT) => { const q = seg(t, a, d); return [lerp(from[0], to[0], q), lerp(from[1], to[1], q), tapT ? hit(t, tapT, 4) : 0, seg(t, on, on + .25) * (1 - seg(t, off - .25, off))]; };
function state(t) { const press = {}, s = { press, text: '', result: '', cursorOn: t % 1 < .6 };
  const type = (seq, end) => { let cur; for (const e of seq) { if (e.key) { const v = hit(t, e.t, 5); if (v > .01) press[e.key] = Math.max(press[e.key] || 0, v); } if (t >= e.t) cur = e; } if (cur && t < end - .1) { s.text = cur.text; s.result = cur.result; } };
  if (t < TL.missed) { type(TL.titleKeys, TL.missed); if (t >= 1.5 && t < 2.5) s.hot = [1, hit(t, 1.5, 2.6)]; }
  else if (t < TL.open) { type(TL.missedKeys, TL.open); if (t >= 4 && t < 5) s.hot = [1, hit(t, 4, 2.2)]; }
  else if (t < TL.typo) type(TL.openKeys, TL.typo);
  else if (t < TL.science) { type(TL.typoKeys, TL.science); s.cur = t < TL.tapAt ? null : t < 12 ? 2 : t < 12.5 ? 1 : 2; if (!s.text) s.cur = null; if (t >= 12.5 && s.text) s.hot = [1, hit(t, 12.5, 3)]; const x = 387 - widthOf('×24', 63); if (t > 10.7 && t < 12.05) s.fingerAt = touch(t, 10.8, 11.4, [x + 60, 330], [x, EY], 10.7, 12, TL.tapAt); }
  else if (t < TL.history) { type(TL.scienceKeys, 99); s.x = seg(t, ...TL.pull); if (t > 14.5 && t < 16) s.fingerAt = touch(t, ...TL.pull, [205, 390], [205, 590], 14.5, 16); }
  else if (t < TL.colors) { s.text = '√144'; s.result = '12'; s.x = 1; s.h = seg(t, ...TL.swipe) * (1 - seg(t, ...TL.back)); if (t >= TL.back[0]) { s.row = 3; s.text = '1,299−30%'; s.result = '909.3'; } s.tapRow = [3, hit(t, TL.pick, 4)];
    if (t > 18.5 && t < 20) s.fingerAt = touch(t, ...TL.swipe, [190, 130], [190, 620], 18.5, 20); else if (t >= 20 && t < 21) s.fingerAt = [240, 376, hit(t, TL.pick, 4), seg(t, 20.02, 20.3) * (1 - seg(t, 20.65, 20.9))]; }
  else { s.x = 1 - seg(t, TL.colors - .02, TL.colors + .5); s.text = '1,299−30%'; s.result = '909.3'; s.cursorOn = false; [s.accent, s.accentTo, s.accentMix] = accentAt(t); s.dark = darkAt(t); }
  return s; }
function drawPhone(t) { P.set(state(t)); P.root.style.transform = `translate(${PX}px,${PY}px)`; }

// ---------- ending: the phone stays ----------
const GLYPH = { '+': 'M-7.1,0h14.2M0,-7.1v14.2', '−': 'M-7.1,0h14.2', '×': 'M-5.68,-5.68l11.36,11.36M5.68,-5.68l-11.36,11.36', '=': 'M-7.1,-4.45h14.2M-7.1,4.45h14.2' };
const newIcon = (parent, x, y, size) => { const e = el('div', 'abs', parent, `left:${x}px;top:${y}px;width:${size}px;height:${size}px;border-radius:${size * .275}px;background:linear-gradient(135deg,#2F86F6,#0B57D0);transform-origin:50% 50%;box-shadow:0 24px 50px rgba(0,46,104,.28)`); [['+', 41.4, 41.4], ['−', 66.6, 41.4], ['×', 41.4, 66.6], ['=', 66.6, 66.6]].forEach(([g, gx, gy]) => { const z = 20 / 72 * size; svgEl(e, `left:${(gx - 18) / 72 * size - z / 2}px;top:${(gy - 18) / 72 * size - z / 2}px;width:${z}px;height:${z}px;fill:none;stroke:#fff;stroke-width:${g === '=' ? 4.7 : 5.2};stroke-linecap:round`, '-10 -10 20 20').innerHTML = `<path d="${GLYPH[g]}"/>`; }); return e; };
const end = newIcon(S, X, 176, 220); cap(26.95, 99, 'Calculator', 440); cap(27.05, 99, 'Plus', 584); cap(27.75, 99, 'Autocorrect for math.', 780, MARK, 84);
function drawEnd(t) { if (show(end, t >= 26.7)) { end.style.opacity = clamp((t - 26.7) / .2); end.style.transform = `scale(${lerp(.6, 1, sp(t, 26.7))})`; } }

window.render = t => { drawBg(t); drawPhone(t); drawCaps(t); drawEnd(t); };
render(0);
