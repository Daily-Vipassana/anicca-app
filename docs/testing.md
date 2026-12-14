# Testing

## The pyramid

| Layer | What it checks | Tool | Where it lives | Runs |
|---|---|---|---|---|
| 1. Unit | Pure rules in `domain` (time sat, streak, under-10-min, reminders, progress, medals) | JUnit 4 + Truth | `app/src/test/java/…/domain/` | Every PR, seconds |
| 2. Integration | Room DAOs and repositories, player section logic, sync mapping | Robolectric | `app/src/test/java/…/data/`, `…/player/` | Every PR |
| 3a. UI | One screen: tap → expected state | Compose UI test (on Robolectric) | `app/src/test/java/…/ui/<screen>/` | Every PR |
| 3b. Screenshot | One screen looks exactly like the approved image | Roborazzi | test: `…/ui/<screen>/*ScreenshotTest.kt`; images: `app/src/test/screenshots/` | Every PR |
| 4. End to end | A full user flow on a real emulator | Maestro | `maestro/flows/<NN>-<flow>.yaml` | Every PR (emulator matrix) |
| 5. Manual | What emulators can't do reliably | Aman's phone | phone checklist below | After merge |

Also on every PR:
- **Format:** spotless with ktlint. Compose rules run inside Android lint (compose-lint-checks).
- **Android lint:** warnings count as errors.
- **Coverage gate:** Kover, ≥80% lines on `domain` + `data`.
- **Diff rules:** `scripts/check-pr-rules.sh`.

## Rules

- Write the domain test first, then the code.
- **Bug fix:** add a test that fails without the fix.
- Name tests as sentences: `` `paused time does not count toward time sat`() ``.
- Use fake clocks and fake repositories. No `Thread.sleep` and no real network in tests.
- Each screen needs:
  - a screenshot test for each meaningful state (e.g. empty, ready, paused, after a sitting)
  - at least one UI test for its main action
- Screenshot baselines only change on purpose, using `recordRoborazziDebug` or the `record-screenshots` workflow. The PR must say why.

## Device matrix

**Screenshot tests:** every screen on every config:

| Config | Robolectric qualifiers |
|---|---|
| Small phone | `w360dp-h640dp-xhdpi` |
| Large phone | `w411dp-h914dp-xxhdpi` |
| Large text | large phone + font scale 1.3 |

**End-to-end (CI emulators):**

| Device | API | Why |
|---|---|---|
| Small phone | 26 | Oldest supported Android |
| Pixel-class phone | 34 | Most common |
| Large phone | 36 | Newest Android (notification and alarm permissions) |

## Maestro flows

One file per row on the mockup canvas:

| File | Flow |
|---|---|
| `01-sign-in.yaml` | Welcome → Google sign-in → empty Home |
| `02-full-guided-skip-share.yaml` | Sit → full guided → skip ahead → finish → share |
| `03-short-sat-to-end.yaml` | Brief instructions, Vipassana + Metta → sit to the end → medal |
| `04-end-early.yaml` | End before 10 min → sheet → Continue / Save / Delete |
| `05-pause-resume.yaml` | Pause → leave → Resume from Home |
| `06-add-by-hand.yaml` | + → date/time/duration → card appears |
| `07-streak-progress.yaml` | Streak card → calendar → Progress |
| `08-profile-reminders.yaml` | Profile → reminder on/off → change time → log out |

Each flow records a video. CI uploads the videos to the PR.

## Phone checklist (manual, after merge)

Install the release APK from the GitHub Release, then check:

- [ ] The recording keeps playing with the screen off for 5+ minutes
- [ ] Lock-screen controls pause and resume
- [ ] Headphone button pauses and resumes
- [ ] A phone call pauses playback; it resumes after
- [ ] The morning reminder arrives at the set time
- [ ] No reminder arrives if you already sat in that slot
- [ ] The Share sheet opens WhatsApp and Instagram with the image
- [ ] Battery saver on: playback and reminders still work
- [ ] Sign out and back in: sittings come back

Each PR template lists which of these items the change touches.
