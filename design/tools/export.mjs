#!/usr/bin/env node
/*
 * export.mjs — export one page of a Claude Design canvas into plain files that open anywhere.
 *
 * Usage:
 *   node design/tools/export.mjs --source <canvas folder> --page <page id> --out design/mockups/<feature>
 *        [--blocks <page id>] [--no-png]
 *
 *   <canvas folder> holds canvas.json and the *.dc.html files (download the canvas, or use
 *   design/mockups/<feature>/source/).
 *
 * Writes into --out:
 *   NN-<flow>.html   one standalone HTML per flow row (all screens of that row, links between screens work)
 *   png/NN-<Screen>.png  one PNG per screen (390 px wide frame, 2x scale)
 *   index.md         list of flows, their screens and PNGs
 *   source/          a copy of the raw canvas files used, so it can be re-opened in Claude Design
 *   components.html  (with --blocks) the building-block artboards in their default state
 *
 * Fonts: Google Fonts links are replaced by the bundled Inter font in design/system/assets/fonts,
 * so every export works offline.
 *
 * Needs Node 18+ and Playwright (`npm install` in design/tools, then `npx playwright install chromium`).
 */
import { createServer } from 'node:http';
import { readFileSync, writeFileSync, mkdirSync, existsSync, copyFileSync, rmSync } from 'node:fs';
import { join, dirname, relative, resolve, extname } from 'node:path';
import { fileURLToPath } from 'node:url';
import { createRequire } from 'node:module';

const here = dirname(fileURLToPath(import.meta.url));
const require = createRequire(import.meta.url);

function arg(name, def) {
  const i = process.argv.indexOf('--' + name);
  if (i === -1) return def;
  const v = process.argv[i + 1];
  return v && !v.startsWith('--') ? v : true;
}

const source = resolve(arg('source', ''));
const pageId = arg('page', '');
const out = resolve(arg('out', ''));
const blocksPage = arg('blocks', null);
const withPng = !process.argv.includes('--no-png');
if (!arg('source') || !pageId || !arg('out')) {
  console.error('Usage: node export.mjs --source <canvas folder> --page <page id> --out <folder> [--blocks <page id>] [--no-png]');
  process.exit(2);
}

function loadPlaywright() {
  for (const p of ['playwright', '/opt/npm-tools/node_modules/playwright']) {
    try {
      return require(p);
    } catch {
      /* try next */
    }
  }
  console.error('Playwright not found. Run `npm install` in design/tools, then `npx playwright install chromium`.');
  process.exit(1);
}

const canvas = JSON.parse(readFileSync(join(source, 'canvas.json'), 'utf8'));
const slug = (s) => s.toLowerCase().replace(/^[0-9]+\s*·\s*/, '').replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

// ---- 1. Work out the flow rows of the page: boards grouped by y, titled by the note above them.
function rowsOf(page) {
  const boards = Object.entries(canvas.boards)
    .filter(([, b]) => b.page === page)
    .map(([file, b]) => ({ file, ...b }));
  const notes = Object.values(canvas.notes || {}).filter((n) => n.page === page && /^title/.test(n.kind || ''));
  const byY = new Map();
  for (const b of boards) {
    if (!byY.has(b.y)) byY.set(b.y, []);
    byY.get(b.y).push(b);
  }
  const ys = [...byY.keys()].sort((a, b) => a - b);
  return ys.map((y, i) => {
    // Title note sits just above the row (the closest note above it).
    const above = notes.filter((n) => n.y < y).sort((a, b) => b.y - a.y)[0];
    const title = above && y - above.y <= 400 ? above.text : `Flow ${i + 1}`;
    const n = String(i + 1).padStart(2, '0');
    return { n, title, file: `${n}-${slug(title)}.html`, boards: byY.get(y).sort((a, b) => a.x - b.x) };
  });
}

const rows = rowsOf(pageId);
if (!rows.length) {
  console.error(`No artboards on page "${pageId}". Pages: ${(canvas.pages || []).map((p) => p.id).join(', ')}`);
  process.exit(1);
}
const hrefMap = {};
for (const r of rows) for (const b of r.boards) hrefMap[b.file] = `${r.file}#${b.file.replace('.dc.html', '')}`;

// ---- 2. Tiny static server: canvas files + the renderer.
const fontsDir = resolve(here, '../system/assets/fonts');
const server = createServer((req, res) => {
  const url = decodeURIComponent(new URL(req.url, 'http://x').pathname);
  let file;
  if (url === '/__render.html') {
    res.writeHead(200, { 'content-type': 'text/html' });
    return res.end(`<!doctype html><html><head><meta charset="utf-8"><style>${fontCss('/__fonts/')}body{margin:0}</style>
      <script src="/__dc-render.js"></script></head><body><div id="stage" style="display:inline-block"></div></body></html>`);
  }
  if (url === '/__dc-render.js') file = join(here, 'dc-render.js');
  else if (url.startsWith('/__fonts/')) file = join(fontsDir, url.slice(9));
  else file = join(source, url);
  if (!file.startsWith(source) && !file.startsWith(here) && !file.startsWith(fontsDir)) {
    res.writeHead(403);
    return res.end();
  }
  if (!existsSync(file)) {
    res.writeHead(404);
    return res.end();
  }
  const type = { '.html': 'text/html', '.js': 'text/javascript', '.json': 'application/json', '.woff2': 'font/woff2' }[extname(file)] || 'application/octet-stream';
  res.writeHead(200, { 'content-type': type });
  res.end(readFileSync(file));
});
await new Promise((r) => server.listen(0, '127.0.0.1', r));
const base = `http://127.0.0.1:${server.address().port}`;

function fontCss(prefix) {
  return `@font-face{font-family:Inter;font-style:normal;font-weight:100 900;font-display:block;src:url(${prefix}inter-latin-wght-normal.woff2) format('woff2');unicode-range:U+0000-00FF,U+0131,U+0152-0153,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+0304,U+0308,U+0329,U+2000-206F,U+20AC,U+2122,U+2191,U+2193,U+2212,U+2215,U+FEFF,U+FFFD}
@font-face{font-family:Inter;font-style:normal;font-weight:100 900;font-display:block;src:url(${prefix}inter-latin-ext-wght-normal.woff2) format('woff2');unicode-range:U+0100-02BA,U+02BD-02C5,U+02C7-02CC,U+02CE-02D7,U+02DD-02FF,U+0304,U+0308,U+0329,U+1D00-1DBF,U+1E00-1E9F,U+1EF2-1EFF,U+2020,U+20A0-20AB,U+20AD-20C0,U+2113,U+2C60-2C7F,U+A720-A7FF}
`;
}

// Drop Google Fonts links (the bundled Inter replaces them) and keep other head content.
const cleanHead = (h) => h.filter((x) => !/fonts\.(googleapis|gstatic)\.com/.test(x));

// ---- 3. Render every board in Chromium.
const { chromium } = loadPlaywright();
const browser = await chromium.launch();
const page = await browser.newPage({ deviceScaleFactor: 2, viewport: { width: 1200, height: 1000 } });
await page.goto(`${base}/__render.html`);
await page.evaluate(() => document.fonts.ready);

mkdirSync(out, { recursive: true });
if (withPng) {
  rmSync(join(out, 'png'), { recursive: true, force: true });
  mkdirSync(join(out, 'png'), { recursive: true });
}

async function renderBoard(b) {
  const result = await page.evaluate(
    async ({ file, hrefMap }) => {
      const r = await window.dcRender(file, {}, { hrefMap });
      const stage = document.getElementById('stage');
      stage.innerHTML = r.html;
      // Head <style> blocks from the artboards only hold resets like body{margin:0}; apply them for the PNG.
      await document.fonts.ready;
      return r;
    },
    { file: '/' + b.file, hrefMap },
  );
  let png = null;
  if (withPng) {
    png = `png/${b.rowN}-${b.file.replace('.dc.html', '')}.png`;
    await page.locator('#stage').screenshot({ path: join(out, png) });
  }
  return { ...result, png };
}

const fontRel = relative(out, fontsDir).split('\\').join('/') + '/';
const pageCss = `${fontCss(fontRel)}
:root{color-scheme:light}
body{margin:0;background:#E9E8E4;font-family:Inter,system-ui,sans-serif;color:#21211F}
header.flow{padding:24px 32px 8px}
header.flow h1{font-size:22px;margin:0 0 4px}
header.flow p{margin:0;font-size:14px}
header.flow a{color:#C2410C}
.row{display:flex;gap:48px;padding:24px 32px 48px;overflow-x:auto;align-items:flex-start}
figure.screen{margin:0;flex:0 0 auto;scroll-margin:24px}
figure.screen figcaption{font-size:13px;font-weight:600;margin:0 0 10px;max-width:390px}
figure.screen .frame{width:390px;height:844px;overflow:hidden;border-radius:4px;box-shadow:0 1px 0 #D6D5D0,0 8px 24px rgba(0,0,0,.08);background:#fff;position:relative}
figure.screen:target .frame{outline:3px solid #FC5200;outline-offset:4px}
`;

function flowPage(title, subtitle, figures, nav) {
  return `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${esc(title)}</title>
<!-- Generated by design/tools/export.mjs from the Claude Design canvas. Static HTML: opens in any browser, no runtime needed. -->
<style>
${pageCss}</style>
</head>
<body>
<header class="flow">
<h1>${esc(title)}</h1>
<p>${subtitle}</p>
${nav ? `<p>${nav}</p>` : ''}
</header>
<div class="row">
${figures.join('\n')}
</div>
</body>
</html>
`;
}

const figure = (id, caption, html) =>
  `<figure class="screen" id="${esc(id)}">
<figcaption>${esc(caption)}</figcaption>
<div class="frame">${html}</div>
</figure>`;

const summary = [];
for (const [ri, r] of rows.entries()) {
  const figs = [];
  const shots = [];
  for (const b of r.boards) {
    b.rowN = r.n;
    const res = await renderBoard(b);
    const extra = cleanHead(res.head).filter((h) => !/^<style>\s*body\s*\{\s*margin:\s*0;?\s*\}\s*<\/style>$/.test(h));
    figs.push(figure(b.file.replace('.dc.html', ''), b.title || b.file, extra.join('') + res.html));
    shots.push({ title: b.title || b.file, png: res.png, id: b.file.replace('.dc.html', '') });
    process.stdout.write('.');
  }
  const prev = rows[ri - 1];
  const next = rows[ri + 1];
  const nav = [
    '<a href="index.html">All flows</a>',
    prev ? `<a href="${prev.file}">← ${esc(prev.title)}</a>` : '',
    next ? `<a href="${next.file}">${esc(next.title)} →</a>` : '',
  ].filter(Boolean).join(' · ');
  writeFileSync(join(out, r.file), flowPage(r.title, `${r.boards.length} screens, left to right. Links inside the screens jump to the next screen.`, figs, nav));
  summary.push({ ...r, shots });
}

// ---- 4. Optional building-blocks page.
if (blocksPage) {
  // Only the building blocks this page actually uses (directly or through other blocks).
  const used = new Set();
  const queue = rows.flatMap((r) => r.boards.map((b) => b.file));
  while (queue.length) {
    const f = queue.pop();
    if (!existsSync(join(source, f))) continue;
    for (const m of readFileSync(join(source, f), 'utf8').matchAll(/<dc-import[^>]*\bname="([^"]+)"/g)) {
      const dep = m[1] + '.dc.html';
      if (!used.has(dep)) {
        used.add(dep);
        queue.push(dep);
      }
    }
  }
  const blocks = Object.entries(canvas.boards)
    .filter(([f, b]) => b.page === blocksPage && used.has(f))
    .sort(([, a], [, b]) => a.y - b.y || a.x - b.x);
  const figs = [];
  for (const [file, b] of blocks) {
    const res = await renderBoard({ file, ...b, rowN: 'blocks' });
    figs.push(figure(file.replace('.dc.html', ''), `${file.replace('.dc.html', '')} · ${b.title || ''}`, res.html));
  }
  writeFileSync(join(out, 'components.html'), flowPage('Building blocks', 'Shared components every screen imports, in their default state.', figs, '<a href="index.html">All flows</a>'));
}

// ---- 5. Index (HTML for browsing, Markdown for GitHub).
const pageName = (canvas.pages || []).find((p) => p.id === pageId)?.name || pageId;
const md = [`# Mockups: ${pageName}`, '', `Exported from the Claude Design canvas page \`${pageId}\` by \`design/tools/export.mjs\`.`, 'Open any `.html` file in a browser (no internet needed). PNGs are previews of the same screens.', ''];
const htmlList = [];
for (const s of summary) {
  md.push(`## ${s.title}`, '', `[Open flow](${s.file})`, '');
  for (const sh of s.shots) md.push(sh.png ? `- [${sh.title}](${sh.png})` : `- ${sh.title}`);
  md.push('');
  htmlList.push(`<li><a href="${s.file}">${esc(s.title)}</a> · ${s.shots.length} screens</li>`);
}
if (blocksPage) {
  md.push('## Building blocks', '', '[Open components](components.html)', '');
  htmlList.push('<li><a href="components.html">Building blocks</a></li>');
}
// Keep approval / status lines written by hand (e.g. "Approved by <name> on 2026-12-14") across re-exports.
const indexPath = join(out, 'index.md');
if (existsSync(indexPath)) {
  const kept = readFileSync(indexPath, 'utf8').split('\n').filter((l) => /^(Approved by|Status:|Open:)/.test(l));
  if (kept.length) md.splice(2, 0, ...kept, '');
}
writeFileSync(indexPath, md.join('\n'));
writeFileSync(join(out, 'index.html'), `<!doctype html><html lang="en"><head><meta charset="utf-8"><title>${esc(pageName)}</title>
<style>${pageCss}main{padding:24px 32px}li{margin:8px 0;font-size:16px}a{color:#C2410C}</style></head>
<body><main><h1>${esc(pageName)}</h1><ol>${htmlList.join('')}</ol></main></body></html>
`);

// ---- 6. Copy the raw canvas source used (boards on these pages + every file they import).
const srcOut = join(out, 'source');
if (resolve(srcOut) !== source) {
  rmSync(srcOut, { recursive: true, force: true });
  mkdirSync(srcOut, { recursive: true });
  const want = new Set(Object.entries(canvas.boards).filter(([, b]) => b.page === pageId).map(([f]) => f));
  const queue = [...want];
  while (queue.length) {
    const f = queue.pop();
    if (!existsSync(join(source, f))) continue;
    for (const m of readFileSync(join(source, f), 'utf8').matchAll(/<dc-import[^>]*\bname="([^"]+)"/g)) {
      const dep = m[1] + '.dc.html';
      if (!want.has(dep)) {
        want.add(dep);
        queue.push(dep);
      }
    }
  }
  for (const f of want) if (existsSync(join(source, f))) copyFileSync(join(source, f), join(srcOut, f));
  const keep = { ...canvas, boards: Object.fromEntries(Object.entries(canvas.boards).filter(([f]) => want.has(f))) };
  keep.pages = (canvas.pages || []).filter((p) => p.id === pageId || p.id === blocksPage);
  keep.notes = Object.fromEntries(Object.entries(canvas.notes || {}).filter(([, n]) => n.page === pageId || n.page === blocksPage));
  keep.order = (canvas.order || []).filter((f) => want.has(f));
  keep.noteOrder = (canvas.noteOrder || []).filter((k) => keep.notes[k]);
  keep.launch = { page: pageId, view: 'canvas' };
  writeFileSync(join(srcOut, 'canvas.json'), JSON.stringify(keep, null, 1) + '\n');
}

await browser.close();
server.close();
console.log(`\nExported ${summary.length} flows, ${summary.reduce((a, s) => a + s.shots.length, 0)} screens to ${relative(process.cwd(), out) || '.'}`);
