# Testing

## The pyramid

| Layer | What it checks | Tool | Where it lives | Runs |
|---|---|---|---|---|
| 1. Unit | Pure rules in `domain` (time sat, streak, under-10-min, reminders, progress, medals) | JUnit 4 + Truth | `shared/src/androidHostTest/kotlin/…/domain/` | Every PR, seconds |
| 2. Integration | DataStore and repositories (cloud store faked), player section logic | JUnit 4, and Robolectric for the Android-only parts | `shared/src/androidHostTest/kotlin/…/data/` and `…/player/`; the Android-only parts in `app/src/test/java/…/data/`, `…/player/` | Every PR |
| 3. UI | One screen: what it shows, tap → expected state | Compose UI test (on Robolectric) | `app/src/test/java/…/ui/<screen>/` (the screens themselves are in `shared/src/commonMain/kotlin/…/ui/`) | Every PR |
| 4. End to end | A full user flow on a real emulator | Maestro | `maestro/flows/<NN>-<flow>.yaml` | Locally on the emulator for now (`scripts/verify.sh --e2e`); back in CI once real flows exist |
| 5. Manual | What emulators can't do reliably | Your own phone | phone checklist below | Before you ask for a review |

Also on every PR:
- **Format:** spotless with ktlint. Compose rules run inside Android lint (compose-lint-checks).
- **Android lint:** warnings count as errors.
- **Coverage gate:** Kover, ≥80% lines on `domain` + `data`, in both `app` and `shared` (`./gradlew :app:koverVerifyLogic`).
- **iPhone build:** `./gradlew :shared:compileKotlinIosSimulatorArm64` checks the shared code still builds for iPhone (in `scripts/verify.sh`; needs a Mac).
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
- How screens look is checked by the contributor on the emulator and a phone, against the mockups. There are no screenshot tests.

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
| `00-smoke.yaml` | The app opens on the welcome screen |
| `01-sign-in.yaml` | Welcome → Google sign-in → Home |
| `02-sitting-and-share.yaml` | Sit → START → FINISH → save → note screen: default name, write a note → Save → sitting screen shows the note → share → Done → the card on Home → ⋯ offers Edit and Delete |
| `02-timed-anapana-on.yaml` | Sit with Start with Anapana on → skip to Vipassana → end without saving |
| `03-timed-anapana-off.yaml` | Sit with Start with Anapana off → Vipassana and Metta only → skip to Metta → end without saving |
| `06-add-a-sitting-by-hand.yaml` | + → default name → change duration and date → type a name and a note → ✕ asks Discard your changes? → Cancel → Save → sitting screen → Done → the card on Home shows the name and note |
| `07-streak-and-progress-home.yaml` | Streak card → calendar → back; a short sitting → note screen → Save → a streak of at least 1 week |
| `07-streak-and-progress-progress.yaml` | Home → Progress → Home |
| `08-profile-reminders-and-log-out.yaml` | Profile → reminder on/off → change time → three dots show Contribute → logout → Cancel, then Confirm |
| `11-edit-a-sitting.yaml` | Card ⋯ → Edit → default name → change duration, name and note → Save → same card updated |
| `12-delete-a-sitting.yaml` | Card ⋯ → Delete → Cancel keeps it → Delete removes it |
| `13-share-from-home.yaml` | Share under a card → the share screen → Close → Home |
| `14-delete-your-account.yaml` | Profile → three dots → Delete account → Cancel keeps it → Delete → welcome. Really deletes the signed-in account |
| `15-nav-tips.yaml` | First time on Home: three tips → Next → Next → Done. On an account that has seen them, checks they stay hidden |
| `16-open-a-session-from-home.yaml` | Tap a card → its sitting screen → Edit opens the edit form → back → Done → Home |
| `16-pick-a-theme.yaml` | Profile → Theme → Dark, kept after a restart → back to Device |
| `17-progress-all-time.yaml` | Add two sessions by hand → Progress → All time totals → streak card → calendar → back → monthly charts → delete both |
| `18-progress-week.yaml` | Add two sessions by hand → Progress → Week → back one week → delete both |
| `19-progress-month.yaml` | Add two sessions by hand → Progress → Month → calendar → back one month → delete both |
| `20-progress-year.yaml` | Add two sessions by hand → Progress → Year → day squares → back one year → delete both |
| `21-progress-new-person.yaml` | Progress → Week → add a session by hand → one more under Sessions → delete it |
| `22-language.yaml` | Sign in → pick Hindi → Profile shows हिन्दी → change back to English from the Language sheet |
| `23-session-length.yaml` | Sit → Vipassana set to 40 min → START → the player counts to 40:00 → end without saving |
| `24-edit-a-session-tracked-in-app.yaml` | A timed session → card ⋯ → Edit → only the name and note → Save → the card shows them → delete it |

Each flow records a video.

### Which flows a branch runs

Each flow has tags naming the screens it checks, one per folder in `shared/src/commonMain/kotlin/com/dalmia/anicca/ui/` (`home`, `add`, `sitting`, `sit`, `player`, `progress`, `calendar`, `profile`, `share`, `welcome`, `note`). `scripts/e2e-changed.sh` looks at the files the branch changed:
- A screen's folder, or its tests in `app/src/test/java/com/dalmia/anicca/ui/`: the flows tagged with that screen.
- Code every screen uses: every flow. That is `ui/common`, `ui/nav`, `ui/theme`, `ui/achievements`, the rest of `shared/src/commonMain` (data, domain, player, the words and pictures), `shared/src/androidMain`, `app/src/main` and the Gradle files.
- A flow file: that flow.
- Anything else, such as docs, design or the iPhone app: no flow.

It never runs 14. A new screen needs its tag on the flows that check it, or a change to it runs no flow: the script warns when that happens.

### Running them on the emulator

1. Add a Google account in the emulator's Settings, and install the debug app.
2. Run the flows your branch touches:
   ```bash
   scripts/e2e-changed.sh
   ```
   It prints the flows it picked, then runs them. `scripts/e2e-changed.sh --list` only prints them. `scripts/verify.sh --e2e` runs the same.
   To run every flow except 14, run `maestro test --exclude-tags=deletes-account maestro/flows`, or `scripts/verify.sh --e2e-all`.
   Run 14 only with an account you do not need: it deletes the account and all its sittings.
3. Each flow that signs in opens Google's account sheet. The flows do not tap it: tap the account by hand when it shows.

The flows work on an account that already has sittings and has already seen the tips:
- They check the streak as a pattern ("at least 1 week"), not a fixed number.
- They find the card they added by its when-line, and delete it at the end, so the account ends as it started.
  A flow that fails half way leaves its card behind. Delete it by hand: a card with the same when-line makes later flows fail.
- Maestro runs a folder's flows in any order, so each flow signs in on its own when it needs to.

## Phone checklist (manual, on your phone)

Plug in your phone, pick it next to Run in Android Studio, and press Run. Then check the items your change touches:

- [ ] The timer keeps going with the screen off for 5+ minutes, and the bell sounds ring on time
- [ ] The notification's Pause and Resume work
- [ ] Google sign-in works on the phone APK
- [ ] The morning reminder arrives at the set time
- [ ] No reminder arrives if you already sat in that slot
- [ ] The Share sheet opens WhatsApp and Instagram with the image
- [ ] Battery saver on: playback and reminders still work
- [ ] Sign out and back in: sittings come back

Each PR template lists which of these items the change touches.
