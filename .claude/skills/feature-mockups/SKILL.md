---
name: feature-mockups
description: Design the screens for a new or changed feature BEFORE writing UI code, using the Anicca design system, then store the mockups in the repo (standalone HTML + PNG + index) and get it approved by one of the code owners. Use for any new screen, changed screen, new state, or copy change. Also use when showing screen options to choose between while brainstorming, even before mockups are asked for.
---

# Feature mockups

No UI code before the mockups are approved. This skill takes you from an idea to approved mockups stored in `design/mockups/<feature>/`.

## 0. Read first (every time)

- `design/system/design-system.md`: principles, components, copy rules
- `design/system/tokens.json`: the only colours, sizes and fonts you may use
- `design/mockups/v1/index.html` (or `index.md`): what exists. Reuse the existing components; do not invent new ones.
- `AGENTS.md` §2 (scope) and §9 (design rules)

If the feature isn't in scope (`docs/product.md`), stop and ask one of the code owners.

## 1. List the flows and states before drawing

Write a short list, ask the person you are working with to confirm it if it is not obvious, and design from it:

- **One row per user flow**, named in plain words, e.g. "3 · Short instructions, sat to the end".
- **Every state of every screen:**
  - empty
  - first use
  - normal
  - after the action
  - paused or in progress
  - error or offline (if it can happen)
  - switch on and off
  - long text or big numbers (e.g. "12h 45m", a 52-week streak)
- **Screen titles say what just happened**: "After tapping Save", "Paused".

## 2. Make the mockups

**Always make mockups on a Claude Design canvas** (Design artifact type). Do not write mockup HTML by hand, even though older folders in `design/mockups/` were made that way. Do not copy them.
If the Claude Design tools are missing from your session, stop and tell one of the code owners. Use the hand-written fallback below only after they say yes.
- Put screens on a 390 × 844 artboard each, one row per flow, with a title note above each row (`N · Flow name`).
- Shared parts go in building-block artboards on a separate "blocks" page, imported with `<dc-import>`.
- Link the screens (`<a href="Next.dc.html">`) so the row plays as a prototype.

Fallback (only when one of the code owners says yes to it): write plain HTML in the same shape as `design/mockups/v1/NN-*.html`.
- One `<figure class="screen" id="ScreenName">` per screen, 390 × 844, inline styles, Inter from `design/system/assets/fonts/`.
- Put it directly into `design/mockups/<feature>/`, and make the PNGs with the Playwright snippet in `reference.md`.

Rules while drawing (from the design system):
- Use token values only. One accent `#FC5200`. Ink `#21211F` for all text on light screens; white on black.
- 4 px radius. Flat, no shadows. Tap targets of at least 44 px.
- One obvious next step per screen. Sheets have at most 3 choices.
- Status is an icon, not a word.
- **Copy:**
  - very few words
  - **no full stop on one-liners**
  - units written out
  - never expose internal rules (e.g. the 10-minute rule)
- Reuse the assets in `design/system/assets/` (diya, streak flame, sky, medal, section icons).
- **Draw every new or changed screen twice: light and dark.** Dark uses the `color.night` tokens. Sit and player stay black in both.

## 3. Self-review (before asking for approval)

Go through every screen and fix anything that fails:

- [ ] Only token colours. No grey or low-contrast text.
- [ ] Every screen has a dark version, and nothing on it is hard to read on dark grey.
- [ ] Every one-liner has no full stop. No jargon ("sections", "logic", "WK").
- [ ] The main action is obvious and in thumb reach. Nothing extra on the screen.
- [ ] All states from step 1 are drawn.
- [ ] Each component matches its description in `design-system.md`.
- [ ] Numbers are consistent across screens (the same sitting shows the same time everywhere).

## 4. Export into the repo

```bash
cd design/tools && npm install && npx playwright install chromium   # first time only
node design/tools/export.mjs \
  --source <folder with canvas.json and *.dc.html> \
  --page <page id> --blocks <blocks page id> \
  --out design/mockups/<feature>
```

This writes:
- `NN-<flow>.html` (standalone, works offline)
- `png/NN-<Screen>.png`
- `index.md` and `index.html`
- `components.html`
- `source/`, the raw canvas, so it can be re-opened in Claude Design

To get the canvas folder from a Claude Design artifact, read its `project/` files (`canvas.json` and every `*.dc.html`) and save them in one folder.

Check the export: open `index.html`, look at every PNG, and confirm that the number of screens matches the canvas.

## 5. Get approval

- Show one of the code owners the PNGs (send the images, or the PR link) with one line per flow.
- Change things until they say yes. Re-export after every change, so the repo always matches the canvas.
- When they approve, add a line at the top of `design/mockups/<feature>/index.md`: `Approved by <name> on YYYY-MM-DD`.

## 6. Then build

- Only now write UI code (`build-feature` skill).
- The PR links `design/mockups/<feature>/index.md`.
- Each Maestro flow maps to one mockup row (`maestro/flows/NN-<flow>.yaml`).

## Size limit

Large PNGs are allowed only under `design/**/png/`.

See `reference.md` for the file shapes and a PNG snippet for hand-written HTML.
