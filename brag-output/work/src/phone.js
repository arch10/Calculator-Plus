// The app's main screen and history, laid out like the source: activity_main.xml, result_pad.xml, num_pad.xml,
// layout-h640dp/scientific_pad.xml, history_item.xml, KeypadLayout.placePads() and HistoryTransition.morph().
const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
const lerp = (a, b, t) => a + (b - a) * t;
const hex = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16));
const mix = (a, b, t) => t <= 0 ? a : t >= 1 ? b : `rgb(${hex(a).map((v, i) => Math.round(lerp(v, hex(b)[i], t))).join()})`;
const el = (tag, cls, parent, css) => { const e = document.createElement(tag); if (cls) e.className = cls; if (css) e.style.cssText = css; parent && parent.append(e); return e; };
const W = 411, H = 800, STATUS = 28, BAR = 64, TOP = STATUS + BAR, NAV = 16, BEZEL = 10;
const NEUTRAL = ['surface', 'surfaceContainer', 'surfaceContainerHigh', 'surfaceContainerHighest', 'onSurface', 'onSurfaceVariant', 'outlineVariant'];
const ACCENT = ['primary', 'onPrimary', 'primaryContainer', 'onPrimaryContainer', 'secondaryContainer', 'onSecondaryContainer'];
function theme(accent, dark) { const o = {}; for (const r of NEUTRAL) o[r] = mix(COLORS.light[r], COLORS.dark[r], dark); for (const r of ACCENT) o[r] = mix(COLORS.light[r + accent], COLORS.dark[r + accent], dark); return o; }

const KEYS = [
  ['√', '∛', '^', '!'], ['Inv', 'sin', 'cos', 'tan'], ['π', 'e', 'ln', 'log'], ['MS', 'MR', 'M+', 'M-'],
  ['%', '(', ')', 'del'], ['7', '8', '9', '÷'], ['4', '5', '6', '×'], ['1', '2', '3', '+'], ['.', '0', '=', '−']];
const kind = (k, r) => r === 3 ? 'memory' : r < 3 ? 'science' : r === 4 ? 'function' : k === '=' ? 'equal' : '÷×+−'.includes(k) ? 'operator' : 'digit';
const ROLE = { digit: ['surfaceContainerHigh', 'onSurface'], function: ['secondaryContainer', 'onSecondaryContainer'], science: ['secondaryContainer', 'onSecondaryContainer'], memory: ['surfaceContainerHighest', 'onSurface'], operator: ['primaryContainer', 'onPrimaryContainer'], equal: ['primary', 'onPrimary'] };
const TEXT = { digit: 30, function: 30, science: 20, memory: 20, operator: 34, equal: 34 };

const ctx = document.createElement('canvas').getContext('2d');
let baseShift = 0; // baseline below the top of a line-height:1 box, per px of font size
function measureFont() { ctx.font = '500 100px G'; const m = ctx.measureText('8'), A = m.fontBoundingBoxAscent / 100, D = m.fontBoundingBoxDescent / 100; baseShift = .5 + (A - D) / 2; }
const widthOf = (s, size) => { ctx.font = `500 ${size}px G`; return ctx.measureText(s).width; };
// CalculatorEditText.getVariableTextSize()
function fit(text, min, max) { let s = min; const step = (max - min) / 3, room = W - 24 - .2 * W; while (s < max - .01) { const n = Math.min(s + step, max); if (widthOf(text, n) > room) break; s = n; } return s; }

const ROWS = [ // bottom to top; made-up sums, results from the app's evaluator
  { e: 'sin(30)×2^10', r: '512', top: 666, rt: 24, rb: 24, label: 'Current' },
  { e: '75×48', r: '3,600', top: 524, rt: 4, rb: 24 },
  { e: '8÷2(2+2)', r: '16', top: 426, rt: 4, rb: 4, secret: true },
  { e: '1,299−30%', r: '909.3', top: 328, rt: 24, rb: 4, label: 'Today' },
  { e: '49.9+18%', r: '58.882', top: 186, rt: 4, rb: 24 },
  { e: '75×12', r: '900', top: 88, rt: 24, rb: 4 }];
const CARD_H = 96, CARD_L = 16, CARD_R = W - 16;

function icon(parent, name, size, stroke = 2) { const s = document.createElementNS('http://www.w3.org/2000/svg', 'svg'); s.setAttribute('viewBox', '0 0 24 24');
  s.style.cssText = `width:${size}px;height:${size}px;fill:none;stroke-width:${stroke};stroke-linecap:round;stroke-linejoin:round`;
  s.innerHTML = ICONS[name].map(d => `<path d="${d}"/>`).join(''); parent.append(s); return s; }

function buildPhone(parent, u, withHistory = true) {
  const px = v => v * u + 'px';
  const root = el('div', 'phone', parent, `width:${px(W + 2 * BEZEL)};height:${px(H + 2 * BEZEL)};border-radius:${px(48)}`);
  const screen = el('div', '', root, `left:${px(BEZEL)};top:${px(BEZEL)};width:${px(W)};height:${px(H)};border-radius:${px(38)};overflow:hidden`);
  const box = (e, l, t, w, h) => { e.style.left = px(l); e.style.top = px(t); if (w != null) e.style.width = px(w); if (h != null) e.style.height = px(h); };
  const text = (parent, size, weight = 500) => { const e = el('div', 't', parent); e.style.fontSize = px(size); e.style.fontWeight = weight; return e; };
  const right = (e, r, base, size) => { e.style.right = px(W - r); e.style.top = px(base - baseShift * size); e.style.fontSize = px(size); };
  const left = (e, l, base, size) => { e.style.left = px(l); e.style.top = px(base - baseShift * size); e.style.fontSize = px(size); };

  // history, under the panel
  let hist = null, rows = [], hbar, sticker, stickerText, handle2;
  if (withHistory) {
    hist = el('div', '', screen, 'inset:0');
    rows = ROWS.map(r => { const g = el('div', '', hist, 'inset:0'), card = el('div', '', g); box(card, CARD_L, r.top, CARD_R - CARD_L, CARD_H); card.style.borderRadius = `${px(r.rt)} ${px(r.rt)} ${px(r.rb)} ${px(r.rb)}`;
      const e = text(g, 16), a = text(g, 28); e.textContent = r.e; a.textContent = r.r; right(e, CARD_R - 20, r.top + 33.5, 16); right(a, CARD_R - 20, r.top + 71, 28);
      let label; if (r.label) { label = text(hist, 14); label.textContent = r.label; left(label, 32, r.top - 13, 14); }
      return { ...r, g, card, eEl: e, aEl: a, labelEl: label }; });
    const ylab = text(hist, 14); ylab.textContent = ''; 
    sticker = el('div', 'key', hist, 'background:#FDBB04;color:#402D00;font-weight:700;letter-spacing:-.01em'); stickerText = el('i', '', sticker);
    hbar = el('div', '', hist); box(hbar, 0, 0, W, TOP);
    const back = icon(hbar, 'arrow_left', 24 * u), bin = icon(hbar, 'trash', 24 * u); box(back, 16, STATUS + 20); box(bin, W - 40, STATUS + 20);
    const title = text(hbar, 22, 400); title.textContent = 'History'; left(title, 72, STATUS + 40, 22); hbar.title2 = title;
    handle2 = el('div', '', hist); box(handle2, W / 2 - 16, 772, 32, 4); handle2.style.borderRadius = px(2);
  }
  const panel = el('div', '', screen);
  const pads = el('div', '', screen, 'inset:0'), sciPad = el('div', '', pads, 'z-index:0'), numPad = el('div', '', pads, 'z-index:1');
  const keys = {}; KEYS.forEach((row, r) => row.forEach((k, c) => { const kd = kind(k, r), e = el('div', 'key', r < 4 ? sciPad : numPad); let label;
    if (k === 'del') label = icon(e, 'delete', 24 * u); else { label = el('i', '', e); label.textContent = k; } keys[k] = { e, label, r, c, kd }; }));
  const bar = el('div', '', screen, 'inset:0');
  const icons = [icon(bar, 'history', 24 * u), icon(bar, 'share', 24 * u)]; box(icons[0], 233, STATUS + 20); box(icons[1], 281, STATUS + 20);
  const deg = text(bar, 14, 700); deg.textContent = 'DEG'; left(deg, 329, STATUS + 37, 14);
  const dots = [0, 1, 2].map(i => { const d = el('div', '', bar); box(d, 387, STATUS + 24 + i * 6, 4, 4); d.style.borderRadius = '50%'; return d; });
  const toggle = el('div', '', screen), up = icon(toggle, 'unfold_up', 28 * u), down = icon(toggle, 'unfold_down', 28 * u); box(up, 0, 0); box(down, 0, 0); up.style.transformOrigin = '50% 29.17%'; down.style.transformOrigin = '50% 70.83%';
  const handle = el('div', '', screen); handle.style.borderRadius = px(2);
  const expr = text(screen, 63), res = text(screen, 50), cursor = el('div', '', screen);
  const time = text(screen, 14); time.textContent = '9:41'; left(time, 24, 21, 14);
  const batt = el('div', '', screen); box(batt, W - 44, 10, 20, 10); batt.style.borderRadius = px(3);
  const nav = el('div', '', screen); box(nav, W / 2 - 54, H - 10, 108, 4); nav.style.borderRadius = px(2);
  const finger = el('div', '', screen, `border-radius:50%;background:rgba(30,60,120,.30);border:${px(2.5)} solid #fff;box-shadow:0 ${px(3)} ${px(14)} rgba(0,20,60,.35)`);

  let last = '';
  const api = { root, u, W: (W + 2 * BEZEL) * u, H: (H + 2 * BEZEL) * u,
    // center of a key in dp from the screen's top left
    keyCenter(k, x = 0) { const g = geometry(x), { r, c } = keys[k]; return [6 + (c + .5) * g.cw, r < 4 ? g.sciTop + 6 + (r + .5) * g.sciRow : g.numTop + g.numPad + (r - 4 + .5) * g.numRow]; },
    set(s) {
      s = { accent: '', dark: 0, text: '', result: '', x: 0, h: 0, row: 0, press: {}, pop: null, cursorOn: true, bump: 0, mark: 0, eq: 0, fingerAt: null, sticker: 0, ...s };
      const sig = JSON.stringify(s) + (s.pop ? KEYS.flatMap((row, r) => row.map((_, c) => s.pop(r, c).toFixed(3))) : ''); if (sig === last) return; last = sig;
      const T = theme(s.accent, s.dark), g = geometry(s.x), p = s.h, out = clamp(1 - p / .25);
      root.style.background = mix('#1b1d22', '#2a2d34', s.dark); root.style.boxShadow = `0 ${40 * u}px ${90 * u}px rgba(0,10,40,.34), inset 0 0 0 ${1.5 * u}px rgba(255,255,255,.16)`;
      screen.style.background = T.surface;
      const card = ROWS[s.row], dispB = g.dispB;
      const top = lerp(0, card.top, p), bottom = lerp(dispB, card.top + CARD_H, p), l = lerp(0, CARD_L, p), rr = lerp(W, CARD_R, p);
      box(panel, l, top, rr - l, bottom - top); const r1 = px(card.rt * p), r2 = px(lerp(28, card.rb, p)); panel.style.borderRadius = `${r1} ${r1} ${r2} ${r2}`; panel.style.background = T.surfaceContainer;
      // display texts, morphing into the lines of the row
      const gap = (dispB - TOP - 170) / 3, eBase = TOP + gap + 60, rBase = TOP + 2 * gap + 100 + 47;
      const eq = s.eq, eS = fit(s.text, 50, 63), rS = fit(s.result, 36, 50);
      const spans = [...s.text]; expr.innerHTML = '';
      spans.forEach((ch, i) => { const sp = el('span', '', expr); sp.textContent = ch; if (i === spans.length - 1 && s.bump > 0 && p === 0) sp.style.transform = `translateY(${-.10 * s.bump}em) scale(${1 + .22 * s.bump})`;
        if (s.mark && ch === '×') { sp.style.color = T.primary; sp.style.transform = `scale(${1 + .42 * s.mark})`; } });
      right(expr, lerp(387, CARD_R - 20, p), lerp(eBase, card.top + 33.5, p) - eq * 46, lerp(eS, 16, p)); expr.style.color = mixc(T.onSurface, T.onSurfaceVariant, p); expr.style.opacity = 1 - eq;
      res.textContent = s.result; right(res, lerp(387, CARD_R - 20, p), lerp(lerp(rBase, eBase, eq), card.top + 71, p), lerp(lerp(rS, 63, eq), 28, p)); res.style.color = mixc(T.onSurfaceVariant, T.onSurface, Math.max(p, eq)); res.style.fontWeight = 500;
      const showCursor = s.cursorOn && p === 0 && eq === 0; cursor.style.display = showCursor ? '' : 'none'; if (showCursor) { box(cursor, 387, eBase - eS * .86, 2, eS * 1.08); cursor.style.background = T.primary; }
      // toolbar
      bar.style.opacity = out; bar.style.transform = `translateY(${top * u}px)`; icons.forEach(i => i.style.stroke = T.onSurface); deg.style.color = T.primary; dots.forEach(d => d.style.background = T.onSurfaceVariant);
      const shift = bottom - dispB; box(toggle, 18, dispB - 38 + shift, 28, 28); toggle.style.opacity = out; toggle.style.stroke = T.onSurfaceVariant; up.style.transform = `rotate(${180 * s.x}deg)`; down.style.transform = `rotate(${-180 * s.x}deg)`;
      box(handle, W / 2 - 16, lerp(dispB - 12, 772, p), 32, 4); handle.style.background = T.outlineVariant;
      // pads
      pads.style.transform = `translateY(${p * (H - dispB) * u}px)`;
      box(sciPad, 0, g.sciTop, W, g.sciH); sciPad.style.background = T.surface; sciPad.style.visibility = s.x === 0 ? 'hidden' : ''; box(numPad, 0, g.numTop, W, H - g.numTop); numPad.style.background = T.surface;
      for (const k in keys) { const q = keys[k], sci = q.r < 4, rh = sci ? g.sciRow : g.numRow, r = sci ? q.r : q.r - 4, pr = s.press[k] || 0, [bg, fg] = ROLE[q.kd], w = g.cw - 8, h = rh - 8;
        box(q.e, 6 + q.c * g.cw + 4, (sci ? 6 : g.numPad) + r * rh + 4, w, h);
        q.e.style.borderRadius = px(Math.min(w, h) * lerp(.5, .25, clamp(pr * 1.4))); // squares off while pressed, as in key_shape.xml
        q.e.style.background = pr > .01 && q.kd !== 'equal' ? mixc(T[bg], T.primary, pr * 1.8) : T[bg]; const col = pr > .01 && q.kd !== 'equal' ? mixc(T[fg], T.onPrimary, (pr - .12) * 6) : T[fg];
        q.label.style.color = col; q.label.style.stroke = col; q.label.style.fontSize = px(Math.min(TEXT[q.kd], h * .75));
        let sc = 1 - .05 * pr, o = 1, ty = 0; if (s.pop) { const v = s.pop(q.r, q.c); sc *= v; }
        if (sci) { o = s.x; ty = -(1 - s.x) * rh * .35; }
        q.e.style.transform = `translateY(${ty * u}px) scale(${sc})`; q.e.style.opacity = o; q.e.style.zIndex = pr > .01 ? 2 : 1;
        q.e.style.boxShadow = pr > .02 ? `0 0 0 ${(1 - pr) * 12 * u}px ${alpha(T.primary, pr * .35)}` : 'none'; }
      // history
      if (hist) { hist.style.display = p > 0 ? '' : 'none'; if (p > 0) {
        hist.style.transform = `translateY(${(top - card.top) * u}px)`; hist.style.opacity = s.row ? clamp((p - .25) / .75) : 1; hbar.style.background = T.surface; hbar.title2.style.color = T.onSurface; hbar.querySelectorAll('svg').forEach(i => i.style.stroke = T.onSurface); handle2.style.background = 'transparent';
        rows.forEach((r, i) => { r.g.style.opacity = i === s.row ? 0 : 1; r.card.style.background = T.surfaceContainer; r.eEl.style.color = T.onSurfaceVariant; r.aEl.style.color = T.onSurface; if (r.labelEl) r.labelEl.style.color = T.primary; });
        const st = s.sticker, wd = lerp(56, 122, clamp(st)); box(sticker, CARD_R - 14 - wd, ROWS[2].top + 45, wd, 42); sticker.style.borderRadius = px(14); sticker.style.fontSize = px(24); stickerText.textContent = st > .3 ? 'Nice try' : '?'; sticker.style.transform = `rotate(${lerp(-4, -7, clamp(st))}deg) scale(${1 + .18 * (st - clamp(st))})`; sticker.style.boxShadow = `0 ${2 * u}px ${8 * u}px rgba(60,40,0,.25)`; } }
      time.style.color = T.onSurface; batt.style.background = T.onSurface; nav.style.background = T.onSurface; nav.style.opacity = .55;
      const f = s.fingerAt; finger.style.display = f ? '' : 'none'; if (f) { const d = 46 * (1 - .16 * (f[2] || 0)); box(finger, f[0] - d / 2, f[1] - d / 2, d, d); finger.style.opacity = f[3] ?? 1; }
    } };
  return api;
}
// KeypadLayout.placePads()
function geometry(x) { const kTop = .40 * H, K = H - NAV - kTop, rest = .05 * H, sciRow = (K - 12) / 9, sciH = 6 + 4 * sciRow, sTop = rest * (1 - x), nTop = sTop + sciH * x, pad = 6 * (1 - x);
  return { cw: (W - 12) / 4, dispB: (.45 - .05 * x) * H, sciTop: kTop + sTop, sciH, sciRow, numTop: kTop + nTop, numPad: pad, numRow: (K - nTop - pad - 6) / 5 }; }
const rgb = c => c[0] === '#' ? hex(c) : c.match(/[\d.]+/g).map(Number);
const mixc = (a, b, t) => { a = rgb(a); b = rgb(b); return `rgb(${[0, 1, 2].map(i => Math.round(lerp(a[i], b[i], clamp(t)))).join()})`; };
const alpha = (c, a) => `rgba(${rgb(c).slice(0, 3).join()},${a})`;
