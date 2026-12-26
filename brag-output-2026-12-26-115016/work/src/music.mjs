// Original track, synthesised from scratch: node music.mjs out.wav
import fs from 'node:fs';
import './timeline.js';
const { beat, dur, note, oops, bracket, fourteen, title, update, wipe, icon, colors, plus, extras, smart, rounds, lose, win, fall, typo, tapAt, pull, science, swipe, pick, back, live, accents, dark, tiles, outro, squiggle, correct, cta } = globalThis.TL;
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

// ---------- arrangement: D♭ major, one chord per bar ----------
const V = { Gb: [54, 61, 65, 70, 73], Ab: [56, 63, 65, 72, 75], Fm: [53, 60, 63, 68, 72], Bbm: [53, 61, 65, 68, 73], Db: [56, 61, 65, 68, 72] }, root = { Gb: 30, Ab: 32, Fm: 29, Bbm: 34, Db: 37 };
const TUNE = [[[0, 77], [.5, 73], [.75, 77], [1.5, 80], [2, 77], [2.75, 75], [3.25, 73], [3.5, 75]], [[0, 75], [.5, 77], [1, 75], [1.75, 72], [2.5, 68], [3, 72], [3.5, 75]], [[0, 80], [.5, 77], [.75, 80], [1.5, 82], [2, 80], [2.75, 77], [3.25, 75], [3.5, 77]], [[0, 77], [.75, 75], [1.5, 73], [2, 70], [2.5, 73], [3, 75], [3.5, 73]]];
const KICKS = [0, 1, 2, 2.75, 3.5];
const tune = (from, i, v, how = 'chop', skip = () => false) => TUNE[i].forEach(([x, m], j, a) => { if (skip(x)) return; const l = (a[j + 1]?.[0] ?? 4) - x; how === 'chop' ? chop(from + x, m - 12, Math.min(.42, l * .75), v, j % 2 ? 1 : .5, j % 3 ? m - 12 : m - 14) : glass(from + x, m, v); });
function groove(from, names, o = {}) { names.forEach((nm, k) => { const b0 = from + k * 4, r = root[nm], ch = V[nm], last = k === names.length - 1;
  KICKS.forEach((x, i) => { if (o.light && (x === 2.75)) return; kick(b0 + x, i > 2 ? .82 : 1); sub(b0 + x, r + (i === 3 ? 12 : i === 4 ? 7 : 0), [.7, .7, .55, .5, .4][i], (o.bass ?? 1) * (i > 2 ? .85 : 1)); });
  clap(b0 + 1, o.clap ?? 1); clap(b0 + 3, o.clap ?? 1); snap(b0 + 1.75, .4); if (k % 2) [3.25, 3.5, 3.75].forEach((x, i) => snap(b0 + x, .3 + i * .16));
  for (let i = 0; i < 16; i++) { hat(b0 + i / 4, [.5, .2, .34, .24][i % 4] * (o.hat ?? 1)); shaker(b0 + i / 4, [.3, .3, .8, .4][i % 4]); } for (let i = 0; i < 4; i++) hat(b0 + i + .5, .85 * (o.hat ?? 1), 1, -.2);
  if (last && o.roll) for (let i = 0; i < 6; i++) hat(b0 + 3.25 + i / 8, .35 + i * .07);
  (o.sus ? [[0, 1.4], [1.5, .9], [2.75, 1]] : [[0, .3], [.75, .22], [1.5, .5], [2.75, .22], [3.5, .3]]).forEach(([x, l]) => stab(b0 + x, ch, l, (o.stab ?? 1) * .8, o.bright || 1)); }); }

// 0-8 hook
pad(0, [46, 53, 61], 4, 1, 260, 520); boom(0, .5); wrongAt(0, 1.2); [1, 2, 3].forEach(b => { wrongAt(b, .85); kick(b, .55); }); for (let b = .5; b < 4; b += .5) typeKey(b, .6);
sweep(3, 1, 500, 5000, .6); kick(bracket, 1); clap(bracket, .8); right(bracket, 1.1); pad(bracket, V.Gb, 3.6, 1.3, 600, 5200); sub(bracket, 42, 1.2, .8); snap(4.75, .6); kick(5, .7); snap(5.25, .5);
[73, 77, 80].forEach((m, i) => { press(fourteen + i * .125, m, 1); glass(fourteen + i * .125, m, .7); }); kick(fourteen, .9); for (let b = 6, i = 0; b < 7.7; b += i < 5 ? .25 : .125, i++) snap(b, .3 + i * .05); kick(6, .8); kick(7, .8); sweep(5.75, 2, 500, 9500, .9); riseTone(5.75, 1.95, 61, 85, .9);

// 8-16 version 4: the old screen, the wipe, the new icon
boom(update, 1); groove(8, ['Gb', 'Ab'], { bright: 1.25, roll: 1 }); tune(8, 0, 1.05); tune(12, 1, .8, 'chop', x => x < .7); [73, 75, 77, 80, 82, 85, 87, 89].forEach((m, i) => press(9.4 + i * .125, m, .35));
sweep(wipe[0] - .1, wipe[1] - wipe[0] + .2, 600, 9000, 1.1, B.fx, 'arc'); [68, 70, 73, 77, 80, 82, 85, 89].forEach((m, i) => { press(wipe[0] + i * .09, m, .6); glass(wipe[0] + i * .09, m, .4); }); right(wipe[1], .9); sweep(icon - .1, .6, 900, 6000, .5, B.fx, 'arc'); snap(icon, 1); right(icon + .3, 1.3);

// 16-28 the new ways to use it
groove(16, ['Fm', 'Bbm', 'Gb'], { sus: 1, bright: .95, light: 1, stab: .9 }); tune(16, 2, .75, 'glass'); tune(20, 3, .75, 'glass'); tune(24, 0, .75, 'glass'); [16, 20, 24].forEach((b, i) => { chop(b + .15, 73, .3, .8, .4); chop(b + .7, [77, 80, 82][i] - 12, .5, .9, 1); sweep(b - .2, .7, 700, 5200, .6, B.fx, 'arc'); snap(b + .5, .7); });
snap(tapAt, 1.2); press(tapAt, 85, .8); typo.slice(1).forEach(k => press(k.b, note[k.key], 1.1)); press(19.76, note.del, .6); sweep(pull[0], pull[1] - pull[0], 500, 5000, .9, B.fx, 'arc'); [68, 70, 73, 75, 77, 80].forEach((m, i) => press(pull[0] + .1 + i * .14, m, .5)); science.forEach(k => press(k.b, note[k.key], 1));
sweep(swipe[0], swipe[1] - swipe[0], 4000, 500, .9, B.fx, 'arc'); [85, 82, 80, 77, 75].forEach((m, i) => press(swipe[0] + .1 + i * .17, m, .5)); press(pick, 85, 1.1); snap(pick, .8); sweep(back[0], .8, 500, 5200, .8, B.fx, 'arc');

// 28-40 customization: every change of a setting is a note, then the new colors
sweep(27.7, .8, 500, 6000, .8, B.fx, 'arc'); boom(28, .7); groove(28, ['Fm', 'Ab'], { stab: .35, bright: .7, clap: .8, hat: .7, bass: .9 }); for (let i = 0; i < 7; i++) press(tiles + i * .07, 65 + [0, 3, 7, 10, 12, 15, 19][i], .55);
live.forEach(([b], i) => { const m = [73, 77, 80, 77, 80, 82, 87][i]; press(b, m, 1.15); glass(b, m, .8); stab(b, [m - 12, m - 5, m], .18, .8, 1.3); snap(b, .5); }); for (let b = 35, i = 0; b < 35.8; b += .125, i++) snap(b, .3 + i * .08); sweep(34, 1.8, 500, 9500, .9); riseTone(34, 1.8, 65, 89, .8);
boom(colors, 1.1); groove(36, ['Gb'], { bright: 1.5, stab: 1.1, roll: 1 }); tune(36, 2, 1.1); accents.forEach(({ b }, i) => { const m = [73, 77, 80, 82, 85, 87, 89][i]; press(b, m, 1); glass(b, m, .8); }); boom(dark, .6); for (let b = 39, i = 0; b < 39.9; b += .125, i++) snap(b, .3 + i * .08); sweep(38.5, 1.4, 500, 8000, .7);

// 40-56 Smart Calculation
boom(title, 1); groove(40, ['Ab', 'Fm', 'Bbm', 'Gb'], { bright: 1.2, roll: 1 }); tune(40, 1, 1.05); tune(44, 2, .5, 'chop', x => x < 1); tune(48, 3, .5, 'chop', x => x < 1); tune(52, 0, .55, 'chop', x => x < 1); [73, 75, 77, 80, 82, 85, 87, 89].forEach((m, i) => press(41.7 + i * .125, m, .35));
smart.forEach(s => { s.keys.forEach(k => press(k.b, note[k.key], 1)); wrongAt(s.wrong, 1.1); right(s.fix, 1.3); sweep(s.from - .25, .7, 700, 5200, .6, B.fx, 'arc'); }); press(47.76, note.del, .6); press(51.76, note.del, .6);

// 56-68 round by round
boom(56, .7); groove(56, ['Fm', 'Ab', 'Gb'], { stab: .8, bright: .8, bass: 1 }); sweep(55.6, .8, 400, 3600, .8, B.fx, 'arc');
rounds.forEach((r, i) => { if (r.paste) { press(r.b + .1, 77, .9); snap(r.b + .9, 1.2); press(r.b + .95, 85, 1); } else [...r.us].forEach((k, j) => press(r.b + .45 + j * r.step, note[k], .85));
  if (r.bad === '8') { press(r.b + lose, 61, 1.1); wrongAt(r.b + lose, 1); } else wrongAt(r.b + lose, 1.35); right(r.b + win, 1.5); stab(r.b + win, V.Db.map(m => m + 12), .4, .8 + i * .2, 1.5); [77, 80, 85, 89].slice(0, 2 + i).forEach((m, j) => glass(r.b + win + .25 + j * .125, m, .7)); });
{ const s = saw(), f = svf(); voice(fall, 1.0 * beat, B.lead, .28, 0, { rev: .3 }, t => f(s(hz(76 - 30 * t / (beat) )), 2400, 1.2, 'lp') * Math.min(1, t * 60)); } 

// 68-76 plus: a rising note for every feature
boom(plus, 1.1); groove(68, ['Bbm', 'Ab'], { bright: 1.35, roll: 1 }); tune(68, 0, .95, 'chop', x => x > .8 && x < 1.2); tune(72, 1, .85); chop(68, 73, .4, 1, 1, 68);
extras.forEach(({ b }, i) => { const m = [70, 73, 75, 77, 80, 82, 85, 87][i]; press(b, m, 1.15); glass(b, m, .8); snap(b, .45); }); sweep(74.2, 1.7, 500, 8500, .8);

// 76-84 outro: typing, the squiggle, and the last fix
[...'CalculaterPlus'].forEach((c, i) => { typeKey(76.3 + i * .125, 1.3); press(76.3 + i * .125, [61, 65, 68, 73][i % 4], .35); }); pad(76, V.Ab, 2.1, .8, 300, 700); wrongAt(squiggle, 1.5); kick(squiggle, .5);
boom(correct, .5); right(correct, 1.6); chop(correct, 73, .35, .8, 1, 68); kick(correct); clap(correct + .5, .7); snap(correct + .75, .9);
groove(80, ['Gb'], { bright: 1.4, stab: 0, bass: 0, hat: .8 }); boom(80, .8); stab(80, V.Gb, .5, 1, 1.4); stab(81, V.Ab, .5, 1, 1.4); sub(80, 30, .9, 1); sub(81, 32, .8, 1); [[80, 77], [80.5, 80], [81, 82], [81.5, 87]].forEach(([b, m]) => { chop(b, m - 12, .35, 1, 1); glass(b, m, .7); }); [0, .25, .5, .75].forEach((x, i) => press(81 + x, [80, 82, 85, 89][i], .8));
stab(82, [49, 56, 61, 65, 68, 72, 77], 1.4, 1.1, 1.3); pad(82, V.Db, 1.4, 1.3, 3200, 700); sub(82, 37, 1.6, 1); boom(82, .8); clap(82, .8); [73, 77, 80, 84, 89].forEach((m, i) => { press(82 + i * .125, m, .8); glass(82 + i * .125, m, .8); });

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
// "underwater" while the history covers the calculator
const cutoff = [[swipe[0], 19000], [swipe[1], 1100], [back[0], 1200], [back[1], 19000], [84, 19000]];
// quiet hook and breakdown, and a breath before each drop
const level = [[0, .62], [4, .72], [7.55, .82], [7.66, .82], [7.74, .05], [7.95, .05], [8, 1.05], [15.9, 1.05], [16, .95], [28, .92], [35.6, .95], [35.82, .95], [35.88, .05], [35.97, .05], [36, 1.08], [40, 1], [67.2, 1], [67.85, .45], [67.97, .3], [68, 1.08], [75.9, 1.08], [76, .6], [78.9, .6], [79, .95], [84, .95]];
const shelf = [svf(), svf()];
const lows = [svf(), svf()], lows2 = [svf(), svf()], hpC = [svf(), svf()], hpL = [svf(), svf()], hpM = [svf(), svf()];
const out = [new Float32Array(N), new Float32Array(N)];
for (let i = 0; i < N; i++) { const b = i / SR / beat, d = duck[i], fc = lerpAt(cutoff, b), wet = b > swipe[0] - .05 && b < back[1] + .05, lv = lerpAt(level, b);
  for (let c = 0; c < 2; c++) {
    let m = B.kick[c][i] * .54 + B.drums[c][i] * (.55 + .45 * d) * 2.6 + B.bass[c][i] * d * .40 + hpC[c](B.chords[c][i], 170, .7, "hp") * d * 1.6;
    m += hpL[c](B.lead[c][i], 220, .7, "hp") * (.35 + .65 * d) * 1.9;
    const f1 = lows[c](m, fc, .8, 'lp'), f2 = lows2[c](f1, fc, .7, 'lp'); if (wet) m = f2;
    m *= lv; m += B.keys[c][i] * (.7 + .3 * d) * 1.65 + B.fx[c][i] * .62 * Math.min(1, lv * 1.25) + RV[c][i] * lv ** .5 * (.35 + .65 * d) * .9 + B.dly[c][i] * (.3 + .7 * d) * .55;
    m += .7 * shelf[c](m, 4500, .7, 'hp'); out[c][i] = hpM[c](m, 30, .7, 'hp'); } }
// glue: gentle saturation, then a look-ahead limiter
const drive = .92, ceil = .80, look = Math.round(.004 * SR); for (const ch of out) for (let i = 0; i < N; i++) ch[i] = Math.tanh(ch[i] * drive);
const peak = new Float32Array(N); for (let i = 0; i < N; i++) peak[i] = Math.max(Math.abs(out[0][i]), Math.abs(out[1][i]));
let g = 1; const gains = new Float32Array(N); for (let i = 0; i < N; i++) { let p = 0; for (let k = 0; k < look && i + k < N; k += 2) if (peak[i + k] > p) p = peak[i + k]; const want = p > ceil ? ceil / p : 1; g += (want - g) * (want < g ? .03 : .0004); gains[i] = g; }
const fadeFrom = at(82.6); const pcm = Buffer.alloc(44 + N * 4); pcm.write('RIFF', 0); pcm.writeUInt32LE(36 + N * 4, 4); pcm.write('WAVEfmt ', 8); pcm.writeUInt32LE(16, 16); pcm.writeUInt16LE(1, 20); pcm.writeUInt16LE(2, 22); pcm.writeUInt32LE(SR, 24); pcm.writeUInt32LE(SR * 4, 28); pcm.writeUInt16LE(4, 32); pcm.writeUInt16LE(16, 34); pcm.write('data', 36); pcm.writeUInt32LE(N * 4, 40);
for (let i = 0; i < N; i++) { const t = i / SR, f = t > fadeFrom ? Math.max(0, 1 - (t - fadeFrom) / (dur - fadeFrom)) ** 1.5 : 1; for (let c = 0; c < 2; c++) pcm.writeInt16LE(Math.round(Math.max(-ceil, Math.min(ceil, out[c][i] * gains[i])) * f * 32767), 44 + i * 4 + c * 2); }
fs.writeFileSync(process.argv[2], pcm);
// per-bus level report
const rms = b => 10 * Math.log10(b.reduce((s, ch) => s + ch.reduce((a, x) => a + x * x, 0), 0) / (2 * N) + 1e-12);
for (const k of Object.keys(B)) console.log(k.padEnd(7), rms(B[k]).toFixed(1)); console.log('verb   ', rms(RV).toFixed(1), 'min limiter gain', Math.min(...[0]) || gains.reduce((a, x) => Math.min(a, x), 1).toFixed(2));
