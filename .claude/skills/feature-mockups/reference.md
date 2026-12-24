# feature-mockups: reference

## Folder shape (every feature)

```
design/mockups/<feature>/
  index.md            "Approved by <name> on YYYY-MM-DD" + list of flows and PNG links
  index.html          same list, for the browser
  01-<flow>.html      standalone flow page (no scripts, offline)
  02-<flow>.html
  components.html     building blocks used (when exported from a canvas)
  png/01-<Screen>.png one per screen, 780 × 1688 (390 × 844 at 2x)
  source/             canvas.json + *.dc.html (when made in Claude Design)
```

Name the feature folder in kebab-case and after the feature, not a date: `course-history`, `hindi-audio`.

## .dc.html basics (Claude Design canvas)

- One artboard is one `.dc.html` file. Its root `<div>` is `width:390px;height:844px`.
- Template holes: `{{ name }}`, `<sc-if value="{{flag}}">`, `<sc-for list="{{items}}" as="item">`.
- Logic: `class Component extends DCLogic { renderVals() { return {...}; } }`.
- Shared parts: `<dc-import name="SHome" state="ready" sit-href="F2Sit.dc.html"></dc-import>`. Props are kebab-case and become camelCase.
- Rows are laid out in `canvas.json`: same `y` means the same row. Put a `title1` note about 260 px above the row with the text `N · Flow name`.
- `design/tools/dc-render.js` supports exactly this subset. If you use more (state, events), the static export shows the first render only, which is what we want for mockups.

## Hand-written HTML (fallback) → PNG

```js
// node snap.mjs design/mockups/<feature>/01-<flow>.html
import { chromium } from 'playwright';
const file = process.argv[2];
const b = await chromium.launch();
const p = await b.newPage({ deviceScaleFactor: 2 });
await p.goto('file://' + new URL(file, 'file://' + process.cwd() + '/').pathname);
await p.evaluate(() => document.fonts.ready);
for (const fig of await p.locator('figure.screen').all()) {
  const id = await fig.getAttribute('id');
  await fig.locator('.frame').screenshot({ path: file.replace(/[^/]+\.html$/, `png/${file.match(/(\d\d)-/)[1]}-${id}.png`) });
}
await b.close();
```

## Existing building blocks (v1)

| Block | Props | Shows |
|---|---|---|
| `SHome` | `state` empty, ready, afterSkip, afterShort, afterEarly, paused, added · `nav` none, three, four · hrefs | Home: top bar, streak card, cards, bottom bar |
| `SSit` | `instruction` full, short · `sections` avm, vm · hrefs | Sit screen with two switches |
| `SPlayer` | `scene` fullA, fullV, fullM, shortV, shortM, early · `paused` · `sheet` · hrefs | Player, paused, end sheet |
| `SDetail` | `variant` skip, short, early | Sitting screen (sky hero, stats, medal) |
| `SNotify` | `kind` morning, evening, streak | Lock-screen notification |

Their source is in `design/mockups/v1/source/`. Copy them into your canvas and extend them; don't fork new look-alikes.
