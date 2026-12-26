// Original track, synthesised from scratch: node music.mjs out.wav
import fs from 'node:fs';
import './timeline.js';
const { beat, dur, note, old, wipe, iconWipe, title1, typoKeys, tapAt, scienceKeys, pull, swipe, pick, back, hold, menu, tapPaste, accents, styles, missedKeys, missedFix, openKeys, openFix, extras } = globalThis.TL;
const s = t => t / beat; // seconds to beats
const SR = 48000, N = Math.round(dur * SR), TAU = Math.PI * 2;
let seed = 7; const rnd = () => ((seed = (seed * 1664525 + 1013904223) >>> 0) / 2 ** 31) - 1;
const bus = () => [new Float32Array(N), new Float32Array(N)];
const B = { kick: bus(), drums: bus(), bass: bus(), chords: bus(), lead: bus(), keys: bus(), fx: bus(), rev: bus(), dly: bus() };
const hz = m => 440 * 2 ** ((m - 69) / 12), at = b => b * beat;
const swing = b => { const s = Math.round(b * 4); return s % 2 ? b + 0.03 : b; };

function voice(b, len, dest, gain, pan, sends, fn) {
  const s0 = Math.round(at(b) * SR), n = Math.min(Math.round(len * SR), N - s0);
  const gl = Math.cos((pan + 1) * Math.PI / 4) * gain * 1.2, gr = Math.sin((pan + 1) * Math.PI / 4) * gain * 1.2;
  for (let i = 0; i < n; i++) {
    const fade = Math.min(1, (n - i) / 240, (i + 1) / 24), v = fn(i / SR, i) * fade, k = s0 + i;
    if (k < 0) continue;
    dest[0][k] += v * gl; dest[1][k] += v * gr;
    if (sends.rev) { B.rev[0][k] += v * gl * sends.rev; B.rev[1][k] += v * gr * sends.rev; }
    if (sends.dly) { B.dly[0][k] += v * gl * sends.dly; B.dly[1][k] += v * gr * sends.dly; }
  }
}
function svf() { let a = 0, b = 0; return (x, fc, q, mode) => {
  const g = Math.tan(Math.PI * Math.min(fc, SR * 0.45) / SR), k = 1 / q, a1 = 1 / (1 + g * (g + k)), a2 = g * a1, a3 = g * a2;
  const v3 = x - b, v1 = a1 * a + a2 * v3, v2 = b + a2 * a + a3 * v3; a = 2 * v1 - a; b = 2 * v2 - b;
  return mode === 'lp' ? v2 : mode === 'bp' ? v1 * k : x - k * v1 - v2; }; }
// band-limited saw
function saw(p0 = 0) { let p = p0; return f => { const d = f / SR; p += d; if (p >= 1) p -= 1;
  let v = 2 * p - 1; if (p < d) { const x = p / d; v -= x + x - x * x - 1; } else if (p > 1 - d) { const x = (p - 1) / d; v -= x * x + x + x + 1; } return v; }; }

// ---------- instruments ----------
const kickTimes = [];
const kick = (b, v = 1) => { kickTimes.push({ b, v }); let ph = 0;
  voice(b, 0.34, B.kick, 0.86 * v, 0, {}, t => { const f = 47 + 135 * Math.exp(-t * 42) + 700 * Math.exp(-t * 420); ph += f / SR;
    return Math.tanh(Math.sin(TAU * ph) * 1.7) * Math.exp(-t * 8.2) * (t > .24 ? Math.exp(-(t - .24) * 40) : 1) + rnd() * Math.exp(-t * 900) * .12; }); };
const clap = (b, v = 1) => [-.35, .35].forEach(pan => { const f1 = svf(), f2 = svf();
  voice(b, 0.3, B.drums, 0.30 * v, pan, { rev: .22 }, t => { let e = 0; for (const d of [0, .010, .021]) if (t >= d) e = Math.max(e, Math.exp(-(t - d) * 190));
    if (t > .021) e = Math.max(e, .75 * Math.exp(-(t - .021) * 19)); return f2(f1(rnd(), 1500, .9, 'bp') * 2.6, 700, .7, 'hp') * e; }); });
const hat = (b, v = 1, open = 0, pan = .15) => { const f = svf(), l = svf();
  voice(swing(b), open ? .2 : .06, B.drums, .13 * v, pan, { rev: .05 }, t => l(f(rnd(), 7600, .8, 'hp'), 12500, .6, 'lp') * Math.exp(-t * (open ? 17 : 75))); };
const snap = (b, v = 1) => { const f = svf(); voice(b, .12, B.drums, .34 * v, 0, { rev: .4 }, t => f(rnd(), 2300, 3, 'bp') * Math.exp(-t * 60) * 2); };
const bassNote = (b, m, len, v = 1) => { const s = saw(), f = svf(); let p1 = 0, p2 = 0; const f0 = hz(m);
  voice(b, len * beat, B.bass, .52 * v, 0, {}, t => { const g = f0 * (1 + .5 * Math.exp(-t * 70)); p1 += g / SR; p2 += 2 * g / SR;
    const e = Math.min(1, t * 250) * Math.exp(-t * 2.2);
    const mid = f(s(g * 2) * .8 + Math.sin(TAU * p2 + 2.6 * Math.exp(-t * 12) * Math.sin(TAU * p2)) * .7, 260 + 1900 * Math.exp(-t * 15), 1.5, 'lp');
    return Math.tanh((Math.sin(TAU * p1) * 1.0 + mid * .55) * 1.4) * e; }); };
const stab = (b, ns, len, v = 1, bright = 1, dest = B.chords) => ns.forEach((m, j) => [-9, -3, 4, 11].forEach((c, k) => { const s = saw(Math.abs(rnd())), f = svf(), f0 = hz(m + c / 100);
  voice(b, len * beat + .12, dest, .058 * v, [-.8, .5, -.4, .8][k], { rev: .28, dly: .10 }, t => { const L = len * beat; const e = Math.min(1, t * 220) * (t < L ? .55 + .45 * Math.exp(-t * 9) : Math.exp(-(t - L) * 40));
    return f(s(f0), (500 + 4200 * Math.exp(-t * 7)) * bright, .9, 'lp') * e; }); }));
const pad = (b, ns, len, v = 1, fcA = 500, fcB = 500) => ns.forEach((m, j) => [-7, 7].forEach((c, k) => { const s = saw(Math.abs(rnd())), f = svf(), f0 = hz(m + c / 100), L = len * beat;
  voice(b, L + .5, B.chords, .05 * v, k ? .7 : -.7, { rev: .5 }, t => f(s(f0), fcA * (fcB / fcA) ** Math.min(1, t / L), .7, 'lp') * Math.min(1, t * 6) * (t > L ? Math.exp(-(t - L) * 9) : 1)); }));
// a key press: soft FM mallet, one pitch per key
const press = (b, m, v = 1, dest = B.keys) => { const f = hz(m); voice(b, .75, dest, .17 * v, ((m * 7) % 5 - 2) * .14, { rev: .30, dly: .22 }, t =>
  Math.sin(TAU * f * t + 1.9 * Math.exp(-t * 28) * Math.sin(TAU * f * 3.0 * t)) * Math.exp(-t * 7.5) + .35 * Math.sin(TAU * f * .5 * t) * Math.exp(-t * 11) + rnd() * .10 * Math.exp(-t * 520)); };
// sung-ish chop: saw through moving formants
const chop = (b, m, len, v = 1, open = 1, from = m) => { const s = saw(), s2 = saw(.4), fs = [svf(), svf(), svf()], out = svf(), L = len * beat;
  voice(swing(b), L + .08, B.lead, .30 * v, 0, { rev: .34, dly: .30 }, t => { const f = hz(from + (m - from) * Math.min(1, t * 22)) * (1 + .006 * Math.sin(TAU * 5.6 * t) * Math.min(1, t * 5));
    const x = s(f) * .6 + s2(f * 1.006) * .4, w = open * Math.min(1, .25 + t * 13);
    const y = fs[0](x, 400 + 420 * w, 7, 'bp') * 1.5 + fs[1](x, 880 + 380 * w, 8, 'bp') * 1.05 + fs[2](x, 2750, 9, 'bp') * .55;
    return out(y, 5200, .7, 'lp') * Math.min(1, t * 130) * (t > L ? Math.exp(-(t - L) * 70) : 1) * 1.5; }); };
const sweep = (b, len, f0, f1, v, dest = B.fx, shape = 'up') => [-.6, .6].forEach(pan => { const f = svf(), L = len * beat;
  voice(b, L, dest, .20 * v, pan, { rev: .3 }, t => { const x = t / L, e = shape === 'up' ? x ** 2 : shape === 'arc' ? Math.sin(Math.PI * x) ** 1.5 : (1 - x) ** 2.4; return f(rnd(), f0 * (f1 / f0) ** x, 1.3, 'bp') * 1.8 * e; }); });
const riseTone = (b, len, m0, m1, v) => { const s = saw(), f = svf(), L = len * beat; voice(b, L, B.fx, .07 * v, 0, { rev: .4, dly: .2 }, t => { const x = t / L; return f(s(hz(m0 + (m1 - m0) * x * x)), 600 + 3800 * x, 1.1, 'lp') * x; }); };
const boom = (b, v = 1) => { let p = 0; voice(b, 1.7, B.fx, .72 * v, 0, { rev: .10 }, t => { p += (34 + 60 * Math.exp(-t * 9)) / SR; return Math.tanh(Math.sin(TAU * p) * 1.5) * Math.exp(-t * 2.3); }); sweep(b, 3.2, 6500, 900, .95 * v, B.fx, 'down'); };

// round, woody organ bass with a click, the "donk"
const donk = (b, m, len, v = 1) => { const f = hz(m), L = len * beat; let p = 0; voice(b, L + .06, B.bass, .46 * v, 0, { rev: .03 }, t => { p += f * (1 + .9 * Math.exp(-t * 90)) / SR; const e = Math.min(1, t * 400) * (t < L ? .45 + .55 * Math.exp(-t * 11) : Math.exp(-(t - L) * 70));
  return Math.tanh((Math.sin(TAU * p + 1.5 * Math.exp(-t * 16) * Math.sin(TAU * p * 2)) + .34 * Math.sin(TAU * p * 2) * Math.exp(-t * 9) + .20 * Math.sin(TAU * p * 3) * Math.exp(-t * 14)) * 1.5) * e; }); };
// the clock: two woodblocks, high and low
const tick = (b, v = 1, hi = 1) => { const f0 = hi ? 1760 : 1318.5; voice(b, .09, B.keys, .20 * v, hi ? .25 : -.25, { rev: .25 }, t => (Math.sin(TAU * f0 * t) + .5 * Math.sin(TAU * f0 * 2.76 * t)) * Math.exp(-t * 75)); };
// glassy bell, for the keys of the hook and the countdown's end
const glass = (b, m, v = 1) => { const f = hz(m + 12); voice(b, 1.6, B.keys, .10 * v, ((m * 5) % 7 - 3) * .12, { rev: .55, dly: .30 }, t => (Math.sin(TAU * f * t) + .45 * Math.sin(TAU * f * 2.756 * t) * Math.exp(-t * 6) + .22 * Math.sin(TAU * f * 5.4 * t) * Math.exp(-t * 14)) * Math.exp(-t * 3.6)); };
const shaker = (b, v = 1) => { const f = svf(); voice(b, .07, B.drums, .10 * v, -.3, { rev: .06 }, t => f(rnd(), 5600, 1.1, 'bp') * Math.min(1, t * 90) * Math.exp(-t * 48) * 2); };

// 808 with a little growl, tuned to the chord
const sub = (b, m, len, v = 1, from = m) => { const L = len * beat; let p = 0; voice(b, L + .05, B.bass, .60 * v, 0, {}, t => { p += hz(from + (m - from) * Math.min(1, t * 14)) * (1 + .6 * Math.exp(-t * 60)) / SR; const e = Math.min(1, t * 300) * (t < L ? Math.exp(-t * 1.6) : Math.exp(-(t - L) * 60)); return Math.tanh(Math.sin(TAU * p) * 2.1 + .22 * Math.sin(TAU * p * 2)) * .8 * e; }); };
// the squiggle: two notes a semitone apart, twice. The fix: a clean fifth going up
const wrongAt = (b, v = 1) => [0, .25].forEach((d, i) => [56, 57].forEach((m, k) => { const s = saw(k * .3), f = svf(); voice(b + d, i ? .22 : .08, B.keys, .11 * v, k ? .3 : -.3, { rev: .12 }, t => f(Math.sign(s(hz(m - i * 1.0 * Math.min(1, t * 9)))), 1500, 1.2, 'lp') * Math.exp(-t * 7)); }));
const right = (b, v = 1) => { glass(b, 73, .9 * v); glass(b + .125, 80, 1.2 * v); press(b, 73, .7 * v); press(b + .125, 80, .9 * v); };
const typeKey = (b, v = 1) => { const f = svf(); voice(b, .05, B.drums, .30 * v, .1, { rev: .08 }, t => f(rnd(), 3200, 2, 'bp') * Math.exp(-t * 130) * 2 + .4 * Math.sin(TAU * 210 * t) * Math.exp(-t * 90)); };

// ---------- arrangement: D♭ major, one chord per bar of four beats (two seconds) ----------
const V = { Gb: [54, 61, 65, 70, 73], Ab: [56, 63, 65, 72, 75], Fm: [53, 60, 63, 68, 72], Bbm: [53, 61, 65, 68, 73], Db: [56, 61, 65, 68, 72] }, root = { Gb: 30, Ab: 32, Fm: 29, Bbm: 34, Db: 37 };
const LOOP = ['Gb', 'Ab', 'Fm', 'Bbm'], TUNE = { Gb: [[0, 77], [1.5, 80], [2.5, 77], [3.5, 75]], Ab: [[0, 75], [1.5, 77], [2.5, 72], [3.5, 73]], Fm: [[0, 72], [1.5, 75], [2.5, 80], [3.5, 77]], Bbm: [[0, 77], [1.5, 73], [2.5, 70], [3.5, 73]] };
// four on the floor, claps on two and four, an off-beat bass and chords that leave room for the keys on screen
function groove(from, to, o = {}) { for (let b0 = from, k = o.at ?? 0; b0 < to; b0 += 4, k++) { const nm = LOOP[k % 4], r = root[nm], ch = V[nm], on = x => b0 + x < to;
  for (let x = 0; x < 4; x++) if (on(x)) { if (!o.nokick) kick(b0 + x, .9); sub(b0 + x + .5, r + 12 * (x === 3), .42, .8 * (o.bass ?? 1)); if (x % 2) clap(b0 + x, .8); hat(b0 + x + .5, .7, 1, -.2); }
  for (let x = 0; x < 16; x++) if (on(x / 4)) { hat(b0 + x / 4, [.35, .16, .26, .2][x % 4]); shaker(b0 + x / 4, [.25, .25, .6, .35][x % 4]); }
  [[0, .5], [1.5, .35], [2.75, .6]].forEach(([x, l]) => on(x) && stab(b0 + x, ch, l, .75 * (o.stab ?? 1), o.bright ?? 1));
  if (o.tune) TUNE[nm].forEach(([x, m], j) => on(x) && (o.tune === 'chop' ? chop(b0 + x, m - 12, .6, .8, j % 2 ? 1 : .6) : glass(b0 + x, m, .55))); } }
const types = seq => seq.forEach(k => k.key && press(s(k.t), note[k.key], 1));
const whoosh = (b, v = .5) => sweep(b - .3, 1, 600, 4600, v, B.fx, 'arc');

// 0-8 s: the old app, muffled. The wipe opens the sound
pad(0, V.Bbm, 8, 1.1, 420, 480); pad(8, V.Gb, 6, 1.2, 480, 900); types(old); for (let b = 8; b < 14; b++) kick(b, .45);
sweep(s(wipe[0]), s(wipe[1] - wipe[0]), 400, 3500, .8, B.fx, 'arc'); right(s(wipe[1]) - .1, 1); sweep(s(6.4), 3.1, 500, 9000, .9); riseTone(s(6.4), 3.1, 61, 80, .8); for (let b = 14, i = 0; b < 15.8; b += .25, i++) snap(b, .3 + i * .06);
// 8-16 s: the new look, the icon, the title
boom(16, 1); groove(16, 26, { tune: 'chop', bright: 1.15 }); whoosh(20); [73, 77, 80, 85].forEach((m, i) => { press(s(iconWipe[0]) + i * .4, m, .7); glass(s(iconWipe[0]) + i * .4, m, .5); }); right(s(iconWipe[1]), 1.1);
boom(s(title1), .6); pad(26, V.Fm, 2, 1, 700, 1500); pad(28, V.Bbm, 4, 1, 900, 3000); [26.5, 27.2].forEach((b, i) => { chop(b, 73 + i * 4, .6, .9, 1); }); sweep(29, 2.9, 500, 8500, .8); for (let b = 30, i = 0; b < 31.8; b += .25, i++) snap(b, .25 + i * .06);
// 16-42 s: one feature after the other, the picture plays the melody
boom(32, .7); groove(32, 84, { stab: .8, bright: .9, bass: .95, tune: 'glass' }); [20, 25, 30, 34, 38].forEach(t => whoosh(s(t)));
snap(s(tapAt), 1.1); press(s(tapAt), 85, .8); types(typoKeys); right(s(18.75) + .5, .8);
sweep(s(pull[0]), 2, 500, 4500, .8, B.fx, 'arc'); [68, 70, 73, 75, 77, 80].forEach((m, i) => press(s(pull[0]) + .2 + i * .28, m, .5)); types(scienceKeys);
sweep(s(swipe[0]), 2, 4000, 500, .8, B.fx, 'arc'); [85, 82, 80, 77, 75].forEach((m, i) => press(s(swipe[0]) + .2 + i * .33, m, .5)); press(s(pick), 85, 1.1); snap(s(pick), .8); sweep(s(back[0]), 1.6, 500, 5200, .7, B.fx, 'arc');
snap(s(30.35), .6); press(s(hold), 73, .6); press(s(menu), 77, .8); snap(s(tapPaste), 1.1); right(s(tapPaste) + .2, 1.2);
accents.forEach(({ t }, i) => { const m = [77, 80, 85][i]; press(s(t), m, 1.1); glass(s(t), m, .9); }); styles.slice(1).forEach(([t], i) => { const m = [80, 85][i]; press(s(t), m, 1.1); glass(s(t), m, .8); });
// 42-52 s: Smart Calculation
boom(84, .7); pad(84, V.Ab, 4, 1.1, 700, 2600); [84.5, 85.2].forEach((b, i) => chop(b, 72 + i * 5, .6, .9, 1)); sweep(86, 1.9, 500, 8000, .8); for (let b = 86.5, i = 0; b < 87.9; b += .25, i++) snap(b, .3 + i * .06);
groove(88, 104, { tune: 'chop', bright: 1.05, stab: .9 }); whoosh(96); types(missedKeys); right(s(missedFix) + .25, 1.3); types(openKeys); right(s(openFix), 1.3);
// 52-60 s: plus, and the ending
boom(104, .9); groove(104, 112, { bright: 1.2, tune: 'chop', at: 0 }); extras.forEach(({ t }, i) => { const m = [73, 77, 80, 85][i]; press(s(t), m, 1.1); glass(s(t), m, .8); }); sweep(110, 1.9, 500, 8000, .7);
boom(112, .9); right(112.4, 1.2); stab(112, V.Gb, 1.5, 1, 1.3); stab(114, V.Ab, 1.5, 1, 1.3); sub(112, 30, 1.8, 1); sub(114, 32, 1.8, 1); [112, 113, 114, 115].forEach(b => kick(b, .85)); [113, 115].forEach(b => clap(b, .8)); for (let b = 112; b < 116; b += .5) hat(b + .25, .4);
[[113.8, 77], [115, 80], [115.5, 82]].forEach(([b, m]) => { press(b, m, 1); glass(b, m, .8); }); stab(116, [49, 56, 61, 65, 68, 72, 77], 2.6, 1.1, 1.3); pad(116, V.Db, 3, 1.3, 3200, 700); sub(116, 37, 2.6, 1); boom(116, .8); clap(116, .8); [73, 77, 80, 84, 89].forEach((m, i) => { press(116.5 + i * .25, m, .8); glass(116.5 + i * .25, m, .8); });

// ---------- mix ----------
// sidechain
const duck = new Float32Array(N).fill(1);
for (const { b, v } of kickTimes) { const s0 = Math.round(at(b) * SR); for (let i = 0; i < .24 * SR && s0 + i < N; i++) { const x = i / (.24 * SR), g = 1 - .80 * v * (1 - x) ** 1.6 * Math.min(1, i / 90 + .2); duck[s0 + i] = Math.min(duck[s0 + i], g); } }
// ping-pong delay, dotted eighth
{ const d = Math.round(.75 * beat * SR), [l, r] = B.dly, ol = new Float32Array(N), or = new Float32Array(N); let zl = 0, zr = 0;
  for (let i = 0; i < N; i++) { const pl = i >= d ? or[i - d] : 0, pr = i >= d ? ol[i - d] : 0; zl += .35 * (l[i] + pl * .42 - zl); zr += .35 * (pr * .42 + r[i] * .3 - zr); ol[i] = zl; or[i] = zr; } B.dly = [ol, or]; }
// reverb: Freeverb-style combs and allpasses
function reverb([L, R]) { const mk = off => { const cs = [1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617].map(d => ({ b: new Float32Array(Math.round(d * 1.09) + off), i: 0, z: 0 })), as = [556, 441, 341, 225].map(d => ({ b: new Float32Array(Math.round(d * 1.09) + off), i: 0 }));
    return x => { let o = 0; for (const c of cs) { const y = c.b[c.i]; c.z = y * .7 + c.z * .3; c.b[c.i] = x + c.z * .80; c.i = (c.i + 1) % c.b.length; o += y; }
      for (const a of as) { const y = a.b[a.i], v = y - o; a.b[a.i] = o + y * .5; a.i = (a.i + 1) % a.b.length; o = v; } return o; }; };
  const a = mk(0), b = mk(23), hl = svf(), hr = svf(), ol = new Float32Array(N), or = new Float32Array(N);
  for (let i = 0; i < N; i++) { ol[i] = a(hl(L[i], 260, .7, 'hp')) * .085; or[i] = b(hr(R[i], 260, .7, 'hp')) * .085; } return [ol, or]; }
const RV = reverb(B.rev);
const lerpAt = (pts, b) => { if (b <= pts[0][0]) return pts[0][1]; for (let i = 1; i < pts.length; i++) if (b < pts[i][0]) { const [b0, v0] = pts[i - 1], [b1, v1] = pts[i]; return v0 * (v1 / v0) ** ((b - b0) / (b1 - b0)); } return pts.at(-1)[1]; };
// muffled while the old app is on screen and while the history covers the calculator
const cutoff = [[0, 1300], [s(wipe[2]), 1500], [16, 19000], [s(swipe[0]), 19000], [s(swipe[1]), 1300], [s(back[0]), 1400], [s(back[1]), 19000], [120, 19000]];
const level = [[0, .8], [15.5, .9], [15.62, .06], [15.95, .06], [16, 1.05], [26, 1], [31.5, .85], [31.62, .06], [31.95, .06], [32, 1.2], [84, 1.2], [87.55, .85], [87.65, .06], [87.95, .06], [88, 1], [104, 1.05], [120, 1]];
const shelf = [svf(), svf()];
const lows = [svf(), svf()], lows2 = [svf(), svf()], hpC = [svf(), svf()], hpL = [svf(), svf()], hpM = [svf(), svf()];
const out = [new Float32Array(N), new Float32Array(N)];
for (let i = 0; i < N; i++) { const b = i / SR / beat, d = duck[i], fc = lerpAt(cutoff, b), wet = fc < 18500, lv = lerpAt(level, b);
  for (let c = 0; c < 2; c++) {
    let m = B.kick[c][i] * .54 + B.drums[c][i] * (.55 + .45 * d) * 2.6 + B.bass[c][i] * d * .40 + hpC[c](B.chords[c][i], 170, .7, "hp") * d * 1.6;
    m += hpL[c](B.lead[c][i], 220, .7, "hp") * (.35 + .65 * d) * 1.9;
    const f1 = lows[c](m, fc, .8, 'lp'), f2 = lows2[c](f1, fc, .7, 'lp'); if (wet) m = f2;
    m *= lv; m += B.keys[c][i] * (.7 + .3 * d) * 1.65 + B.fx[c][i] * .62 * Math.min(1, lv * 1.25) + RV[c][i] * lv ** .5 * (.35 + .65 * d) * .9 + B.dly[c][i] * (.3 + .7 * d) * .55;
    m += .7 * shelf[c](m, 4500, .7, 'hp'); out[c][i] = hpM[c](m, 30, .7, 'hp'); } }
// glue: gentle saturation, then a look-ahead limiter
const drive = 1.25, ceil = .80, look = Math.round(.004 * SR); for (const ch of out) for (let i = 0; i < N; i++) ch[i] = Math.tanh(ch[i] * drive);
const peak = new Float32Array(N); for (let i = 0; i < N; i++) peak[i] = Math.max(Math.abs(out[0][i]), Math.abs(out[1][i]));
let g = 1; const gains = new Float32Array(N); for (let i = 0; i < N; i++) { let p = 0; for (let k = 0; k < look && i + k < N; k += 2) if (peak[i + k] > p) p = peak[i + k]; const want = p > ceil ? ceil / p : 1; g += (want - g) * (want < g ? .03 : .0004); gains[i] = g; }
const fadeFrom = 58.6; const pcm = Buffer.alloc(44 + N * 4); pcm.write('RIFF', 0); pcm.writeUInt32LE(36 + N * 4, 4); pcm.write('WAVEfmt ', 8); pcm.writeUInt32LE(16, 16); pcm.writeUInt16LE(1, 20); pcm.writeUInt16LE(2, 22); pcm.writeUInt32LE(SR, 24); pcm.writeUInt32LE(SR * 4, 28); pcm.writeUInt16LE(4, 32); pcm.writeUInt16LE(16, 34); pcm.write('data', 36); pcm.writeUInt32LE(N * 4, 40);
for (let i = 0; i < N; i++) { const t = i / SR, f = t > fadeFrom ? Math.max(0, 1 - (t - fadeFrom) / (dur - fadeFrom)) ** 1.5 : 1; for (let c = 0; c < 2; c++) pcm.writeInt16LE(Math.round(Math.max(-ceil, Math.min(ceil, out[c][i] * gains[i])) * f * 32767), 44 + i * 4 + c * 2); }
fs.writeFileSync(process.argv[2], pcm);
// per-bus level report
const rms = b => 10 * Math.log10(b.reduce((s, ch) => s + ch.reduce((a, x) => a + x * x, 0), 0) / (2 * N) + 1e-12);
for (const k of Object.keys(B)) console.log(k.padEnd(7), rms(B[k]).toFixed(1)); console.log('verb   ', rms(RV).toFixed(1), 'min limiter gain', Math.min(...[0]) || gains.reduce((a, x) => Math.min(a, x), 1).toFixed(2));
