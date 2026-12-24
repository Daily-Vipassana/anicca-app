# AGENTS.md

Rules for any AI agent (Claude, Codex, Cursor, …) or person working in this repo.
Read this first. Details live in `docs/`.

## 1. What this is

Anicca is an Android app that helps old students keep up their daily practice.
Name: **Anicca** (impermanence). Code owners: listed in `.github/CODEOWNERS`.

- **Android only.** iPhone is on the roadmap, not in v1.
- **v1 = personal tracking only.** No social features. Full scope in `docs/product.md`.
- **Unofficial.** Not affiliated with Dhamma.org or the Vipassana Research Institute (VRI).

## 2. v1 scope (short)

- **Sit:** a silent timed sitting. Minus and plus set each part's minutes (5 to 180, steps of 5; 10 · 45 · 10 until changed), remembered on the phone and the account. One switch, "Start with Anapana": off leaves out the Anapana part. A bell sound at the start and end, a soft bell sound at each change.
- **Player:** section list, "Skip to {next}", pause/resume. Time sat counts only the time actually played; skipped parts don't count.
- **Ending before 10 minutes:** a sheet titled "End this sitting?" with Save / Continue / Delete. Never mention the 10-minute rule in the UI.
- **Home:** sitting cards and a weekly streak (Strava rule: any sitting in a week keeps the streak). There are no goals.
- **Other features:** + to add a sitting by hand; Progress screen; streak calendar (view only).
- **Account and profile:** Google sign-in; profile with photo, name, email, log out, morning/evening reminders (on/off + time), and delete account.
- **Sharing:** a share image via the Android Sharesheet.
- **Home screen widget:** the weekly streak and this week's days, 4 × 1, follows the app theme.
- **Not in v1:** guided recordings, backup/restore, courses, social, finder.

## 3. Architecture

Native Kotlin + Compose Multiplatform (Jetpack Compose on Android). AGP 9 with built-in Kotlin. Package `com.dalmia.anicca`. Two modules:

- `shared`: Kotlin Multiplatform code for both the Android and the iPhone app, in `shared/src/commonMain/`: the screens in `ui` with their text and pictures in `composeResources/`, `domain`, the timed sitting rules in `player`, and the Firestore and DataStore code in `data`. What each phone does its own way (dates, the share sheet, asking for notifications) is in `androidMain/` and `iosMain/`. The rules' tests are in `shared/src/androidHostTest/`; the screens' tests are in `app/src/test/`.
- `app`: the Android app. `MainActivity`, the Android parts of `data` (Google sign-in, analytics, account deletion steps), the player service and bell sounds, reminders and the widget, with the text they show in `app/src/main/res/`.

| Package | What goes there | Rules |
|---|---|---|
| `domain` | Pure Kotlin rules: time sat, streak, under-10-min, reminder logic | No Android imports. 100% unit-testable |
| `data` | Firestore (sittings, settings), DataStore (the phone's copy of settings), repositories | The cloud is the main copy of sittings and settings; the phone's copies cover no network |
| `player` | The timed sitting: its rules (`shared`), plus a foreground service, the bell sounds and the notification (`app`) | Keeps time with the screen off |
| `ui` | Compose screens (`shared`) | No business rules here; call `domain` |
| `ui.theme` | Colours, type, spacing tokens | Must match `design/system/tokens.json` |

More in `docs/architecture.md`.

## 4. Audio (important)

- The app has **no recordings**. Goenka-ji's recordings are VRI copyright and their terms don't allow copying or sharing them, so they stay out of the app unless VRI gives written permission.
- The only sounds are our own generated bell sounds in `app/src/main/res/raw/` and their iPhone copies in `iosApp/Sounds/` (both made by `design/tools/sounds/`).
- **Never commit recordings** to this repo.

## 5. Commands

| Command | Does |
|---|---|
| `scripts/verify.sh` | Runs every fast check below in CI order. **Run before every PR.** |
| `./gradlew spotlessApply` / `spotlessCheck` | Format / check (ktlint). Compose rules run inside `lintDebug` |
| `./gradlew lintDebug` | Android lint, warnings are errors |
| `./gradlew testDebugUnitTest :shared:testAndroidHostTest` | Unit, Robolectric and Compose UI tests (`app`), and the tests of the shared code (`shared`) |
| `./gradlew :shared:compileKotlinIosSimulatorArm64` | Checks the shared code builds for iPhone (needs a Mac) |
| `./gradlew :app:koverVerifyLogic` | Coverage gate: ≥80% lines on `domain` + `data` |
| `./gradlew :app:koverHtmlReportLogic` | Coverage report (`app/build/reports/kover/htmlLogic/`) |
| `./gradlew assembleDebug` | Build the debug APK (installs next to the real app) |
| `scripts/e2e-changed.sh` | End-to-end flows on a running emulator, only the ones this branch touches (`--list` prints them). Never runs 14 |
| `maestro test --exclude-tags=deletes-account maestro/flows` | Every end-to-end flow, except 14, which deletes the signed-in account |
| `scripts/check-pr-rules.sh` | Diff rules (see §8) |
| `uv run scripts/translations.py export [--ids a,b]` / `import <file>` | Writes every language's text to an Excel file for native speakers to check, and puts their corrections back into the language folders |
| `scripts/test-rules.sh` | Firestore security rules tests on the local emulator. Run when `firestore.rules` changes |
| `git config core.hooksPath scripts/hooks` | Turns on the check that runs before each commit (needs gitleaks) |

## 6. Definition of done (every PR)

- [ ] Mockups for any UI change are in `design/mockups/<feature>/`, in light and dark, and one of the code owners approved them
- [ ] Every changed behaviour has a test (domain rules get unit tests first)
- [ ] Compose UI tests cover what each new or changed screen shows and does
- [ ] A Maestro flow covers each new or changed user flow (one file per mockup flow row)
- [ ] `scripts/verify.sh` passes locally
- [ ] The agent tried the change itself on the Android emulator and the iPhone simulator, through every mockup row, before opening the PR (`build-feature` skill, step 7). It asked the person only to sign in
- [ ] PR template filled in, including the phone checklist items this change touches
- [ ] CI is green and Claude review has no open blocking comments

## 7. Testing rules

- Follow the pyramid: many unit tests, fewer UI tests, a few end-to-end flows. See `docs/testing.md`.
- **Fixing a bug?** First write a test that fails because of the bug, then fix it.
- Logic is tested in `domain`, not through the UI.
- Use test names that read as sentences, e.g. `skipped section does not count toward time sat`.
- Never delete or weaken a test just to make CI pass. If a test is wrong, explain why in the PR.
- How screens look is checked by the contributor on the emulator and a phone, against the mockups. No screenshot tests.

## 8. Rules CI enforces (`scripts/check-pr-rules.sh`)

| If you change | You must also change | Override label |
|---|---|---|
| `app/src/main/**` or `shared/src/*Main/**` | tests in `app/src/test/**` or `shared/src/*Test/**` | `no-tests-needed` |
| `app/src/main/**/ui/**` or `shared/src/*Main/**/ui/**` | `maestro/flows/**` or UI tests | — |

These are also blocked:
- A PR whose description links no issue with `Fixes #<number>`.
- Passwords, keys and tokens in the PR's commits (gitleaks).
- Audio/media files anywhere, except our own generated bell sounds `app/src/main/res/raw/bowl_*.ogg` and `iosApp/Sounds/bowl_*.caf`. Recordings are never committed.
- Any file over 2 MB, except PNGs under `design/**/png/`.

Only the code owners add override labels.

## 9. Design rules

- Source of truth:
  - `design/system/` (`tokens.json`, `design-system.md`, assets)
  - `design/mockups/<feature>/` (standalone HTML + `png/` + `index.md`)
- **Mockups first.** Any screen you show for review goes through the `feature-mockups` skill in Claude Design. That includes rough options while you are still deciding. Never draw a quick sketch in chat. No UI code until one of the code owners approves the mockups.
- **Style:** Strava-like and flat.
  - One orange accent `#FC5200`, ink `#21211F`, hairlines `#E0E0DE`, light background `#F2F1EE`.
  - Sit and player screens are black.
  - 4px corner radius.
- **Dark theme:** every screen has a light and a dark version. Any new or changed screen ships both.
  - Mockups show each new or changed screen in light and dark.
  - Code uses only the theme colours in `ui.theme` (`AppColors.Ink`, `Surface`, …), which change with the theme. A colour that must stay the same in both themes needs a reason: end the line with `// same in both themes: <reason>`.
  - Two tests enforce this in CI: `FixedColoursTest` fails on a colour typed into a screen, and `ContrastTest` fails when text is hard to read in either theme.
  - A new picture with dark grey parts gets a `_night` copy (`design/tools/svg2vector.py` writes it).
  - The contributor checks the change on the emulator in both themes (Profile → Theme).
- **Copy:**
  - Very few words.
  - No full stop on one-liners.
  - Never expose internal rules (e.g. the 10-minute rule).
  - Write numbers out with units ("6 weeks", not "6 WK").
  - Disclaimer only on the welcome screen.
- **Contrast:** high everywhere. No low-contrast gray text. On dark backgrounds, use white or `#D6D5D0`.
- **Status:** shown with icons, not words (e.g. a green tick for a finished section).
- **Code:** colours, sizes and spacing come from `ui.theme` only. No hard-coded hex values in screens.

## 9a. Translations

- Every word a person sees goes in `values/strings_*.xml`, and in every `values-*` language folder, in the same PR. The screens' words are in `shared/src/commonMain/composeResources/`; words only a notification or the widget shows are in `app/src/main/res/`. A word shown in both places goes in both.
- No English text typed into Kotlin. `HardcodedTextTest` fails on it.
- Dates, times and numbers use the phone's language. Never `Locale.ENGLISH` or `Locale.US`.
- The PR description lists every new or changed string id. One of the code owners exports just those with `uv run scripts/translations.py export --ids <ids>` and sends them to native speakers to check.

## 10. Git and PR rules

- Branch from `main`: `feat/<slice>`, `fix/<thing>`, `chore/<thing>`.
- **Never push to `main`. Never merge.** Only the code owners merge, after testing on the emulator.
- Keep PRs small: one slice or one fix each.
- Write commits in the imperative, e.g. `Add weekly streak rule`.
- Fill in `.github/PULL_REQUEST_TEMPLATE.md` fully. Link the mockups.
- **Link every issue the PR solves.** Before opening a PR, search the open issues (`gh issue list --state open --search "<keywords>"`) for every issue it solves, and put `Fixes #<number>` for each one in the PR description. If none exists, first create one with the `write-issue` skill, then link it. Every PR needs at least one: the PR rules check fails without it.
- Write issues with the `write-issue` skill and `.github/ISSUE_TEMPLATE/issue.md`: a clear title and a short description a new contributor can act on. No "Generated by" footers.
- Every PR gets a Claude review. PRs from forks get it after one of the code owners adds the `review` label. Fix or answer every comment.
- Every merged PR gets one line on the website's changelog page (https://dailyvipassana.org/changelog), written by Claude from the PR title and description (`.github/workflows/changelog.yml`, rules in `.github/changelog-rules.md`).
- Never use `--no-verify` and never force-push to shared branches.

## 11. Working with the person you are helping

- Use simple, PM-level language. Short answers. No jargon unless asked.
- **Ask the code owners on the issue before:**
  - big or hard-to-undo decisions (new library, schema change, scope change)
  - anything that costs money or publishes something
- When CI fails on a PR, explain the failure in plain words. Ask before making large fixes.
- Don't add features outside the agreed scope. Put new ideas on the roadmap instead.

## 12. Don'ts

- Don't commit audio, secrets, keystores, `google-services.json`, `GoogleService-Info.plist` or `local.properties`.
- Don't add network calls other than Firebase Auth/Firestore without asking.
- Don't add analytics or tracking SDKs. Firebase Crashlytics (crash reports) and Google Analytics for Firebase (usage counts) are the only exceptions.
- Don't show the unofficial disclaimer anywhere except the welcome screen.
- Don't add dependencies without a reason in the PR description.
- Don't skip, disable or `@Ignore` tests without an issue link.

## 13. Map

```
shared/                  code for both the Android and the iPhone app (Kotlin Multiplatform)
  src/commonMain/kotlin/… ui/ ui/theme/ (screens), domain/ data/ player/ (rules and storage)
  src/commonMain/composeResources/  the screens' text (values*/) and pictures (drawable/)
  src/androidMain/, src/iosMain/    what each phone does its own way; the Inter font in androidMain/res/font/
  src/androidHostTest/…  unit tests of the rules and storage
  src/fakes/…            fakes used by the tests of both modules
app/                     Android app
  src/main/java/…        MainActivity, Android-only data/ player/ reminders/ widget/
  src/main/res/          the text and pictures of notifications, the widget and the launcher icon
  src/test/java/…        Robolectric and Compose UI tests, the screens' too
design/system/           design system (tokens, rules, assets)
design/mockups/<feature> approved mockups (HTML + PNG + index)
maestro/flows/           end-to-end flows, one per mockup flow row
scripts/                 verify.sh, check-pr-rules.sh, google-services.sh, test-rules.sh, translations.py, hooks/pre-commit
firestore.rules          who may read and write what in Firestore (tests in firebase/rules-test/)
docs/                    product, architecture, testing, setup, firebase-setup, environment
CONTRIBUTING.md          how to contribute, for people new to the repo
.claude/                 Claude Code skills, hooks, settings
.github/                 workflows, PR template, CODEOWNERS
```
