// Original track, synthesised from scratch: node music.mjs out.wav
import fs from 'node:fs';
import './timeline.js';
const { beat, dur, note, hookChars, live, science, answer, accents, pull, swipe, sticker, pick, EQUALS } = globalThis.TL;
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

// ---------- arrangement ----------
const Fm = [53, 60, 63, 67, 68], Db = [49, 60, 63, 65, 68], Ab = [56, 60, 63, 67, 70], Eb = [51, 58, 63, 65, 70];
const root = { Fm: 29, Db: 25, Ab: 32, Eb: 27 }, voicing = { Fm, Db, Ab, Eb };
const riff = [72, 75, 77, 80, 77, 82, 77, 84]; // 8 ÷ 2 ( 2 + 2 )

// 0-8 hook: the riff is typed, then the two sides trade blows
pad(0, Fm.slice(1), 4, 1.15, 350, 900); pad(4, Db.slice(1), 3.4, 1.25, 700, 3200);
hookChars.forEach(({ c, b }) => press(b, note[c], 1.1)); boom(0, .5); kick(0, .85);
[2, 3, 4, 5, 6].forEach((b, i) => { kick(b, .9); stab(b, i % 2 ? [68, 72, 75] : [60, 63, 67], .3, 1.25, .8); press(b, i % 2 ? 80 : 72, .8); });
[2.5, 3.5, 4.5, 5.5].forEach(b => snap(b, .8)); for (let b = 2; b < 7; b += .25) hat(b, .35 + .5 * (b - 2) / 5 + (b % .5 ? 0 : .12));
hookChars.forEach(({ c }, i) => press(4 + i * .25, note[c] - 12, .55));
sweep(4, 3.5, 500, 9000, .9); riseTone(4, 3.5, 53, 77, .9);
for (let b = 6, i = 0; b < 7.25; b += i < 4 ? .25 : .125, i++) snap(b, .35 + i * .05);
press(7.5, note['=']); snap(7.5, .8);

// four-on-the-floor sections
function groove(from, names, opt = {}) {
  names.forEach((nm, k) => { const b0 = from + k * 4, r = root[nm], ch = voicing[nm];
    if (opt.club) [0, 1, 2, 2.75, 3.5].forEach((o, i) => kick(b0 + o, i > 2 ? .85 : 1)); else for (let i = 0; i < 4; i++) kick(b0 + i);
    clap(b0 + 1); clap(b0 + 3);
    for (let i = 0; i < 16; i++) hat(b0 + i / 4, [.55, .28, .2, .42][i % 4]); for (let i = 0; i < 4; i++) hat(b0 + i + .5, .85, 1, -.15);
    (opt.club ? [[0, .4, 0], [.75, .22, 0], [1.5, .4, 12], [2.25, .2, 0], [2.75, .4, 0], [3.5, .4, 7]] : [[.5, .42, 0], [1.5, .22, 0], [1.75, .2, 12], [2.5, .42, 0], [3.25, .2, 7], [3.5, .4, 12]])
      .forEach(([o, l, up]) => bassNote(b0 + o, r + (r < 27 ? 12 : 0) + up, l));
    if (!opt.noStab) [0, .75, 1.5, 2.5, 3.25].forEach((o, i) => stab(b0 + o, ch, i === 2 || i === 3 ? .5 : .28, .9, opt.bright || 1)); });
}
boom(8, .8); groove(8, ['Fm', 'Db'], { bright: 1.05 });
// the drop's melody is the expression itself
const melody = (from, v, tr = 0) => { [0, .5, .75, 1.5, 2, 2.5, 2.75, 3.5].forEach((o, i) => chop(from + o, riff[i] - 12 + tr, [.4, .22, .6, .4, .4, .2, .6, .45][i], v, i % 3 ? 1 : .6, riff[i] - 12 + tr - (i % 2 ? 2 : 0))); };
melody(8, 1); melody(12, .42);
live.forEach(k => press(k.b, note[k.key], 1.05)); sweep(15, 1, 600, 7000, .7);

boom(16, .55); groove(16, ['Ab', 'Eb'], { bright: 1.15 });
sweep(pull[0], pull[1] - pull[0], 500, 5200, 1.0, B.fx, 'arc'); [68, 72, 75, 79, 80, 84].forEach((m, i) => press(pull[0] + .25 + i * .25, m, .5));
melody(16, .55, -5 + 5); science.forEach(k => press(k.b, note[k.key], k.b === 23 ? 1.25 : .95)); snap(23, .7); sweep(23, 1, 700, 7500, .7);

groove(24, ['Fm', 'Db'], { bright: .9 }); pad(24, Fm, 4, .9, 900, 700); pad(28, Db, 4, .9, 700, 2400);
sweep(swipe[0], swipe[1] - swipe[0], 3800, 420, 1.0, B.fx, 'arc');
[84, 80, 77, 75, 72].forEach((m, i) => press(swipe[0] + .25 + i * .25, m, .55));
snap(sticker, 1.3); chop(sticker, 65, .28, .9, .4, 68); chop(sticker + .5, 60, .45, .9, .4, 65);
press(pick[0], 80, 1.2); press(pick[0] + .25, 84, .9); sweep(pick[0], 1.6, 500, 5500, .8, B.fx, 'arc'); sweep(31, 1, 800, 8000, .7);

boom(32, .8); groove(32, ['Ab', 'Eb'], { club: true, bright: 1.35 });
accents.forEach(({ b }, i) => { press(b, riff[i], 1.15); press(b, riff[i] + 12, .35); }); melody(36, .95);
for (let i = 0; i < 12; i++) press(36 + i * .125, [68, 70, 72, 75, 77, 80, 82, 84, 87, 89, 92, 94][i], .42);
sweep(38, 1.9, 7000, 350, 1.1, B.fx, 'up'); riseTone(38, 1.9, 75, 51, .8);
for (let b = 39; b < 39.8; b += .125) snap(b, .3);

// 40-44: everything stops, only the keys are left
answer.forEach(k => press(k.b, note[k.key], k.b === 41.5 ? 1.5 : 1.25)); press(41.5, note['×'] + 12, .7); press(41.75, 87, .5);
pad(40, [37, 49], 3.7, 1.5, 220, 700); pad(41.5, [72, 75, 80], 2.2, .8, 500, 2600);
[40, 41, 42, 43].forEach((b, i) => { kick(b, .5); kick(b + .22, .28); });
sweep(42, 1.95, 400, 9500, 1.0); riseTone(42, 1.95, 56, 80, 1.0);
for (let i = 0; i < 8; i++) hat(43 + i / 8, .3 + i * .06);

// 44: sixteen
boom(44, 1.25); groove(44, ['Fm'], { bright: 1.35 }); melody(44, 1.05); stab(44, [...Fm, 72, 77], .6, 1.2, 1.5);
press(EQUALS, note['='], 1.2); sweep(47, 1, 600, 9000, .9);
// 48-54: outro
boom(48, .9); groove(48, ['Db'], { bright: 1.2 }); melody(48, .8);
[0, .325, .65, .975].forEach((o, i) => press(48.5 + o, [72, 77, 80, 84][i], 1));
kick(52); clap(52, .8); boom(52, .8); stab(52, [44, 56, 60, 63, 67, 72, 75], 1.3, 1.25, 1.2); pad(52, [56, 63, 67, 72, 75], 1.2, 1.4, 3000, 700);
bassNote(52, 32, 1.6, .9); [72, 75, 80, 84, 87].forEach((m, i) => press(52 + i * .125, m, .8));

// ---------- mix ----------
// sidechain
const duck = new Float32Array(N).fill(1);
for (const { b, v } of kickTimes) { const s0 = Math.round(at(b) * SR); for (let i = 0; i < .30 * SR && s0 + i < N; i++) { const x = i / (.30 * SR), g = 1 - .80 * v * (1 - x) ** 1.6 * Math.min(1, i / 90 + .2); duck[s0 + i] = Math.min(duck[s0 + i], g); } }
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
const cutoff = [[24.75, 19000], [26.5, 750], [30, 850], [31.25, 19000]];
// quiet hook and breakdown, and a breath before each drop
const level = [[0, .62], [4, .62], [7.45, .8], [7.7, .8], [7.8, .05], [7.95, .05], [8, 1], [24.75, 1], [26.5, .8], [30, .8], [31.25, 1], [39.5, 1], [39.95, .42], [41, .40], [43.5, .62], [43.75, .62], [43.86, .05], [43.97, .05], [44, 1.08]];
const shelf = [svf(), svf()];
const lows = [svf(), svf()], lows2 = [svf(), svf()], hpC = [svf(), svf()], hpL = [svf(), svf()], hpM = [svf(), svf()];
const out = [new Float32Array(N), new Float32Array(N)];
for (let i = 0; i < N; i++) { const b = i / SR / beat, d = duck[i], fc = lerpAt(cutoff, b), wet = b > 24.7 && b < 31.3, lv = lerpAt(level, b);
  for (let c = 0; c < 2; c++) {
    let m = B.kick[c][i] * .62 + B.drums[c][i] * (.55 + .45 * d) * 1.75 + B.bass[c][i] * d * .50 + hpC[c](B.chords[c][i], 170, .7, "hp") * d * 1.25;
    m += hpL[c](B.lead[c][i], 220, .7, "hp") * (.35 + .65 * d) * 1.9;
    const f1 = lows[c](m, fc, .8, 'lp'), f2 = lows2[c](f1, fc, .7, 'lp'); if (wet) m = f2;
    m *= lv; m += B.keys[c][i] * (.7 + .3 * d) * 1.65 + B.fx[c][i] * .62 * Math.min(1, lv * 1.25) + RV[c][i] * lv ** .5 * (.35 + .65 * d) * .9 + B.dly[c][i] * (.3 + .7 * d) * .55;
    m += .45 * shelf[c](m, 4500, .7, 'hp'); out[c][i] = hpM[c](m, 30, .7, 'hp'); } }
// glue: gentle saturation, then a look-ahead limiter
const drive = 1.05, ceil = .84, look = Math.round(.004 * SR); for (const ch of out) for (let i = 0; i < N; i++) ch[i] = Math.tanh(ch[i] * drive);
const peak = new Float32Array(N); for (let i = 0; i < N; i++) peak[i] = Math.max(Math.abs(out[0][i]), Math.abs(out[1][i]));
let g = 1; const gains = new Float32Array(N); for (let i = 0; i < N; i++) { let p = 0; for (let k = 0; k < look && i + k < N; k += 2) if (peak[i + k] > p) p = peak[i + k]; const want = p > ceil ? ceil / p : 1; g += (want - g) * (want < g ? .03 : .0004); gains[i] = g; }
const fadeFrom = at(53); const pcm = Buffer.alloc(44 + N * 4); pcm.write('RIFF', 0); pcm.writeUInt32LE(36 + N * 4, 4); pcm.write('WAVEfmt ', 8); pcm.writeUInt32LE(16, 16); pcm.writeUInt16LE(1, 20); pcm.writeUInt16LE(2, 22); pcm.writeUInt32LE(SR, 24); pcm.writeUInt32LE(SR * 4, 28); pcm.writeUInt16LE(4, 32); pcm.writeUInt16LE(16, 34); pcm.write('data', 36); pcm.writeUInt32LE(N * 4, 40);
for (let i = 0; i < N; i++) { const t = i / SR, f = t > fadeFrom ? Math.max(0, 1 - (t - fadeFrom) / (dur - fadeFrom)) ** 1.5 : 1; for (let c = 0; c < 2; c++) pcm.writeInt16LE(Math.round(Math.max(-ceil, Math.min(ceil, out[c][i] * gains[i])) * f * 32767), 44 + i * 4 + c * 2); }
fs.writeFileSync(process.argv[2], pcm);
// per-bus level report
const rms = b => 10 * Math.log10(b.reduce((s, ch) => s + ch.reduce((a, x) => a + x * x, 0), 0) / (2 * N) + 1e-12);
for (const k of Object.keys(B)) console.log(k.padEnd(7), rms(B[k]).toFixed(1)); console.log('verb   ', rms(RV).toFixed(1), 'min limiter gain', Math.min(...[0]) || gains.reduce((a, x) => Math.min(a, x), 1).toFixed(2));
