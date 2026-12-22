# Testing

## The pyramid

| Layer | What it checks | Tool | Where it lives | Runs |
|---|---|---|---|---|
| 1. Unit | Pure rules in `domain` (time sat, streak, under-10-min, reminders, progress, medals) | JUnit 4 + Truth | `app/src/test/java/…/domain/` | Every PR, seconds |
| 2. Integration | Room DAOs and repositories (cloud store faked), player section logic | Robolectric | `app/src/test/java/…/data/`, `…/player/` | Every PR |
| 3. UI | One screen: what it shows, tap → expected state | Compose UI test (on Robolectric) | `app/src/test/java/…/ui/<screen>/` | Every PR |
| 4. End to end | A full user flow on a real emulator | Maestro | `maestro/flows/<NN>-<flow>.yaml` | Locally on the emulator for now (`scripts/verify.sh --e2e`); back in CI once real flows exist |
| 5. Manual | What emulators can't do reliably | Aman's phone | phone checklist below | After merge |

Also on every PR:
- **Format:** spotless with ktlint. Compose rules run inside Android lint (compose-lint-checks).
- **Android lint:** warnings count as errors.
- **Coverage gate:** Kover, ≥80% lines on `domain` + `data`.
- **Diff rules:** `scripts/check-pr-rules.sh`.
- **Firestore security rules:** `scripts/test-rules.sh` runs `firebase/rules-test/` on the local emulator, when `firestore.rules` changes.

## Rules

- Write the domain test first, then the code.
- **Bug fix:** add a test that fails without the fix.
- Name tests as sentences: `` `paused time does not count toward time sat`() ``.
- Use fake clocks and fake repositories. No `Thread.sleep` and no real network in tests.
- Each screen needs:
  - a UI test for each meaningful state (e.g. empty, ready, paused, after a sitting) checking what it shows
  - at least one UI test for its main action
- How screens look is checked by Aman on the emulator and phone against the mockups. There are no screenshot tests.

## Device matrix

**End-to-end (planned for CI once real flows exist; run locally until then):**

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
| `07-streak-and-progress-home.yaml`, `07-streak-and-progress-progress.yaml` | Streak card → calendar → Progress |
| `08-profile-reminders.yaml` | Profile → reminder on/off → change time → three dots → logout → Cancel, then Confirm |
| `11-edit-a-sitting.yaml` | Card ⋯ → Edit → change duration → Save → same card updated |
| `12-delete-a-sitting.yaml` | Card ⋯ → Delete → Cancel keeps it → Delete removes it |
| `14-delete-your-account.yaml` | Profile → three dots → Delete account → Cancel keeps it → Delete → welcome. Really deletes the emulator's account |
| `17-progress-all-time.yaml` | Add two sessions by hand → Progress → All time totals → streak card → calendar → back → monthly charts |
| `18-progress-week.yaml` | Add two sessions by hand → Progress → Week → back one week |
| `19-progress-month.yaml` | Add two sessions by hand → Progress → Month → calendar → back one month |
| `20-progress-year.yaml` | Add two sessions by hand → Progress → Year → day squares → back one year |
| `21-progress-new-person.yaml` | Progress → Week → add a session by hand → one more under Sessions |

Each flow records a video. CI uploads the videos to the PR.

## Phone checklist (manual, after merge)

Install the release APK from the GitHub Release, then check:

- [ ] The timer keeps going with the screen off for 5+ minutes, and the bowls ring on time
- [ ] The notification's Pause and Resume work
- [ ] Google sign-in works on the phone APK
- [ ] The morning reminder arrives at the set time
- [ ] No reminder arrives if you already sat in that slot
- [ ] The Share sheet opens WhatsApp and Instagram with the image
- [ ] Battery saver on: playback and reminders still work
- [ ] Sign out and back in: sittings come back

Each PR template lists which of these items the change touches.
