// Every frame is a pure function of t, in seconds. One phone stays in one place; only one thing changes at a time.
const S = document.getElementById('stage'), TAU = Math.PI * 2;
const E = { lin: x => x, in: x => x ** 3, out: x => 1 - (1 - x) ** 3, io: x => x < .5 ? 4 * x ** 3 : 1 - (-2 * x + 2) ** 3 / 2 };
const seg = (t, a, b, e = 'io') => E[e](clamp((t - a) / (b - a)));
const spring = (t, f, z) => { if (t <= 0) return 0; const w = TAU * f, d = w * Math.sqrt(1 - z * z); return 1 - Math.exp(-z * w * t) * (Math.cos(d * t) + z * w / d * Math.sin(d * t)); };
const sp = (t, a, f = 1.9, z = .72) => spring(t - a, f, z);
const hit = (t, a, decay = 6) => t < a ? 0 : Math.min(1, (t - a) / .04) * Math.exp(-Math.max(0, t - a - .04) * decay);
const show = (e, on) => { const v = on ? '' : 'none'; if (e.style.display !== v) e.style.display = v; return on; };
const INK = '#17140F', MARK = '#FFE23D', BLUE = '#0B57D0', GREY = '#D8D4CC', SKY = '#CFE0FF';
const svgEl = (parent, css, box) => { const s = document.createElementNS('http://www.w3.org/2000/svg', 'svg'); s.style.cssText = 'position:absolute;overflow:visible;' + css; s.setAttribute('viewBox', box); parent.append(s); return s; };

// ---------- the wipe from old to new: one vertical line across the whole picture ----------
const edgeX = t => 1080 * (1 - .5 * seg(t, TL.wipe[0], TL.wipe[1]) - .5 * seg(t, TL.wipe[2], TL.wipe[3]));

// ---------- background ----------
const BG = [[0, SKY], [TL.title1, BLUE], [TL.typo, '#DCD0FF'], [TL.science, '#BFE3FF'], [TL.history, '#FFCFE1'], [TL.paste, '#FFE58F'], [TL.colors, '#D8E2FF'], [TL.numbers, '#C9EFD9'], [TL.title2, BLUE], [TL.missed, '#FFE58F'], [TL.open, '#BDEBD0'], [TL.plus, INK], [TL.outro, '#F7F1E5']];
const ACC_BG = t => { let c = theme('', 0).primaryContainer; for (const { t: at, a } of TL.accents) c = mixc(c, theme(a, 0).primaryContainer, seg(t, at, at + .35)); return c; };
const bgNew = el('div', 'full', S), bgOld = el('div', 'full', S, `background:${GREY}`);
function drawBg(t) { let c = BG[0][1]; for (const [at, col] of BG.slice(1)) c = mixc(c, col, seg(t, at - .15, at + .35)); if (t > TL.colors + .4 && t < TL.numbers + .4) c = mixc(ACC_BG(t), '#C9EFD9', seg(t, TL.numbers - .15, TL.numbers + .35)); bgNew.style.background = c;
  if (show(bgOld, t < TL.wipe[3])) bgOld.style.clipPath = `inset(0 ${1080 - edgeX(t)}px 0 0)`; }

// ---------- captions: always in the same two lines, one after the other ----------
const caps = [];
function cap(a, b, text, y, size, color, mark) { const e = el('div', 'cap abs', S, `left:0;width:1080px;top:${y}px;text-align:center`), i = el('span', '', e, `position:relative;color:${color};font-size:${Math.min(size, 900 / measure(text, 1) * .985)}px`); if (mark) el('div', 'abs', i, `inset:.05em -.2em -.04em;background:${mark};border-radius:.2em`); const s = el('span', '', i, 'position:relative'); s.textContent = text; caps.push({ e, i, a, b }); }
function drawCaps(t) { for (const { e, i, a, b } of caps) { if (!show(e, t >= a && t < b)) continue; const k = sp(t, a), out = seg(t, b - .25, b, 'in'); i.style.opacity = clamp((t - a) / .2) * (1 - out); i.style.transform = `translateY(${(1 - k) * 50}px) scale(${lerp(.94, 1, k)})`; } }
const Y1 = 318, Y2 = 432, SIZE = 96;
const pair = (a, b, one, two, at2 = a + .6) => { cap(a + .15, b, one, Y1, SIZE, INK); cap(at2, b, two, Y2, SIZE, INK, '#fff'); };
cap(-1, 4.2, 'This is the old', 262, 104, INK); cap(-1, 4.2, 'Calculator Plus.', 384, 104, INK);
cap(4.35, 7.1, 'Meet version 4.', 318, 120, INK);
cap(7.35, 10, 'Same calculator.', 262, 104, INK); cap(8.05, 10, 'Fresh new look.', 384, 104, INK, MARK);
cap(10.2, 13, 'New icon, too.', 384, 120, INK);
cap(13.25, 15.75, 'And a lot of', 700, 150, '#fff'); cap(13.6, 15.75, 'new features.', 880, 150, INK, MARK);
pair(TL.typo, TL.science, 'Made a typo?', 'Tap it and fix it.');
pair(TL.science, TL.history, 'Need more keys?', 'Pull down the keypad.');
pair(TL.history, TL.paste, 'Need an old answer?', 'Swipe down.');
pair(TL.paste, TL.colors, 'Copied a price?', 'Just paste it.');
pair(TL.colors, TL.numbers, 'Pick your color.', 'Six new ones.');
pair(TL.numbers, TL.title2, 'Write numbers', 'your way.', TL.numbers + .35);
cap(42.25, 43.8, 'And it still fixes', 700, 140, '#fff'); cap(42.55, 43.8, 'your mistakes.', 870, 140, INK, MARK);
cap(TL.missed + .15, TL.open, 'Missed the ×?', Y1, SIZE, INK); cap(TL.missedFix, TL.open, 'Fixed.', Y2, SIZE, INK, '#fff');
cap(TL.open + .15, TL.plus, 'Forgot a bracket?', Y1, SIZE, INK); cap(TL.openFix, TL.plus, 'Fixed.', Y2, SIZE, INK, '#fff');

// a small label that says which part of the video this is
const tags = [[TL.typo + .1, TL.title2, 'New in version 4'], [TL.missed + .1, TL.plus, 'Smart Calculation']].map(([a, b, text]) => { const e = el('div', 'abs mid', S, `left:50%;top:236px;height:64px;padding:0 30px;border-radius:32px;background:${INK};color:${MARK};font-size:40px;line-height:1;white-space:pre`); e.textContent = text; return { e, a, b }; });
function drawTags(t) { for (const { e, a, b } of tags) if (show(e, t >= a && t < b)) { e.style.opacity = clamp((t - a) / .25) * (1 - seg(t, b - .25, b, 'in')); e.style.transform = `translateX(-50%) scale(${lerp(.8, 1, sp(t, a))})`; } }

// ---------- the phone ----------
const U = 1.58, PY = 574, rig = el('div', 'full', S), P = buildPhone(rig, U), PX = 540 - P.W / 2, screen = P.root.firstChild, px = v => v * U + 'px';
const inView = [[-1, 10], [15.6, 42], [43.6, 52]];
const slide = t => { let v = 1; for (const [a, b] of inView) v = Math.min(v, Math.max(1 - (a < 0 ? 1 : sp(t, a, 1.5, .85)), seg(t, b - .15, b + .35, 'in'))); return v; };
const fingerPath = (t, a, d, from, to, tapT) => { const q = seg(t, a, d); return [lerp(from[0], to[0], q), lerp(from[1], to[1], q), tapT ? hit(t, tapT, 4) : 0]; };
const G0 = geometry(0), GAP = (G0.dispB - TOP - 170) / 3, EY = TOP + GAP + 60 - 18; // middle of the expression line
function state(t) { const press = {}, s = { press, text: '', result: '', cursorOn: t % 1 < .6 };
  const type = seq => { let cur; for (const e of seq) { if (e.key) { const v = hit(t, e.t, 5); if (v > .01) press[e.key] = Math.max(press[e.key] || 0, v); } if (t >= e.t) cur = e; } if (cur) { s.text = cur.text; s.result = cur.result; } };
  if (t < 15) { s.text = '17×24'; s.result = '408'; s.cursorOn = false; }
  else if (t < TL.science) { type(TL.typoKeys); s.text ||= '17×24'; s.result ||= '408'; s.cur = t < TL.tapAt ? null : t < 18.25 ? 3 - 1 : t < 18.75 ? 1 : 2; if (t >= 18.75) s.hot = [1, hit(t, 18.75, 3)];
    const x = 387 - widthOf('×24', 63); if (t > 16.7 && t < 18.1) s.fingerAt = [...fingerPath(t, 16.8, 17.4, [x + 60, 330], [x, EY], TL.tapAt), seg(t, 16.7, 16.95) * (1 - seg(t, 17.8, 18.05))]; }
  else if (t < TL.history) { type(TL.scienceKeys); s.x = seg(t, ...TL.pull); if (t > 20.7 && t < 22.35) s.fingerAt = [...fingerPath(t, ...TL.pull, [205, 390], [205, 590]), seg(t, 20.7, 20.95) * (1 - seg(t, 22.05, 22.3))]; }
  else if (t < TL.paste) { s.text = '√144'; s.result = '12'; s.x = 1; const back = seg(t, ...TL.back); s.h = seg(t, ...TL.swipe) * (1 - back); if (t >= TL.back[0]) { s.row = 3; s.text = '1,299−30%'; s.result = '909.3'; } s.tapRow = [3, hit(t, TL.pick, 4)];
    if (t > 25.7 && t < 27.3) s.fingerAt = [...fingerPath(t, ...TL.swipe, [190, 130], [190, 640]), seg(t, 25.7, 25.95) * (1 - seg(t, 27, 27.25))]; else if (t >= 27.45 && t < 28.6) s.fingerAt = [240, 376, hit(t, TL.pick, 4), seg(t, 27.45, 27.75) * (1 - seg(t, 28.2, 28.45))]; }
  else if (t < TL.colors) { s.x = 1 - seg(t, 29.95, 30.5); if (t >= TL.tapPaste + .1) { s.text = '1,299×3'; s.result = '3,897'; }
    const hx = 300; if (t > 30.95 && t < 33) { const m = seg(t, 31.9, 32.35); s.fingerAt = [lerp(hx, 318, m), lerp(EY, MY + 26, m), Math.max(seg(t, TL.hold, TL.hold + .15) * (1 - seg(t, 31.75, 31.9)), hit(t, TL.tapPaste, 5)), seg(t, 30.95, 31.2) * (1 - seg(t, 32.7, 32.95))]; } }
  else if (t < TL.numbers) { s.text = '1,299×3'; s.result = '3,897'; let k = -1; TL.accents.forEach((a, i) => { if (t >= a.t) k = i; }); if (k >= 0) { s.accent = k ? TL.accents[k - 1].a : ''; s.accentTo = TL.accents[k].a; s.accentMix = seg(t, TL.accents[k].t, TL.accents[k].t + .35); } }
  else if (t < 43) { s.accent = 'Magenta'; s.accentTo = ''; s.accentMix = seg(t, 38, 38.4); const i = TL.styles.findLastIndex(x => t >= x[0]); s.text = TL.styles[i][1]; s.cursorOn = false; }
  else if (t < TL.open) { type(TL.missedKeys); if (t >= 45.5 && t < 46.5) s.hot = [1, hit(t, 45.5, 2.2)]; }
  else { type(TL.openKeys); }
  return s; }
const MY = 196; // the paste menu, under the expression

// ---------- the old app on the same phone, laid out like activity_main.xml and num_pad.xml of the release before ----------
const old = el('div', '', screen, 'inset:0;z-index:20;background:#fff;overflow:hidden;font-family:Rb'), oT = (t, x, y, size, color, w = 500, right) => { const e = el('div', '', old, `${right ? `right:${px(W - x)}` : `left:${px(x)};transform:translateX(-50%)`};top:${px(y - size / 2)};font-size:${px(size)};line-height:1;font-weight:${w};color:${color};white-space:pre`); e.textContent = t; return e; }, ripples = {};
{ const top = .45 * H, rh = (H - NAV - top) / 5, cw = W / 4; el('div', '', old, `left:0;top:${px(top)};width:100%;bottom:0;background:#F1F3F4`); el('div', '', old, `left:${px(cw * 3)};top:${px(top)};width:${px(1)};height:${px(rh * 5)};background:#DADCE0`);
  ['%', '(', ')', 'del', '7', '8', '9', '÷', '4', '5', '6', '×', '1', '2', '3', '+', '.', '0', '=', '−'].forEach((k, i) => { const x = (i % 4 + .5) * cw, y = top + (Math.floor(i / 4) + .5) * rh, op = i % 4 === 3 || k === '='; ripples[k] = el('div', '', old, `left:${px(x - cw / 2)};top:${px(y - rh / 2)};width:${px(cw)};height:${px(rh)};background:#C3C9CE;opacity:0`); if (k === 'del') { const s = icon(old, 'delete', 24 * U); s.style.left = px(x - 12); s.style.top = px(y - 12); s.style.stroke = '#1A73E8'; } else oT(k, x, y, op ? 28 : 24, op ? '#1A73E8' : '#263238'); });
  el('div', '', old, `right:0;top:${px(top)};width:${px(24)};height:${px(rh * 5)};background:#1A73E8`); const ch = svgEl(old, `right:${px(6)};top:${px(top + rh * 2.5 - 8)};width:${px(12)};height:${px(16)};fill:none;stroke:#fff;stroke-width:2;stroke-linecap:round;stroke-linejoin:round`, '0 0 12 16'); ch.innerHTML = '<path d="M8 3L3 8L8 13"/>';
  const sh = icon(old, 'share', 24 * U); sh.style.left = px(281); sh.style.top = px(STATUS + 20); sh.style.stroke = '#263238'; oT('DEG', 345, STATUS + 32, 14, '#263238'); [0, 1, 2].forEach(i => el('div', '', old, `left:${px(387)};top:${px(STATUS + 24 + i * 6)};width:${px(4)};height:${px(4)};border-radius:50%;background:#5F6368`));
  oT('9:41', 40, 18, 14, '#263238'); el('div', '', old, `right:${px(24)};top:${px(12)};width:${px(20)};height:${px(10)};border-radius:${px(3)};background:#263238`); el('div', '', old, `left:0;bottom:0;width:100%;height:${px(NAV)};background:#000`); el('div', '', old, `left:50%;bottom:${px(6)};width:${px(108)};margin-left:${px(-54)};height:${px(4)};border-radius:${px(2)};background:#fff`); }
const oE = oT('', 387, 170, 60, '#263238', 400, 1), oR = oT('', 387, 290, 46, '#80868B', 400, 1);
const line = el('div', 'abs', S, `top:446px;height:1474px;width:12px;background:${MARK};box-shadow:0 0 50px 8px rgba(255,226,61,.8)`);
const half = [['Old', 270, '#5F6368', '#fff'], ['New', 810, MARK, INK]].map(([text, x, bg, c]) => { const e = el('div', 'abs mid', S, `left:${x - 110}px;top:466px;width:220px;height:92px;border-radius:46px;background:${bg};color:${c};font-size:62px;line-height:1`); e.textContent = text; return e; });
function drawOld(t) { if (show(old, t < TL.wipe[3])) { const cur = TL.old.findLast(e => t >= e.t); oE.textContent = cur ? cur.text : ''; oR.textContent = cur ? cur.result : ''; for (const k in ripples) ripples[k].style.opacity = 0; TL.old.forEach(e => { ripples[e.key].style.opacity = .8 * hit(t, e.t, 6); }); old.style.clipPath = `inset(0 ${(1 - clamp((edgeX(t) - PX - BEZEL * U) / (W * U))) * 100}% 0 0)`; }
  const on = t > TL.wipe[0] && t < TL.wipe[3]; if (show(line, on)) line.style.left = edgeX(t) - 6 + 'px';
  half.forEach((e, i) => { const a = 5.35 + i * .15; if (show(e, t >= a && t < 7.35)) e.style.transform = `scale(${Math.max(0, sp(t, a, 2.2, .6)) * (1 - seg(t, 7.1, 7.35, 'in'))})`; }); }

// ---------- copied text and the app's paste menu ----------
const clip = el('div', 'abs', S, `left:270px;top:1180px;width:540px;height:240px;border-radius:48px;background:#fff;box-shadow:0 24px 70px rgba(60,40,0,.35);text-align:center`); el('div', 'abs', clip, 'left:0;right:0;top:36px;font-size:44px;line-height:1;font-weight:500;color:#5F6368').textContent = 'Copied'; el('div', 'abs', clip, `left:0;right:0;top:104px;font-size:88px;line-height:1;color:${INK};letter-spacing:-.02em`).textContent = '$1,299 x 3';
const menu = el('div', '', screen, `z-index:5;left:${px(W - 24 - 150)};top:${px(MY)};width:${px(150)};height:${px(52)};border-radius:${px(8)};background:#F4F3F7;box-shadow:0 ${px(4)} ${px(16)} rgba(0,0,0,.28);transform-origin:100% 0`), menuT = el('div', 't', menu, `left:${px(20)};top:${px(16)};font-size:${px(20)};color:#1A1C1E`); menuT.textContent = 'Paste';
[...screen.children].find(e => e.style.borderRadius === '50%').style.zIndex = 6; // the finger stays above the menu
function drawPaste(t) { if (show(clip, t >= 30.35 && t < 33)) { const k = sp(t, 30.35), out = seg(t, TL.tapPaste + .1, TL.tapPaste + .45, 'in'); clip.style.transform = `translateY(${(1 - k) * 200 - out * 400}px) scale(${lerp(.8, 1, k) * (1 - .5 * out)})`; clip.style.opacity = clamp((t - 30.35) / .15) * (1 - out); }
  if (show(menu, t >= TL.menu && t < TL.tapPaste + .3)) { const k = seg(t, TL.menu, TL.menu + .2, 'out'); menu.style.transform = `scale(${lerp(.7, 1, k)})`; menu.style.opacity = k * (1 - seg(t, TL.tapPaste + .1, TL.tapPaste + .3)); menu.style.background = mixc('#F4F3F7', '#C9D8FB', hit(t, TL.tapPaste, 5)); } }

function drawPhone(t) { const v = slide(t); if (!show(rig, v < .999)) return; P.set(state(t)); drawPaste(t); const d = t > TL.wipe[3] && t < 9 ? hit(t, TL.wipe[3], 5) : 0; P.root.style.transform = `translate(${PX}px,${PY + v * 1500}px) scale(${1 + .025 * d})`; }

// ---------- the launcher icon ----------
const GLYPH = { '+': 'M-7.1,0h14.2M0,-7.1v14.2', '−': 'M-7.1,0h14.2', '×': 'M-5.68,-5.68l11.36,11.36M5.68,-5.68l-11.36,11.36', '=': 'M-7.1,-4.45h14.2M-7.1,4.45h14.2' };
const newIcon = (parent, x, y, size) => { const e = el('div', 'abs', parent, `left:${x}px;top:${y}px;width:${size}px;height:${size}px;border-radius:${size * .275}px;background:linear-gradient(135deg,#2F86F6,#0B57D0)`); [['+', 41.4, 41.4], ['−', 66.6, 41.4], ['×', 41.4, 66.6], ['=', 66.6, 66.6]].forEach(([g, gx, gy]) => { const z = 20 / 72 * size; svgEl(e, `left:${(gx - 18) / 72 * size - z / 2}px;top:${(gy - 18) / 72 * size - z / 2}px;width:${z}px;height:${z}px;fill:none;stroke:#fff;stroke-width:${g === '=' ? 4.7 : 5.2};stroke-linecap:round`, '-10 -10 20 20').innerHTML = `<path d="${GLYPH[g]}"/>`; }); return e; };
const IS = 520, icons = el('div', 'abs', S, `left:${540 - IS / 2}px;top:700px;width:${IS}px;height:${IS}px`), iNew = newIcon(icons, 0, 0, IS), iOld = el('img', 'abs', icons, `left:${-IS * .125}px;top:${-IS * .125}px;width:${IS * 1.25}px;height:${IS * 1.25}px`), iLine = el('div', 'abs', icons, `top:-50px;height:${IS + 100}px;width:12px;background:${MARK};box-shadow:0 0 40px 6px rgba(255,226,61,.8)`); iOld.src = 'old/ic_launcher.png';
function drawIcons(t) { if (!show(icons, t >= 10.1 && t < 13)) return; const k = sp(t, 10.15), w = seg(t, ...TL.iconWipe), out = seg(t, 12.7, 13, 'in'), X = IS + 30 - w * (IS + 60); icons.style.transform = `translateY(${(1 - k) * 120}px) scale(${lerp(.7, 1, k) * (1 + .05 * hit(t, TL.iconWipe[1], 5)) * (1 - .3 * out)})`; icons.style.opacity = clamp((t - 10.15) / .2) * (1 - out);
  iOld.style.clipPath = `inset(0 ${(1 - clamp((X + IS * .125) / (IS * 1.25))) * 100}% 0 0)`; iNew.style.clipPath = `inset(0 0 0 ${clamp(X / IS) * 100}%)`; if (show(iLine, w > 0 && w < 1)) iLine.style.left = X - 6 + 'px'; }

// ---------- plus ----------
cap(TL.plus + .2, TL.outro, 'Plus:', 330, 190, MARK);
const rows = TL.extras.map((x, i) => { const row = el('div', 'abs', S, `left:90px;top:${650 + i * 180}px;height:140px;width:880px`), key = el('div', 'abs mid', row, 'left:0;top:0;width:196px;height:140px;border-radius:70px;background:#D8E2FF;color:#0B2A5B;font-size:72px;line-height:1;font-weight:500'), txt = el('div', 'abs', row, 'left:230px;top:0;height:140px;line-height:136px;font-size:78px;letter-spacing:-.02em;color:#fff;white-space:pre'); if (ICONS2[x.k]) svgEl(key, 'position:relative;width:84px;height:84px', '0 0 24 24').innerHTML = ICONS2[x.k].map(([d, how, w]) => how === 'fill' ? `<path d="${d}" fill="#0B2A5B"/>` : `<path d="${d}" fill="none" stroke="#0B2A5B" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round"/>`).join(''); else key.textContent = x.k; txt.textContent = x.text; return { row, x }; });
function drawPlus(t) { for (const { row, x } of rows) if (show(row, t >= x.t && t < TL.outro)) { const k = sp(t, x.t); row.style.opacity = clamp((t - x.t) / .2) * (1 - seg(t, TL.outro - .25, TL.outro, 'in')); row.style.transform = `translateY(${(1 - k) * 60}px)`; } }

// ---------- ending ----------
const end = el('div', 'full', S), eIcon = newIcon(end, 390, 330, 300); eIcon.style.boxShadow = '0 34px 70px rgba(0,46,104,.30)';
const NAME = 1000, pill = (text, y, bg, c, size) => { const e = el('div', 'abs mid', end, `left:50%;top:${y}px;height:${size * 2.1}px;padding:0 ${size * .8}px;border-radius:${size * 1.05}px;background:${bg};color:${c};font-size:${size}px;line-height:1;letter-spacing:-.015em;white-space:pre`); e.textContent = text; return e; }, words = (text, y, size, c = INK) => { const e = el('div', 'abs cap', end, `left:0;width:1080px;text-align:center;top:${y}px;font-size:${size}px;color:${c}`); e.textContent = text; return e; };
const ending = [[eIcon, 56.2], [words('Calculator Plus', 690, 132), 56.45], [pill('Version 4', 860, MARK, INK, 76), 56.9], [words('Same calculator.', 1080, 88), 57.5], [words('Fresh new look.', 1186, 88), 57.75], [pill('Free on Google Play', 1340, INK, '#F7F1E5', 66), 58.25]];
function drawEnd(t) { if (!show(end, t >= 56.1)) return; ending.forEach(([e, a]) => { const k = sp(t, a), c = e.style.left === '50%' ? 'translateX(-50%) ' : ''; e.style.opacity = clamp((t - a) / .2); e.style.transform = `${c}translateY(${(1 - k) * 60}px) scale(${lerp(.9, 1, k)})`; }); }

window.render = t => { drawBg(t); drawPhone(t); drawOld(t); drawIcons(t); drawCaps(t); drawTags(t); drawPlus(t); drawEnd(t); };
render(0);
