const S = document.getElementById('stage'), { beat } = TL;
// ---------- easing ----------
const TAU = Math.PI * 2;
const E = { lin: x => x, in: x => x ** 3, out: x => 1 - (1 - x) ** 3, io: x => x < .5 ? 4 * x ** 3 : 1 - (-2 * x + 2) ** 3 / 2, expo: x => x >= 1 ? 1 : 1 - 2 ** (-10 * x) };
const seg = (b, b0, b1, e = 'out') => E[e](clamp((b - b0) / (b1 - b0)));
const spring = (t, f = 3.2, z = .5) => { if (t <= 0) return 0; const w = TAU * f, d = w * Math.sqrt(1 - z * z); return 1 - Math.exp(-z * w * t) * (Math.cos(d * t) + z * w / d * Math.sin(d * t)); };
const sp = (b, b0, f, z) => spring((b - b0) * beat, f, z);
const track = (b, pts) => { if (b <= pts[0][0]) return pts[0][1]; for (let i = 1; i < pts.length; i++) if (b < pts[i][0]) return lerp(pts[i - 1][1], pts[i][1], E[pts[i][2] || 'io']((b - pts[i - 1][0]) / (pts[i][0] - pts[i - 1][0]))); return pts.at(-1)[1]; };
const hit = (b, b0, decay = 9) => b < b0 ? 0 : Math.min(1, (b - b0) * beat / .03) * Math.exp(-Math.max(0, (b - b0) * beat - .03) * decay);
const show = (e, on) => { const v = on ? '' : 'none'; if (e.style.display !== v) e.style.display = v; return on; };
const pulse = b => b < 8 || b > 66 ? 0 : hit(b % 1, 0, 9);

const PAPER = '#F7F1E5', INK = '#17140F', RED = '#F0352B', MARK = '#FFE23D', BLUE = '#0B57D0';

// ---------- a red squiggle that draws itself from left to right ----------
const svgEl = (parent, css) => { const s = document.createElementNS('http://www.w3.org/2000/svg', 'svg'); s.style.cssText = 'position:absolute;overflow:visible;' + css; parent.append(s); return s; };
function squiggle(parent, w, amp, lam, stroke, color) { const s = svgEl(parent, `width:${w}px;height:${amp * 2}px;fill:none;stroke:${color};stroke-width:${stroke};stroke-linecap:round;stroke-linejoin:round`), p = document.createElementNS('http://www.w3.org/2000/svg', 'path'); s.append(p); let last = '';
  return { s, set(t, flat = 0, wob = 0) { const key = [t, flat, wob].map(v => v.toFixed(3)).join(); if (key === last) return; last = key; const n = Math.max(2, Math.round(w * t / 4)), a = amp * (1 - flat); let d = ''; for (let i = 0; i <= n; i++) { const x = w * t * i / n; d += `${i ? 'L' : 'M'}${x.toFixed(1)} ${(amp + a * Math.sin(x / lam * TAU + wob)).toFixed(1)}`; } p.setAttribute('d', d); s.style.opacity = t <= 0 ? 0 : 1; } }; }

// ---------- background: flat sheets that are pushed in, each with one long squiggle ----------
const sheets = [];
const sheet = (at, color, dir, line) => { const e = el('div', 'full', S, `background:${color}`), q = squiggle(e, 1500, 90, 520, 46, line); q.s.style.left = '-160px'; q.s.style.top = '1180px'; q.s.style.transform = 'rotate(-24deg)'; sheets.push({ at, e, q, dir }); return e; };
const paper1 = sheet(-9, PAPER, '', '#EFE6D4'); sheet(TL.title, BLUE, 'up', '#1C68E3'); sheet(12, '#FFD54A', 'left', '#FFE07A'); sheet(16, '#FF9A76', 'right', '#FFAE91'); sheet(20, '#8FE0B4', 'left', '#A8EAC6');
sheet(24.6, '#C7B5FF', 'none', '#D5C8FF'); sheet(40, '#9AD2FF', 'right', '#B4DEFF'); sheet(44, '#FFB1CF', 'left', '#FFC5DB'); const paper2 = sheet(TL.outro, PAPER, 'up', '#EFE6D4');
function drawSheets(b) { sheets.forEach((s, i) => { const next = sheets[i + 1]; if (!show(s.e, b >= s.at - .02 && (!next || b < next.at + .7))) return; const t = s.dir === 'none' ? 1 : seg(b, s.at - .02, s.at + .55, 'expo'), away = next && next.dir !== 'none' ? seg(b, next.at, next.at + .55, 'expo') : 0;
  const v = { up: [0, 1], left: [1, 0], right: [-1, 0] }, m = v[s.dir] || [0, 0], n = away ? v[next.dir] : [0, 0]; s.e.style.transform = `translate(${m[0] * (1 - t) * 1080 - n[0] * away * 420}px,${m[1] * (1 - t) * 1920 - n[1] * away * 500}px)`;
  s.q.set(1, 0, b * .5); }); }

// ---------- captions: left aligned, with a highlighter ----------
const caps = [], cap = (b0, b1, text, y, size, color, o = {}) => { const e = el('div', 'cap abs', S); e.style.cssText += `;left:${o.x ?? 80}px;top:${y}px;color:${color};font-size:${Math.min(size, 920 / measure(text, 1) * .985)}px`; let mark; if (o.mark) { mark = el('div', 'abs', e, `left:-.14em;right:-.14em;top:.08em;bottom:-.02em;background:${o.mark};border-radius:.16em;transform-origin:0 50%`); }
  const words = text.split(' ').map((w, j, a) => { const n = el('span', '', e, 'position:relative'); n.textContent = w + (j < a.length - 1 ? ' ' : ''); return n; }); caps.push({ ...o, e, words, mark, b0, b1 }); };
cap(TL.oops, 7.7, 'You forgot a bracket.', 440, 118, INK); cap(5.75, 7.75, 'Calculator Plus didn’t.', 1290, 118, INK, { mark: MARK });
cap(8.05, 11.75, 'Autocorrect.', 270, 200, '#fff'); cap(9.5, 11.8, 'But for math.', 480, 200, INK, { mark: MARK });
TL.smart.forEach(s => { cap(s.from + .12, s.from + 3.8, s.q, 250, 116, INK); cap(s.fix, s.from + 3.84, 'Fixed.', 382, 116, INK, { mark: '#fff', x: 86 }); });
[[36, 'Typo?', 'Tap it.'], [40, 'Science?', 'Pull down.'], [44, 'History?', 'Swipe down.']].forEach(([b, q, a]) => { cap(b + .15, b + 3.75, q, 250, 116, INK); cap(b + .7, b + 3.8, a, 382, 116, INK, { mark: '#fff', x: 86 }); });
function drawCaps(b) { for (const c of caps) { if (!show(c.e, b >= c.b0 && b < c.b1 + .3)) continue; const x = seg(b, c.b1, c.b1 + .25, 'in');
  if (c.mark) c.mark.style.transform = `scaleX(${seg(b, c.b0, c.b0 + .45) * (1 - x)})`;
  c.words.forEach((w, i) => { const t0 = c.b0 + i * .1, a = sp(b, t0, 3.4, .55); w.style.opacity = clamp((b - t0) / .12) * (1 - x); w.style.transform = `translate(${-x * 90}px,${(1 - a) * 70}px) rotate(${(1 - a) * -5}deg)`; }); } }

// ---------- hook ----------
const hook = el('div', 'full', paper1), HS = 290, HY = 790, hw = s => measure(s, HS), hMark = el('div', 'abs', hook, `background:${MARK};border-radius:34px;transform-origin:50% 100%`);
const hParts = [...'(3+4)×2'].map(ch => { const e = el('div', 'abs', hook, `font-size:${HS}px;line-height:1;white-space:pre;color:${INK}`); e.textContent = ch; return e; });
const hWave = squiggle(hook, hw('3+4)×2') - 30, 15, 62, 17, RED), hEq = el('div', 'abs', hook, `left:0;width:1080px;text-align:right;padding-right:86px;top:${HY + 270}px;font-size:170px;line-height:1;color:${BLUE}`); hEq.textContent = '= 14';
function drawHook(b) { if (!show(hook, b < 8.7)) return; const full = '(3+4)×2', w0 = hw('3+4)×2'), scale0 = 1, fitAll = Math.min(1, 930 / hw(full)), k = sp(b, TL.bracket, 3.2, .5), sc = lerp(scale0, fitAll, clamp(k, 0, 1.2)), wFull = hw(full) * sc;
  const jolt = hit(b, 0, 5) + hit(b, 1, 6) * .8 + hit(b, 2, 6) * .8 + hit(b, 3, 6) * .8, right = 540 + lerp(w0, hw(full), clamp(k)) * sc / 2, left = right - wFull, dx = Math.sin(b * beat * 62) * 13 * jolt * (b < 4 ? 1 : 0);
  let i = 0; for (const e of hParts) { const before = hw(full.slice(0, i)), isB = i === 0, drop = isB ? 1 - sp(b, TL.bracket - .12, 3.4, .42) : 0, bump = isB ? 0 : hit(b, TL.bracket + .02, 8) * (1 - i / 9);
    e.style.transformOrigin = '0 100%'; e.style.transform = `translate(${left + before * sc + dx + bump * 34}px,${HY + (isB ? -drop * 620 : -bump * 26)}px) scale(${sc}) rotate(${isB ? drop * 24 : 0}deg)`; e.style.opacity = isB ? clamp((b - TL.bracket + .12) / .05) : 1; e.style.color = isB ? BLUE : INK; i++; }
  const mk = sp(b, TL.bracket + .1, 3.4, .55); hMark.style.cssText += `;left:${left - 14}px;top:${HY + 40}px;width:${hw('(') * sc + 22}px;height:${250 * fitAll + 24}px;transform:scaleY(${Math.max(0, mk)});opacity:${b > TL.bracket ? 1 : 0}`;
  const go = seg(b, TL.bracket, TL.bracket + .5); hWave.s.style.left = right - w0 * sc + 15 + dx + 'px'; hWave.s.style.top = HY + 296 + 'px'; hWave.s.style.stroke = RED; hWave.s.style.opacity = 1; hWave.set((b <= 0 ? 1 : seg(b, .1, .8, 'io')) * (1 - go), go, b * beat * 5);
  const eq = sp(b, TL.fourteen, 3.2, .45); hEq.style.opacity = clamp((b - TL.fourteen) / .1); hEq.style.transform = `translateY(${(1 - eq) * 90}px) scale(${lerp(.7, 1, eq)})`; hEq.style.transformOrigin = '85% 60%'; }

// ---------- phone ----------
const rig = el('div', 'full', S), P = buildPhone(rig, 1.9), TOP_Y = 540;
const cam = b => ({ y: track(b, [[8.9, 2050], [10.2, 800, 'expo'], [11.7, 780, 'lin'], [12.5, TOP_Y, 'expo'], [23.6, TOP_Y], [24.1, 2050, 'in'], [35, 2050], [35.5, 2050], [36.5, TOP_Y, 'expo'], [47.6, TOP_Y], [48.1, 2050, 'in']]),
  r: track(b, [[8.9, 14], [10.3, -3, 'expo'], [11.8, -3], [12.6, 1.6, 'expo'], [15.8, 1.6], [16.5, -1.8, 'expo'], [19.8, -1.8], [20.5, 1.4, 'expo'], [23.6, 1.4], [24.1, 10, 'in'], [35.5, -10], [36.6, -1.4, 'expo'], [39.8, -1.4], [40.5, 1.6, 'expo'], [43.8, 1.6], [44.5, -1.2, 'expo'], [47.6, -1.2], [48.1, 9, 'in']]),
  x: track(b, [[11.9, 0], [12.1, 26, 'out'], [12.8, 0, 'io'], [15.9, 0], [16.1, -26, 'out'], [16.8, 0, 'io'], [19.9, 0], [20.1, 26, 'out'], [20.8, 0, 'io'], [39.9, 0], [40.1, -26, 'out'], [40.8, 0, 'io'], [43.9, 0], [44.1, 26, 'out'], [44.8, 0, 'io']]) });
function phoneState(b) { const press = {}, tap = (k, b0, d) => { const v = hit(b, b0, d || 11); if (v > .01) press[k] = Math.max(press[k] || 0, v); }, s = { press, text: '', result: '', cursorOn: b * beat % 1 < .6 };
  const type = seq => { let cur = null, since = 0; for (const e of seq) { if (e.key) tap(e.key, e.b); if (b >= e.b) { if (!cur || cur.result !== e.result) since = e.b; cur = e; } } if (cur) { s.text = cur.text; s.result = cur.result; if (seq !== TL.typo) s.bump = hit(b, cur.b, 14); s.cursorOn = true; s.pulseRes = hit(b, since, 9); } };
  if (b < 12.3) { s.pop = (r, c) => clamp(sp(b, 9.7 + (8 - r + c) * .09, 3.4, .52), 0, 1.25); }
  TL.smart.forEach((sc, i) => { const end = sc.from + 4; if (b >= sc.from - .2 && b < end) { type(sc.keys); if (b > end - .22 && i < 2) { s.text = s.result = ''; } }
    if (i < 2) { tap('del', end - .24, 6); }
    // the character the app put right
    if (i === 0 && b >= 13 && b < 14) s.hot = [1, hit(b, 13, 3)]; if (i === 1 && b >= 17.5 && b < 18.2) s.hot = [1, hit(b, 17.5, 4)]; });
  if (b >= 24 && b < 36) { s.text = TL.typo[0].text; s.result = TL.typo[0].result; }
  if (b >= 36 && b < 39.9) { type(TL.typo); s.cur = b < TL.tapAt ? null : b < 38 ? 2 : b < 38.5 ? 1 : 2; if (b >= 38.5) s.hot = [1, hit(b, 38.5, 5)]; tap('del', 39.76, 6); if (b >= 39.78) { s.text = s.result = ''; s.cur = null; }
    if (b > 36.5 && b < 37.9) { const g = geometry(0), gap = (g.dispB - TOP - 170) / 3; const x = 387 - widthOf('×24', 63); s.fingerAt = [lerp(x + 70, x, seg(b, 36.6, 37.15, 'io')), lerp(330, TOP + gap + 60 - 18, seg(b, 36.6, 37.15, 'io')), hit(b, TL.tapAt, 5), seg(b, 36.5, 36.8) * (1 - seg(b, 37.55, 37.85))]; } }
  if (b >= 40 && b < 44) { type(TL.science); const t = seg(b, ...TL.pull, 'io'); s.x = t; if (b > 40.1 && b < 41.6) s.fingerAt = [150, lerp(385, 585, t), seg(b, 40.2, 40.4), seg(b, 40.1, 40.35) * (1 - seg(b, 41.35, 41.6))]; }
  if (b >= 44 && b < 48.3) { const [t, r] = [TL.science.at(-1).text, TL.science.at(-1).result], back = seg(b, ...TL.back, 'io'); s.text = t; s.result = r; s.x = 1; s.h = seg(b, ...TL.swipe, 'io') * (1 - back);
    if (b >= TL.back[0]) { s.row = 3; s.text = '1,299−30%'; s.result = '909.3'; } s.tapRow = [3, hit(b, TL.pick, 6)];
    if (b > 44.15 && b < 45.7) { const q = seg(b, ...TL.swipe, 'io'); s.fingerAt = [190, lerp(110, 640, q), seg(b, 44.2, 44.4), seg(b, 44.15, 44.35) * (1 - seg(b, 45.4, 45.65))]; }
    else if (b >= 45.9 && b < 47) s.fingerAt = [250, 376, hit(b, TL.pick, 5), seg(b, 45.9, 46.2) * (1 - seg(b, 46.65, 46.9))]; }
  return s; }
const pWave = squiggle(rig, 100, 9, 34, 10, RED);
function drawPhone(b) { if (!show(rig, b >= 8.9 && b < 24.2 || b >= 35.5 && b < 48.2)) return; const c = cam(b), st = phoneState(b); P.set(st);
  P.root.style.transform = `translate(${540 - P.W / 2 + c.x}px,${c.y}px) rotate(${c.r}deg) scale(${1 + .008 * pulse(b)})`; P.root.style.transformOrigin = '50% 30%';
  // the squiggle under what would have been wrong
  const sc = TL.smart.find(s => b >= s.from && b < s.from + 4); pWave.s.style.display = 'none'; if (!sc || !st.text) return; const t = b < sc.wrong ? 0 : seg(b, sc.wrong, sc.wrong + .3), gone = seg(b, sc.fix - .15, sc.fix + .25), eS = fit(st.text, 50, 63), w = widthOf(st.text, eS), g = geometry(0), gap = (g.dispB - TOP - 170) / 3;
  if (t <= 0 || gone >= 1) return; pWave.s.style.display = ''; const inner = P.root; if (pWave.s.parentNode !== inner) inner.append(pWave.s); pWave.s.style.zIndex = 9; pWave.s.style.left = (BEZEL + 387 - w) * P.u + 'px'; pWave.s.style.top = (BEZEL + TOP + gap + 60 + 11) * P.u + 'px'; pWave.set(w * P.u / 100 * t * (1 - gone), gone, b * beat * 9); }

// ---------- some calculators against this one ----------
const vs = el('div', 'full', S), HALF = 930, them = el('div', 'abs', vs, `left:-60px;top:-60px;width:1200px;height:${HALF + 60}px;background:#CFCBC2;transform-origin:10% 100%`), us = el('div', 'abs', vs, `left:0;top:${HALF}px;width:1080px;height:${1920 - HALF}px;background:${BLUE}`);
const vLabel = (p, t, x, y, c) => { const e = el('div', 'cap abs', p, `left:${x}px;top:${y}px;font-size:72px;color:${c}`); e.textContent = t; return e; }, score = (p, x, y, bg, c) => el('div', 'abs mid', p, `left:${x}px;top:${y}px;width:92px;height:92px;border-radius:46px;background:${bg};color:${c};font-size:58px;line-height:1`);
vLabel(them, 'Some calculators', 140, 318, '#4B473F'); vLabel(us, 'Calculator Plus', 80, 66, '#fff'); const sThem = score(them, 140 + measure('Some calculators', 72) + 6, 308, '#B7B2A7', '#4B473F'), sUs = score(us, 80 + measure('Calculator Plus', 72) + 6, 56, MARK, INK);
const body = el('div', 'abs', them, 'left:140px;top:432px;width:920px;height:488px;border-radius:52px;background:#6E6A62;box-shadow:inset 0 -10px 0 rgba(0,0,0,.18),0 20px 40px rgba(60,50,30,.25)'), lcd = el('div', 'abs', body, 'left:36px;top:36px;width:848px;height:416px;border-radius:26px;background:#B9C4A6;box-shadow:inset 0 12px 26px rgba(30,40,10,.35);overflow:hidden');
const lExpr = el('div', 'abs', lcd, 'right:38px;top:34px;font-size:84px;line-height:1;font-weight:500;color:#20261A;white-space:pre');
const card = el('div', 'abs', us, 'left:80px;top:176px;width:920px;height:430px;border-radius:64px;background:#fff'), cExpr = el('div', 'abs', card, `right:92px;top:52px;font-size:104px;line-height:1;font-weight:500;color:#1A1C1E;white-space:pre`), cRes = el('div', 'abs', card, `right:92px;top:196px;font-size:190px;line-height:1;font-weight:700;color:${BLUE};white-space:pre;transform-origin:100% 60%`), cCur = el('div', 'abs', card, `right:82px;top:52px;width:5px;height:108px;border-radius:3px;background:${BLUE}`);
const vKeys = [...'789÷456×'].map((k, i) => { const op = i % 4 === 3, e = el('div', 'abs mid', us, `left:${80 + (i % 4) * 235}px;top:${650 + Math.floor(i / 4) * 172}px;width:215px;height:152px;border-radius:76px;background:${op ? '#3C7BE6' : '#1D66DF'};color:#fff;font-weight:500;font-size:${op ? 78 : 68}px;line-height:1`); e.textContent = k; return e; });
// seven segments
const SEG = { '8': 'abcdefg', E: 'adefg', r: 'eg', o: 'cdeg' }, POLY = { a: 'M9 3H71L56 18H24Z', b: 'M75 7V69L68 71L60 63V22Z', c: 'M75 137V75L68 73L60 81V122Z', d: 'M9 141H71L56 126H24Z', e: 'M5 137V75L12 73L20 81V122Z', f: 'M5 7V69L12 71L20 63V22Z', g: 'M14 72L22 64.500H58L66 72L58 79.500H22Z' };
const digits = Array.from({ length: 5 }, (_, i) => { const s = svgEl(lcd, `width:121px;height:218px;right:${38 + (4 - i) * 142}px;bottom:40px`); s.setAttribute('viewBox', '0 0 80 144'); s.innerHTML = Object.entries(POLY).map(([k, d]) => `<path data-s="${k}" d="${d}" fill="#20261A"/>`).join(''); return [...s.children]; });
const showSeg = (t, dim) => { const p = t.padStart(5, ' '); digits.forEach((d, i) => d.forEach(x => { x.style.opacity = (SEG[p[i]] || '').includes(x.dataset.s) ? .95 * dim : .06; })); };
const paste = el('div', 'abs mid', vs, `left:80px;top:${HALF - 60}px;height:120px;padding:0 48px;border-radius:60px;background:${MARK};color:${INK};font-size:64px;letter-spacing:-.02em;box-shadow:0 18px 40px rgba(0,20,60,.28);white-space:pre`); paste.textContent = 'Paste “$1,299 x 3”';
function drawVersus(b) { if (!show(vs, b >= 23.7 && b < 36.7)) return; const inn = seg(b, 23.75, 24.3, 'expo'), R = TL.rounds.findLast(r => b >= r.b) || TL.rounds[0], t = b - R.b, lost = TL.rounds.filter(r => b >= r.b + TL.win).length, fall = Math.max(0, b - TL.fall) * beat;
  const n = R.paste ? (t > .95 ? 99 : 0) : Math.max(0, Math.floor((t - .45) / R.step) + 1), wrong = hit(b, R.b + TL.lose, 6), right = sp(b, R.b + TL.win, 3.4, .42), swap = R === TL.rounds[0] ? 0 : 1 - seg(b, R.b, R.b + .15);
  lExpr.textContent = [...R.them].slice(0, n).join(''); const dim = 1 - lost * .1; showSeg(t >= TL.lose ? R.bad : n ? '' : '', (t < TL.lose + .5 && Math.floor(b * 8) % 2 ? .35 : 1) * dim); lExpr.style.opacity = dim; lcd.style.background = mixc('#B9C4A6', '#8E9680', lost / 3);
  body.style.transform = `translateX(${Math.sin(b * beat * 70) * 20 * wrong}px) rotate(${-1.2 * lost}deg)`;
  cExpr.textContent = [...R.us].slice(0, n).join(''); cRes.textContent = t >= TL.win ? R.good : ''; cRes.style.transform = `scale(${lerp(.55, 1, right)})`; cCur.style.opacity = t < TL.win ? 1 : 0;
  vKeys.forEach((e, i) => { const p = hit(b, Math.floor(b), 8) * ([5, 2, 4, 3, 0, 7, 1, 6][Math.floor(b) % 8] === i ? 1 : 0); e.style.transform = `scale(${1 - .06 * p})`; e.style.borderRadius = 76 - 34 * p + 'px'; e.style.filter = `brightness(${1 + .28 * p})`; });
  card.style.transform = `scale(${1 + .03 * hit(b, R.b + TL.win, 7) + .008 * pulse(b)})`; sThem.textContent = '0'; sUs.textContent = lost; sUs.style.transform = `scale(${1 + .5 * hit(b, R.b + TL.win, 6)}) rotate(${-14 * hit(b, R.b + TL.win, 6)}deg)`;
  them.style.transform = `translateY(${(1 - inn) * -1000 + 2600 * fall * fall * 2.6}px) rotate(${Math.min(38, 160 * fall ** 1.3)}deg)`; them.style.zIndex = fall > 0 ? 3 : 0; us.style.transform = `translateY(${(1 - inn) * 1000 + seg(b, 35.75, 36.35, 'in') * 1100}px)`;
  const pr = TL.rounds[2].b, pa = sp(b, pr + .05, 3.4, .5), pg = seg(b, pr + 1.55, pr + 1.8, 'in'); if (show(paste, b >= pr && b < pr + 1.85)) { paste.style.transform = `scale(${pa * (1 - pg) * (1 - .10 * hit(b, pr + .9, 9))}) rotate(${-2}deg)`; paste.style.transformOrigin = '30% 50%'; } }

// ---------- customization: the settings, each changing a live result ----------
const cz = el('div', 'full', S), GX = 80, GW = 920, cards = [];
const czTitle = el('div', 'cap abs', cz, 'left:80px;top:250px;font-size:128px'); czTitle.textContent = 'Make it yours.';
const tile = (id, x, y, w, h, i) => { const e = el('div', 'abs', cz, `left:${x}px;top:${y}px;width:${w}px;height:${h}px;border-radius:52px;overflow:hidden`); const c = { id, e, i, x, y, w, h }; cards.push(c); return c; };
const badge = (c, name) => { const g = el('div', 'abs mid', c.e, 'left:32px;top:30px;width:84px;height:84px;border-radius:42px'), s = svgEl(g, 'position:relative;width:46px;height:46px;stroke-width:2;stroke-linecap:round;stroke-linejoin:round'); s.setAttribute('viewBox', '0 0 24 24'); s.innerHTML = ICONS2[name].map(([d, k, w]) => `<path d="${d}" ${k === 'fill' ? 'data-f="1" fill-rule="evenodd"' : `fill="none" stroke-width="${w}"`}/>`).join(''); c.badge = g; c.icon = s; };
const label = (c, t, sub) => { c.t = el('div', 'abs', c.e, 'left:32px;top:136px;font-size:40px;line-height:1.1;letter-spacing:-.015em;white-space:pre'); c.t.textContent = t; c.s = el('div', 'abs', c.e, 'left:32px;top:186px;font-size:46px;line-height:1.1;font-weight:500;letter-spacing:-.015em;white-space:pre'); c.s.textContent = sub; };
const hero = tile('hero', GX, 420, GW, 316, 0), hE = el('div', 'abs', hero.e, 'right:48px;top:34px;font-size:64px;line-height:1;font-weight:500;white-space:pre'), hR = el('div', 'abs', hero.e, 'right:48px;top:130px;font-size:140px;line-height:1;font-weight:500;letter-spacing:-.02em;white-space:pre;transform-origin:100% 60%');
const CW = 448, CH = 262, tiles = [['sep', 'number_separator', 'Digit Grouping', '1,234,567.89'], ['dec', 'decimal_separator', 'Decimal Separator', 'Point (1,234.56)'], ['fmt', 'result_format', 'Result Format', 'Normal'], ['pre', 'precision', 'Answer Precision', '6'], ['acc', 'palette', 'Accent Color', ''], ['dark', 'brightness', 'Theme', 'Light']].map(([id, ic, t, s], i) => { const c = tile(id, GX + (i % 2) * (CW + 24), 760 + Math.floor(i / 2) * (CH + 24), CW, CH, i + 1); badge(c, ic); label(c, t, s); return c; });
const byId = Object.fromEntries(cards.map(c => [c.id, c]));
const dots = TL.accents.map((a, i) => { const e = el('div', 'abs', byId.acc.e, `left:${136 + (i % 6) * 49}px;top:${30 + Math.floor(i / 6) * 47}px;width:38px;height:38px;border-radius:50%`); return e; });
byId.acc.s.textContent = 'Blue';
const sub = (c, t) => { c.s.textContent = t; c.s.style.fontSize = Math.min(46, (CW - 64) / measure(t, 1, 500)) + 'px'; };
function drawCustom(b) { if (!show(cz, b >= 47.9 && b < 60.7)) return; const inn = seg(b, 47.95, 48.5, 'expo'); const list = TL.accents; let k = -1; list.forEach((a, i) => { if (b >= a.b) k = i; }); const dark = seg(b, TL.dark, TL.dark + .2) , prev = k > 0 ? list[k - 1].a : '', cur = k >= 0 ? list[k].a : '', m = k < 0 ? 1 : seg(b, list[k].b, list[k].b + .1, 'lin'), A = theme(prev, dark), Z = theme(cur, dark), T = Object.fromEntries(Object.keys(A).map(r => [r, mixc(A[r], Z[r], m)]));
  cz.style.transform = `translateY(${(1 - inn) * 1920 - seg(b, 60, 60.55, 'expo') * 500}px)`; cz.style.background = mixc(T.surface, T.primaryContainer, dark > 0 ? lerp(1, .55, dark) : 1); czTitle.style.color = T.primary; const ta = sp(b, 48.2, 3.2, .55); czTitle.style.transform = `translateY(${(1 - ta) * 80}px)`; czTitle.style.opacity = clamp((b - 48.2) / .15);
  const L = TL.live.findLast(l => b >= l[0]), active = b >= TL.dark && b < 59 && b < TL.dark + .8 ? 'dark' : b >= 56 ? 'acc' : L ? L[1] : '';
  hE.textContent = b >= 56 ? '22÷7' : L ? L[2] : ''; const txt = b >= 56 ? '3.142857' : L ? L[3] : TL.styles[0][1]; hR.textContent = txt; hR.style.top = (L ? L[2] : '') || b >= 56 ? '124px' : '88px'; const last = b >= 56 ? 56 : L ? L[0] : 0, pop = hit(b, last, 9); hR.style.transform = `translateY(${-14 * pop}px) scale(${Math.min(1, 824 / measure(txt, 140, 500) * 1.02) * (1 + .06 * pop)})`;
  cards.forEach(c => { const a = sp(b, TL.tiles + c.i * .07, 3, .56), on = c.id === active ? 1 : 0; c.on = on; const last2 = c.id === 'acc' ? (k >= 0 ? list[k].b : 0) : c.id === 'dark' ? TL.dark : c.id === active ? last : 0, pp = on ? hit(b, last2, 8) : 0;
    const bg = on ? T.primary : c.id === 'hero' ? T.surface : mixc(T.surface, T.surfaceContainer, dark), fg = on ? T.onPrimary : T.onSurface; c.e.style.background = bg; c.e.style.transform = `translateY(${(1 - a) * 420}px) scale(${lerp(.8, 1, a) * (1 + .045 * pp)})`; c.e.style.opacity = clamp((b - TL.tiles - c.i * .07) / .15);
    if (c.t) { c.t.style.color = fg; c.s.style.color = on ? T.onPrimary : T.onSurfaceVariant; c.badge.style.background = on ? T.primaryContainer : T.secondaryContainer; const ic = on ? T.onPrimaryContainer : T.onSecondaryContainer; for (const p of c.icon.children) p.dataset.f ? p.style.fill = ic : p.style.stroke = ic; } });
  hE.style.color = T.onSurfaceVariant; hR.style.color = T.onSurface; const val = (id, d) => TL.live.findLast(l => l[1] === id && b >= l[0])?.[4] ?? d; const st = TL.styles.findLast(x => b >= x[0]) || TL.styles[0]; sub(byId.sep, st[2]); sub(byId.dec, st[3]); byId.fmt.s.textContent = b >= 54 ? 'Normal' : val('fmt', 'Normal'); byId.pre.s.textContent = 'Precision: ' + (b >= 56 ? '6' : val('pre', '6')); byId.acc.s.textContent = cur || 'Blue'; byId.dark.s.textContent = dark > .5 ? 'Dark' : 'Light';
  dots.forEach((d, i) => { d.style.background = COLORS[dark > .5 ? 'dark' : 'light']['primary' + list[i].a]; const on = i === k; d.style.transform = `scale(${on ? 1.18 : 1})`; d.style.boxShadow = on || k < 0 && i === 11 ? `0 0 0 5px ${on ? T.onPrimary : T.onSurface}` : byId.acc.on ? `0 0 0 2px ${alpha(T.onPrimary, .5)}` : 'none'; }); }

// ---------- outro: a typo of its own ----------
S.append(paper2); // above the settings that it covers
const outro = el('div', 'full', S), NS = 920 / measure('Calculator', 1) * .985, NX = 80, NY = 800;
const word = (t, y) => { let x = NX; return [...t].map((ch, i, a) => { const e = el('div', 'abs', outro, `left:${x}px;top:${y}px;font-size:${NS}px;line-height:1;white-space:pre;letter-spacing:0;color:${INK}`); e.textContent = ch; x += measure(ch, NS); return e; }); };
const l1 = word('Calculater', NY), l2 = word('Plus', NY + NS * 1.0), good = word('Calculator', NY), oMark = el('div', 'abs', outro, `background:${MARK};border-radius:30px;transform-origin:50% 100%`); outro.prepend(oMark);
const oWave = squiggle(outro, measure('Calculater', NS) - 10, 13, 54, 15, RED); oWave.s.style.left = NX + 'px'; oWave.s.style.top = NY + NS * .95 + 'px'; const caret = el('div', 'abs', outro, `width:8px;height:${NS * .98}px;border-radius:4px;background:${BLUE}`);
const appIcon = el('div', 'abs', outro, `left:${NX}px;top:440px;width:300px;height:300px;border-radius:82px;overflow:hidden;background:linear-gradient(135deg,#2F86F6,#0B57D0);box-shadow:0 34px 70px rgba(0,46,104,.30)`);
const GLYPH = { '+': 'M-7.1,0h14.2M0,-7.1v14.2', '−': 'M-7.1,0h14.2', '×': 'M-5.68,-5.68l11.36,11.36M5.68,-5.68l-11.36,11.36', '=': 'M-7.1,-4.45h14.2M-7.1,4.45h14.2' };
const glyphs = [['+', 41.4, 41.4], ['−', 66.6, 41.4], ['×', 41.4, 66.6], ['=', 66.6, 66.6]].map(([g, x, y]) => { const w = el('div', 'abs', appIcon, `left:${(x - 18) / 72 * 300}px;top:${(y - 18) / 72 * 300}px;width:0;height:0`), z = 20 / 72 * 300, s = svgEl(w, `left:${-z / 2}px;top:${-z / 2}px;width:${z}px;height:${z}px;fill:none;stroke:#fff;stroke-width:${g === '=' ? 4.7 : 5.2};stroke-linecap:round`); s.setAttribute('viewBox', '-10 -10 20 20'); s.innerHTML = `<path d="${GLYPH[g]}"/>`; return w; });
const cta = el('div', 'abs mid', outro, `left:${NX}px;top:${NY + NS * 2 + 90}px;width:700px;height:148px;border-radius:74px;background:${INK};color:${PAPER};font-size:62px;letter-spacing:-.015em`); cta.textContent = 'Free on Google Play';
function drawOutro(b) { if (!show(outro, b >= 60)) return; const all = [...l1, ...l2], at = i => 60.3 + i * .125, n = all.filter((_, i) => b >= at(i)).length, fx = b >= TL.correct, a = sp(b, TL.correct, 3.4, .42); let gx = NX, bx = NX;
  all.forEach((e, i) => { const v = sp(b, at(i), 4, .6); e.style.opacity = b >= at(i) ? 1 : 0; e.style.transform = `translateY(${(1 - v) * 30 - (i < 10 ? Math.abs(Math.sin(b * beat * 31)) * 0 : 0)}px)`; });
  l1.forEach((e, i) => { if (fx) e.style.opacity = 0; }); const wob = Math.sin(b * beat * 60) * 9 * hit(b, TL.squiggle, 5); l1.forEach(e => e.style.marginLeft = wob + 'px');
  good.forEach((e, i) => { e.style.opacity = fx ? 1 : 0; const isO = i === 8; e.style.color = isO ? BLUE : INK; const nb = Math.max(0, 1 - Math.abs(i - 8) / 3) * hit(b, TL.correct, 7); e.style.transform = isO ? `translateY(${(1 - a) * -260}px) rotate(${(1 - a) * 40}deg)` : `translateY(${-nb * 22}px)`; });
  const ox = parseFloat(good[8].style.left), ow = measure('o', NS); oMark.style.cssText += `;left:${ox - 6}px;top:${NY + NS * .26}px;width:${ow + 12}px;height:${NS * .66}px;transform:scaleY(${Math.max(0, sp(b, TL.correct + .1, 3.4, .55))});opacity:${fx ? 1 : 0}`;
  oWave.set(seg(b, TL.squiggle, TL.squiggle + .4, 'io') * (1 - seg(b, TL.correct, TL.correct + .3)), 0, b * beat * 6);
  const li = Math.min(all.length - 1, Math.max(0, n - 1)), le = all[li]; caret.style.left = parseFloat(le.style.left) + (n ? measure(le.textContent, NS) : 0) + 6 + 'px'; caret.style.top = parseFloat(le.style.top) + 4 + 'px'; caret.style.opacity = b > 60.3 && b < TL.correct && (n < all.length || b * 2 % 1 < .6) ? 1 : 0;
  const ia = sp(b, TL.correct + .35, 2.9, .48); appIcon.style.transform = `scale(${Math.max(0, ia) * (1 + .02 * pulse(b))}) rotate(${(1 - ia) * -30}deg)`; appIcon.style.opacity = b >= TL.correct + .35 ? 1 : 0; glyphs.forEach((w, i) => { w.style.transform = `scale(${1 + .24 * hit(b, 65 + i * .25, 6)})`; });
  const ca = sp(b, TL.cta, 3, .5); cta.style.opacity = clamp((b - TL.cta) / .12); cta.style.transform = `translateY(${(1 - ca) * 90}px) scale(${1 + .03 * hit(b, 66, 6)})`; }

window.render = t => { const b = t / beat; drawSheets(b); drawHook(b); drawCaps(b); drawPhone(b); drawVersus(b); drawCustom(b); drawOutro(b); };
render(0);
