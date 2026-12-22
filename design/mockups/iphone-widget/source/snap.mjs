import { createRequire } from 'module';
const require = createRequire(process.argv[3] + '/');
const { chromium } = require('playwright');
const file = process.argv[2];
const b = await chromium.launch();
const p = await b.newPage({ deviceScaleFactor: 2 });
await p.goto('file://' + file);
await p.evaluate(() => document.fonts.ready);
for (const fig of await p.locator('figure.screen').all()) {
  const id = await fig.getAttribute('id');
  await fig.locator('.frame').screenshot({ path: file.replace(/[^/]+\.html$/, `png/01-${id}.png`) });
}
await b.close();
