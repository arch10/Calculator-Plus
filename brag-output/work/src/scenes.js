const S = document.getElementById('stage'), { beat, live, science, answer, hookChars, accents, pull, swipe, pick, sticker, EQUALS, dur } = TL;
// ---------- easing ----------
const E = { lin: x => x, wipe: x => x < .5 ? 2 * x * x : 1 - (-2 * x + 2) ** 2 / 2, in: x => x ** 3, out: x => 1 - (1 - x) ** 3, io: x => x < .5 ? 4 * x ** 3 : 1 - (-2 * x + 2) ** 3 / 2, expo: x => x >= 1 ? 1 : 1 - 2 ** (-10 * x), back: x => 1 + 2.4 * (x - 1) ** 3 + 1.4 * (x - 1) ** 2 };
const seg = (b, b0, b1, e = 'out') => E[e](clamp((b - b0) / (b1 - b0)));
const spring = (t, f = 3.2, z = .5) => { if (t <= 0) return 0; const w = TAU2 * f, d = w * Math.sqrt(1 - z * z); return 1 - Math.exp(-z * w * t) * (Math.cos(d * t) + z * w / d * Math.sin(d * t)); };
const TAU2 = Math.PI * 2, sp = (b, b0, f, z) => spring((b - b0) * beat, f, z);
const track = (b, pts) => { if (b <= pts[0][0]) return pts[0][1]; for (let i = 1; i < pts.length; i++) if (b < pts[i][0]) return lerp(pts[i - 1][1], pts[i][1], E[pts[i][2] || 'io']((b - pts[i - 1][0]) / (pts[i][0] - pts[i - 1][0]))); return pts.at(-1)[1]; };
const hit = (b, b0, decay = 9) => b < b0 ? 0 : Math.min(1, (b - b0) * beat / .03) * Math.exp(-Math.max(0, (b - b0) * beat - .03) * decay);
const show = (e, on) => { e.style.display = on ? '' : 'none'; return on; };

// ---------- background: flat color blocks that wipe in as circles, with the icon's symbols tone on tone ----------
const BLUE = '#0B57D0', INK = '#0D0E11', LIGHT = '#D8E2FF', NAVY = '#0A1C40', PINK = '#B1254E';
const bgLayers = [];
const addBg = (b, color, at, d = .8) => { const e = el('div', 'full', S); e.style.background = color; bgLayers.push({ b, e, at, d }); };
addBg(-9, INK); 
const split = el('div', 'full', S), splitL = el('div', 'full', split), splitR = el('div', 'full', split); splitL.style.background = PINK; splitR.style.background = BLUE;
addBg(7.52, `linear-gradient(150deg,#2F86F6,${BLUE})`, () => [540, 1010], .75);
addBg(16, NAVY, () => scr('%'), .9); addBg(24, LIGHT, () => scr('0', 1), .9);
accents.forEach(({ a, b }) => addBg(b, COLORS.dark['primary' + a], () => scr('=', 1), .62));
addBg(38, INK, () => [540, 370], .6); addBg(44, `linear-gradient(150deg,#2F86F6,${BLUE})`, () => [780, 1010], .7); addBg(47.4, LIGHT, () => scr('='), .62);
const GLYPH = { '+': 'M-7.1,0h14.2M0,-7.1v14.2', '−': 'M-7.1,0h14.2', '×': 'M-5.68,-5.68l11.36,11.36M5.68,-5.68l-11.36,11.36', '=': 'M-7.1,-4.45h14.2M-7.1,4.45h14.2' };
const glyph = (parent, g, size, color) => { const s = document.createElementNS('http://www.w3.org/2000/svg', 'svg'); s.setAttribute('viewBox', '-10 -10 20 20'); s.style.cssText = `position:absolute;left:${-size / 2}px;top:${-size / 2}px;width:${size}px;height:${size}px;fill:none;stroke:${color};stroke-width:${g === '=' ? 4.7 : 5.2};stroke-linecap:round`; s.innerHTML = `<path d="${GLYPH[g]}"/>`; parent.append(s); return s; };
const deco = [['+', 90, 560, 520, 1], ['×', 1010, 960, 620, -1], ['=', 120, 1560, 560, -1], ['−', 960, 210, 420, 1]].map(([g, x, y, s, d]) => ({ e: glyph(S, g, s, '#fff'), x, y, d }));

// ---------- phones ----------
const confetti = el('div', 'full', S), wallBox = el('div', 'full', S), ENUM = ['', 'Teal', 'Green', 'Olive', 'Amber', 'Orange', 'Red', 'Pink', 'Magenta', 'Purple', 'Grey', 'Mono'];
const cell = i => [540 + (i % 4 - 1.5) * 253, 778 + Math.floor(i / 4) * 456], CELL = .270;
const wall = ENUM.map((a, i) => i ? { a, i, p: buildPhone(wallBox, .54, false) } : null).filter(Boolean);
const rig = el('div', '', S, 'left:0;top:0;width:0;height:0'), A = buildPhone(rig, 2), Bp = buildPhone(rig, 2);
const cam = b => {
  const float = Math.sin(b * .55) * (b > 40 ? .35 : 1);
  const s = track(b, [[8, .70], [9.2, .80, 'expo'], [12, .80], [16, .85, 'io'], [16.7, .80], [18.3, .82, 'io'], [24, .82], [24.7, .80], [32, .80], [36, .82, 'lin'], [36.85, CELL, 'io'], [39.05, CELL], [39.95, .82, 'io'], [41.45, .84], [41.9, 1.25, 'expo'], [42.7, 1.27, 'lin'], [43, .95, 'io'], [43.95, .97, 'lin'], [44.25, .84, 'expo']]);
  const topY = track(b, [[7.9, 2300], [9.1, 546, 'expo'], [16, 546], [43.95, 546], [44.3, 640, 'expo'], [47.4, 640], [48.05, 2500, 'in']]);
  const inWall = seg(b, 36, 36.85, 'io') * (1 - seg(b, 39.05, 39.95, 'io')), [wx, wy] = cell(0);
  const x = lerp(540, wx, inWall), y = lerp(topY, wy - 820 * CELL, inWall) + 820 * s;
  const club = b >= 32 && b < 36 ? Math.sign(Math.sin((b - 32) * TAU2 + .01)) * hit((b - 32) % .5, 0, 7) : 0, q = 1 - inWall;
  return { x, y, s: s * (1 + .014 * pulse(b) * q), rx: q * (track(b, [[7.9, 58], [9.4, 0, 'expo'], [16.6, 0], [17.4, 9], [18.4, 0, 'out'], [24.6, 0], [25.6, -9], [26.8, 0, 'out']])),
    ry: q * (float * 7 + track(b, [[8, -30], [9.6, 0, 'expo'], [15.6, 0], [16.1, 16, 'io'], [17, 0, 'out'], [23.6, 0], [24.1, -14, 'io'], [24.9, 0, 'out']])), rz: q * (float * 1.1 + 3.2 * club + track(b, [[8, -14], [9.3, 0, 'back'], [15.7, 0], [16.1, 4], [17, 0, 'out']])) }; };
// kicks that the picture nods to
const pulse = b => { if (b < 8 || (b >= 39.8 && b < 44) || b >= 52.6) return 0; return hit(b % 1, 0, 8); };
let C = cam(0);
// screen position of a key, ignoring perspective
function scr(k, x = 0) { const [dx, dy] = A.keyCenter(k, x); return [C.x + (dx - W / 2) * 2 * C.s, C.y + (dy - H / 2) * 2 * C.s]; }
const place = (p, c, z = 1) => { p.root.style.transform = `translate(${c.x - p.W / 2}px,${c.y - p.H / 2}px) perspective(2600px) rotateX(${c.rx}deg) rotateY(${c.ry}deg) rotateZ(${c.rz}deg) scale(${c.s * z})`; };

function calcState(b) {
  const press = {}, tap = (k, b0, d) => { const v = hit(b, b0, d || 11); if (v > .01) press[k] = Math.max(press[k] || 0, v); };
  const s = { press, x: 0 };
  const type = seq => { let cur = null; for (const e of seq) { tap(e.key, e.b); if (b >= e.b) cur = e; } if (cur) { s.text = cur.text; s.result = cur.result; s.bump = Math.exp(-(b - cur.b) * beat * 16); } };
  if (b < 16) { type(live); s.pop = b < 10.5 ? (r, c) => clamp(sp(b, 8.25 + (r - 4) * .14 + c * .08, 3.4, .55), 0, 1.2) : null;
    if (b >= 9.5 && b < 11.75) { const w = Math.floor((b - 9.5) / .25), seq = ['7', '5', '3', '+', '9', '0', '4', '8', '1']; tap(seq[w] || '', 9.5 + w * .25, 9); } } // a run of lights before typing starts
  else if (b < 24) { if (b < 16.35) { s.text = '1,299−30%'; s.result = '909.3'; } if (b >= 16.12) { s.text = ''; s.result = ''; } type(science); s.x = pullAt(b);
    if (b > 16.4 && b < 18.75) { const t = seg(b, ...pull, 'io'); s.fingerAt = [206, lerp(430, 640, t), seg(b, 16.5, 16.75), seg(b, 16.4, 16.65) * (1 - seg(b, 18.4, 18.75))]; } }
  else if (b < 32) { s.x = 1; const back = seg(b, ...pick, 'io');
    if (b < pick[0]) { s.text = 'sin(30)×2^10'; s.result = '512'; s.h = seg(b, ...swipe, 'io'); s.row = 0; } else { s.text = '1,299−30%'; s.result = '909.3'; s.row = 3; s.h = 1 - back; }
    s.sticker = b < sticker ? 0 : sp(b, sticker, 3.6, .38);
    if (b > 24.4 && b < 27) { const t = seg(b, ...swipe, 'io'); s.fingerAt = [206, lerp(150, 690, t), seg(b, 24.5, 24.75), seg(b, 24.4, 24.65) * (1 - seg(b, 26.6, 27))]; }
    else if (b >= 27 && b < 28.4) { const d = hit(b, sticker, 5); s.fingerAt = [345, 492, d, seg(b, 27, 27.35) * (1 - seg(b, 27.95, 28.4))]; }
    else if (b > 29.4 && b < 30.7) s.fingerAt = [250, 380, hit(b, 29.9, 5), seg(b, 29.4, 29.8) * (1 - seg(b, 30.2, 30.6))]; }
  else if (b < 40) { s.text = '1,299−30%'; s.result = '909.3'; s.x = 1 - seg(b, 36, 36.8, 'io'); accents.forEach(({ b: ab }) => tap('=', ab, 8)); s.dark = seg(b, 38.1, 38.45, 'io'); s.cursorOn = false; if (b > 39.35) { s.text = ''; s.result = ''; } }
  else { s.dark = 1; type(answer); tap('=', EQUALS, 8); s.eq = seg(b, EQUALS + .06, EQUALS + .5, 'io'); if (b < EQUALS) s.mark = b < 41.5 ? 0 : clamp(sp(b, 41.55, 3, .35), 0, 1.6) * (b < 45 ? 1 : 1 - seg(b, 45, 45.6)); s.cursorOn = b < 41.5 ? true : false; }
  if (b < 12) s.cursorOn = false; return s; }
const pullAt = b => b < pull[0] ? 0 : b < pull[1] ? seg(b, ...pull, 'io') : 1;

// ---------- captions ----------
const caps = [];
const cap = (b0, b1, lines, y, size, color, opt = {}) => { const e = el('div', 'cap', S); e.style.fontSize = size + 'px'; e.style.top = y + 'px'; const words = []; lines.forEach((ln, i) => { const row = el('div', '', e); ln.split(' ').forEach((w, j, a) => { const sN = el('span', '', row); sN.textContent = w + (j < a.length - 1 ? ' ' : ''); words.push(sN); }); }); caps.push({ e, words, b0, b1, color, ...opt }); };
cap(-1, 7.05, ["The internet", "can’t agree"], 262, 122, '#fff');
cap(4, 7.05, ['Answer at the end'], 1392, 84, '#fff');
cap(8.35, 11.8, ['Meet', 'Calculator Plus'], 250, 116, '#fff');
cap(12, 15.85, ['Answers before', 'you hit ='], 250, 116, '#fff');
cap(16.35, 23.85, ['Pull down', 'for the science'], 250, 116, '#fff');
cap(24.5, 31.8, ['Swipe down', 'for your history'], 250, 116, '#002E68');
cap(32.05, 39.3, ['12 colors.', 'Light and dark.'], 250, 116, b => mixc('#10131a', '#FFFFFF', seg(b, 38.04, 38.16)), { pulse: 1 });
function drawCaps(b) { for (const c of caps) { if (!show(c.e, b >= c.b0 && b < c.b1 + .3)) continue; c.e.style.color = typeof c.color === 'function' ? c.color(b) : c.color;
  c.words.forEach((w, i) => { const a = c.b0 < 0 ? 1 : sp(b, c.b0 + i * .09, 3.1, .58), o = c.b0 < 0 ? 1 : clamp((b - c.b0 - i * .09) / .16), x = seg(b, c.b1 + i * .02, c.b1 + .26, 'in'); w.style.opacity = o * (1 - x); w.style.transform = `translateY(${(1 - a) * 90 - x * 70}px) rotate(${(1 - a) * 5}deg)`; }); } }

// ---------- hook ----------
const hook = el('div', 'full', S), hx = el('div', 'cap abs', hook, 'top:640px;font-size:216px;letter-spacing:-.02em;color:#fff'), hxs = hookChars.map(h => { const s = el('span', '', hx); s.textContent = h.c; return s; });
const mkBig = (t, bg, fg) => { const e = el('div', 'abs mid', hook, `width:430px;height:330px;background:${bg};color:${fg};font-size:210px;letter-spacing:-.03em;line-height:1`); e.textContent = t; return e; };
const k1 = mkBig('1', '#FFD9DE', '#5C1628'), k16 = mkBig('16', '#D8E2FF', '#002E68'), kEq = mkBig('=', '#fff', BLUE), or = el('div', 'cap abs', hook, 'font-size:76px;color:#fff;top:1128px'); or.textContent = 'or';
const put = (e, x, y, sc, rot, press) => { e.style.left = x - 215 + 'px'; e.style.top = y - 165 + 'px'; e.style.transform = `rotate(${rot}deg) scale(${sc})`; e.style.borderRadius = lerp(165, 82, clamp(press * 1.4)) + 'px'; };
function drawHook(b) {
  show(split, b >= 1.9 && b < 8.5); if (!show(hook, b < 8.4)) return;
  let push = 0; [[3, -1], [4, 1], [5, -1], [6, 1]].forEach(([t, d], i, a) => { push += (d - (i ? a[i - 1][1] : 0)) * sp(b, t, 2.6, .42); });
  const open = seg(b, 1.95, 2.35, 'expo'), mid = 540 + push * 105, sk = 90, out = seg(b, 7, 7.4, 'in');
  splitL.style.clipPath = `polygon(0 0,${mid * open + sk * open}px 0,${mid * open - sk * open}px 100%,0 100%)`; splitR.style.clipPath = `polygon(100% 0,${1080 - (1080 - mid - sk) * open}px 0,${1080 - (1080 - mid + sk) * open}px 100%,100% 100%)`;
  hxs.forEach((s, i) => { const v = sp(b, hookChars[i].b - .06, 4, .5); s.style.opacity = clamp((b - hookChars[i].b + .1) / .1) * (1 - out); s.style.transform = `translateY(${(1 - v) * 70 - out * 160}px) scale(${lerp(.5, 1, v)})`; });
  hx.style.transform = `scale(${1 + .03 * [2, 3, 4, 5, 6].reduce((m, t) => Math.max(m, hit(b, t, 9)), 0)})`;
  const a1 = sp(b, 2, 3, .5), a2 = sp(b, 2.25, 3, .5), p1 = Math.max(hit(b, 3, 7), hit(b, 5, 7)), p2 = Math.max(hit(b, 4, 7), hit(b, 6, 7)), join = seg(b, 7, 7.42, 'io'), y = 1170;
  put(k1, lerp(lerp(-260, 272, a1), 540, join), y, (1 - .10 * push * .9) * (1 - .06 * p1) * lerp(1, .8, join), -4 * (1 - join), p1); put(k16, lerp(lerp(1340, 808, a2), 540, join), y, (1 + .10 * push * .9) * (1 - .06 * p2) * lerp(1, .8, join), 4 * (1 - join), p2);
  k1.style.opacity = k16.style.opacity = join > .97 ? 0 : 1; or.style.opacity = clamp((b - 2.4) * 4) * (1 - seg(b, 6.8, 7)); show(or, false);
  show(kEq, join > .85); const pe = hit(b, 7.5, 6); put(kEq, 540, y - 160 * seg(b, 7.1, 7.5), (lerp(.8, 1, sp(b, 7.35, 4, .5)) - .08 * pe), 0, pe); kEq.style.opacity = 1 - seg(b, 7.85, 8.1);
}

// ---------- the answer ----------
const ans = el('div', 'full', S), aw = ['1', 'or', '16', '?'].map(t => { const e = el('div', 'abs', ans, 'font-size:170px;letter-spacing:-.03em;line-height:1;color:#fff;white-space:nowrap'); e.textContent = t; return e; });
const awX = [281, 443, 656, 796], sub = el('div', 'cap abs', ans, 'top:524px;font-size:78px;color:#fff'); sub.textContent = 'It adds the missing ×';
const burst = Array.from({ length: 22 }, (_, i) => { const g = '+−×='[i % 4], e = glyph(confetti, g, 70 + (i * 37) % 70, ['#8FB8FF', '#FDBB04', '#ADC7FF', '#FFB2BE'][(i * 3) % 4]); return { e, a: i / 22 * TAU2 + (i % 3) * .2, v: 760 + (i * 191) % 620, r: ((i * 83) % 7 - 3) * 60 }; });
function drawAnswer(b) { show(confetti, b >= 44 && b < 48); if (!show(ans, b >= 40 && b < 48.3)) return; const t = (b - 44) * beat, x = seg(b, 47.45, 47.75, 'in'), boom = sp(b, 44, 2.6, .45);
  aw.forEach((e, i) => { const a = sp(b, 40.05 + i * .12, 3.1, .55); let X = awX[i], Y = 335, s = lerp(.4, 1, a), r = 0, o = clamp((b - 40.05 - i * .12) / .15);
    if (b >= 44) { if (i === 2) { X = lerp(X, 540, boom); Y = lerp(Y, 366, boom); s = lerp(1, 1.9, boom) + .05 * pulse(b); } else { const dir = i === 3 ? 1 : -1; X += dir * (i === 1 ? 1900 : 1300) * t; Y += -700 * t + 3400 * t * t; r = dir * 420 * t; s *= Math.max(0, 1 - t * .9); } }
    else if (b > 42) s *= 1 + .05 * hit(b % 1, 0, 8); o *= 1 - x; e.style.opacity = o; e.style.left = X + 'px'; e.style.top = Y + 'px'; e.style.transform = `translate(-50%,-50%) rotate(${r}deg) scale(${s})`; show(e, !(i !== 2 && t > .7)); }); aw[2].style.zIndex = 2;
  const v = sp(b, 44.2, 3, .6); show(sub, b > 44.2); sub.style.opacity = clamp((b - 44.2) / .2) * (1 - x); sub.style.transform = `translateY(${(1 - v) * 60}px)`;
  burst.forEach(p => { if (!show(p.e, t > 0 && t < 1.5)) return; const d = p.v * (1 - Math.exp(-3.4 * t)); p.e.style.transform = `translate(${540 + Math.cos(p.a) * d}px,${1050 + Math.sin(p.a) * d * 1.25 + 420 * t * t}px) rotate(${p.r * t}deg) scale(${spring(t, 3, .6) * clamp((1.5 - t) / .4)})`; }); }

// ---------- outro ----------
const outro = el('div', 'full', S), ic = el('div', 'abs', outro, 'left:350px;top:560px;width:380px;height:380px;border-radius:104px;overflow:hidden;background:linear-gradient(135deg,#2F86F6,#0B57D0);box-shadow:0 40px 90px rgba(0,46,104,.35)');
const icG = [['+', 41.4, 41.4], ['−', 66.6, 41.4], ['×', 41.4, 66.6], ['=', 66.6, 66.6]].map(([g, x, y]) => { const w = el('div', 'abs', ic, `left:${(x - 18) / 72 * 380}px;top:${(y - 18) / 72 * 380}px;width:0;height:0`); glyph(w, g, 20 / 72 * 380, '#fff'); return w; });
const name = el('div', 'cap abs', outro, 'top:1010px;font-size:138px;color:#002E68;line-height:1.02'); name.innerHTML = '<span>Calculator</span> <span>Plus</span>';
name.style.fontSize = '132px'; const cta = el('div', 'abs mid', outro, `left:170px;top:1216px;width:740px;height:164px;background:#005BC0;color:#fff;font-size:66px;letter-spacing:-.015em`); cta.textContent = 'Free on Google Play';
function drawOutro(b) { if (!show(outro, b >= 47.8)) return; const a = sp(b, 48, 2.8, .48); ic.style.transform = `translateY(${(1 - a) * -260}px) rotate(${(1 - a) * -28}deg) scale(${lerp(.2, 1, a) * (1 + .02 * pulse(b))})`; ic.style.opacity = clamp((b - 47.9) / .15);
  icG.forEach((w, i) => { const v = sp(b, 48.2 + i * .1, 3.4, .5); const pl = hit(b, 48.5 + i * .325, 6) + hit(b, 52 + i * .125, 6); w.style.transform = `scale(${v * (1 + .3 * pl)})`; }); // the splash screen's cascade
  [...name.children].forEach((w, i) => { const v = sp(b, 48.35 + i * .12, 3, .55); w.style.opacity = clamp((b - 48.35 - i * .12) / .15); w.style.transform = `translateY(${(1 - v) * 110}px) rotate(${(1 - v) * 4}deg)`; });
  const c = sp(b, 48.85, 3, .5), pr = hit(b, 52, 4); cta.style.opacity = clamp((b - 48.85) / .15); cta.style.transform = `translateY(${(1 - c) * 120}px) scale(${lerp(.7, 1, c) * (1 - .05 * pr)})`; cta.style.borderRadius = lerp(82, 41, clamp(pr * 1.4)) + 'px'; cta.style.boxShadow = `0 0 0 ${(1 - pr) * 46 * (b > 52 ? 1 : 0)}px rgba(0,91,192,${.35 * pr})`; }

// ---------- frame ----------
function render(t) { const b = t / beat; C = cam(b);
  let topBg = 0; bgLayers.forEach((l, i) => { if (b >= l.b + l.d) topBg = i; });
  bgLayers.forEach((l, i) => { if (!show(l.e, i >= topBg && b >= l.b)) return; if (!l.at || b >= l.b + l.d) l.e.style.clipPath = 'none'; else { const [x, y] = l.at(); l.e.style.clipPath = `circle(${2150 * seg(b, l.b, l.b + l.d, 'wipe')}px at ${x}px ${y}px)`; } });
  const lightBg = b >= 24.4 && b < 38.08 || b >= 47.7; deco.forEach((d, i) => { show(d.e, b >= 8.2 || b < 2); const k = pulse(b); d.e.style.opacity = lightBg ? .30 : b < 2 || b > 38.3 && b < 44.3 ? .035 : .075; d.e.style.transform = `translate(${d.x}px,${d.y + Math.sin(b * .5 + i) * 26}px) rotate(${d.d * b * 5}deg) scale(${1 + .07 * k})`; });
  const st = calcState(b), on = b >= 7.9 && b < 48.35; show(rig, on); let ai = -1; accents.forEach((x, i) => { if (b >= x.b) ai = i; });
  if (on) { let accent = '', next = null, w = 1; if (ai >= 0 && b < 40) { next = accents[ai].a; accent = ai ? accents[ai - 1].a : ''; w = seg(b, accents[ai].b, accents[ai].b + .45, 'io'); if (w >= 1) { accent = next; next = null; } }
    A.set({ ...st, accent }); place(A, C); if (show(Bp.root, next !== null)) { Bp.set({ ...st, accent: next }); place(Bp, C); const [kx, ky] = A.keyCenter('=', st.x); Bp.root.style.clipPath = `circle(${w * 1700}px at ${(kx + BEZEL) * 2}px ${(ky + BEZEL) * 2}px)`; } }
  if (show(wallBox, b >= 36 && b < 40)) wall.forEach(({ a, i, p }) => { const [x, y] = cell(i), d = Math.hypot(i % 4, Math.floor(i / 4)), v = clamp(sp(b, 36.25 + d * .13, 2.8, .6), 0, 1.2), o = seg(b, 39.05 + d * .05, 39.5 + d * .05, 'in'), jump = [36, 37, 38, 39].reduce((m, t) => Math.max(m, hit(b, t + d * .09, 8)), 0) * (b > 37 ? 1 : 0);
      p.set({ accent: a, text: '1,299−30%', result: '909.3', cursorOn: false, dark: seg(b, 38.1 + d * .16, 38.4 + d * .16, 'io'), press: {} }); place(p, { x, y: y - 16 * jump, s: 1, rx: 0, ry: 0, rz: 0 }, CELL * 2 / .54 * Math.max(.001, v) * (1 - o)); p.root.style.opacity = v > .01 ? 1 - o : 0; });
  drawCaps(b); drawHook(b); drawAnswer(b); drawOutro(b); }
render(0);
window.render = render;
