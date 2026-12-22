// node snap.cjs <mockup folder>: one PNG per figure.screen, 390x844 at 2x, into <folder>/png/NN-<id>.png
const path = require('path');
const fs = require('fs');
const { chromium } = require(require('path').join(__dirname, '../../../tools/node_modules/playwright'));
(async () => {
  const dir = path.resolve(process.argv[2]);
  fs.mkdirSync(path.join(dir, 'png'), { recursive: true });
  const b = await chromium.launch();
  const p = await b.newPage({ deviceScaleFactor: 2, viewport: { width: 1600, height: 1000 } });
  for (const f of fs.readdirSync(dir).filter(f => /^\d\d-.*\.html$/.test(f)).sort()) {
    await p.goto('file://' + path.join(dir, f));
    await p.evaluate(() => document.fonts.ready);
    for (const fig of await p.locator('figure.screen').all()) {
      const id = await fig.getAttribute('id');
      const out = path.join(dir, 'png', `${f.slice(0, 2)}-${id}.png`);
      await fig.locator('.frame').screenshot({ path: out });
      console.log(out);
    }
  }
  await b.close();
})();
