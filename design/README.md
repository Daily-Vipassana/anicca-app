# design/

This folder holds every design decision for Anicca as plain files that live with the code. You can open everything here in a browser without Claude, Figma or internet.

## Layout

```
design/
  system/
    tokens.json          colours, type, spacing, radius (app code mirrors these in ui.theme)
    design-system.md     principles, tokens, components, copy rules
    assets/
      icons/             SVG icons (diya, streak flame, medal, section states, UI icons)
      illustrations/     SVG skies (dawn / dusk, hero and card strip)
      fonts/             Inter (SIL OFL)
  mockups/
    v1/                  approved v1 screens
      index.html         start here: list of flows
      index.md           the same list, readable on GitHub
      NN-<flow>.html     one standalone page per flow (screens left to right, links work)
      components.html    the building blocks the screens use
      png/               one PNG per screen (390 px frame at 2x)
      source/            raw Claude Design canvas files (canvas.json + *.dc.html)
    <feature>/           one folder per later feature, same shape as v1/
  tools/
    export.mjs           exports a canvas page to HTML + PNG + index
    dc-render.js         turns .dc.html templates into static HTML (used by export.mjs)
    package.json
```

## Formats

Each feature folder keeps its mockups in three formats.

| Format | What it's for |
|---|---|
| `NN-<flow>.html` | **Source of truth for review.** Static HTML and CSS, no scripts. Opens offline in any browser, and any person or AI can read or edit it. |
| `png/*.png` | Previews you can view anywhere (GitHub, chat, Figma import, an image viewer). Also what Aman compares the app against on the emulator. |
| `source/` | The original Claude Design canvas, so it can be uploaded to Claude Design and edited there again. |

If Claude Design is ever unavailable, the HTML and PNG files are still complete. To make changes then, edit the HTML directly, or write new mockups as plain HTML in the same shape: one `<figure class="screen">` per screen, 390 × 844.

## Adding mockups for a new feature

Follow the `feature-mockups` skill (`.claude/skills/feature-mockups/SKILL.md`). In short:

1. Design in Claude Design (or plain HTML), using `system/`. Put one row per flow on the canvas and include every state.
2. Download or copy the canvas folder (canvas.json plus the `.dc.html` files).
3. Export it:
   ```bash
   cd design/tools && npm install && npx playwright install chromium   # first time only
   node design/tools/export.mjs --source <canvas folder> --page <page id> --blocks <blocks page id> --out design/mockups/<feature>
   ```
4. Open `design/mockups/<feature>/index.html` and check every screen.
5. Commit the folder in the same PR as the code, or before it. CI blocks a PR that changes `app/src/main/**/ui/**` without a change under `design/mockups/` (override label: `no-mockup-needed`, which only Aman adds).

## Re-exporting v1

```bash
node design/tools/export.mjs --source design/mockups/v1/source --page v2 --blocks blocks --out /tmp/v1-check
```

Note: `--out design/mockups/v1` also works. The exporter leaves `source/` alone when it is the input.
