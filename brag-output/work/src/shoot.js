// node shoot.js still <out.jpg> <beat...>   |   node shoot.js frames <dir> <workers>
const { chromium } = require('playwright'), fs = require('fs'), path = require('path'); require('./timeline.js');
const { beat, FPS, dur } = globalThis.TL, url = 'file://' + path.join(__dirname, 'index.html');
const open = async br => { const p = await br.newPage({ viewport: { width: 1080, height: 1920 } }); p.on('pageerror', e => console.log('PAGE', e.message)); p.on('console', m => m.type() === 'error' && console.log(m.text())); await p.goto(url); await p.evaluate(() => window.ready); return p; };
(async () => { const [mode, out, ...rest] = process.argv.slice(2), br = await chromium.launch();
  if (mode === 'still') { const p = await open(br); for (const b of rest) { await p.evaluate(t => render(t), +b * beat); await p.screenshot({ path: `${out}/b${(+b).toFixed(2).padStart(5, '0')}.jpg`, type: 'jpeg', quality: 90 }); } }
  else { fs.mkdirSync(out, { recursive: true }); const n = Math.round(dur * FPS), w = +rest[0] || 4; let next = 0; await Promise.all(Array.from({ length: w }, async () => { const p = await open(br); while (next < n) { const i = next++; await p.evaluate(t => render(t), i / FPS); await p.screenshot({ path: `${out}/${String(i).padStart(5, '0')}.jpg`, type: 'jpeg', quality: 97 }); } })); console.log(n, 'frames'); }
  await br.close(); })();
