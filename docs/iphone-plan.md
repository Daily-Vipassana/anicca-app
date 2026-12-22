# Plan: the iPhone app

One Kotlin code base builds both apps. The screens, rules and saved data are written once. The parts that talk to the phone directly get an iPhone version.

## Decisions so far

| Question | Decision |
|---|---|
| How to build it | Share most code (Compose Multiplatform) |
| Sign in with Apple | On iPhone and Android |
| Home screen widget | In the first iPhone version |
| Bowl sounds with the screen locked | A silent sound plays for the whole sitting, so the app keeps running and the bowls play on time |
| Firebase | The same project for both apps, so one account works on both phones |
| Testing | iPhone simulator only for now |

Decided without asking, because each has one clear answer:

- **iPhone only, not iPad.** iPads can still run the iPhone app.
- **Every language keeps its own month and day names.** The app has 33 languages. Month names, day names and numbers show in the language the person picked, on both phones.
- **First release is TestFlight** (Apple's test app), not the App Store.
- **The widget on iPhone is the medium size** (4 × 2). iPhone has no 4 × 1 widget. The mockup comes before the code.
- **Reminders use the rules from "one phone at a time".** A session saved on another phone does not stop this phone's reminder until the app is opened.

## What you need to do

1. **Get an Apple Developer account** ($99 a year) at developer.apple.com. Apple can take a few days to approve it. It is needed from change 7 onwards.
2. **Borrow an iPhone for change 8.** The simulator can lock its screen, but only a real phone proves the bowls play through a full locked sitting. TestFlight also needs a real iPhone to install on.
3. **Approve mockups** for: the Sign in with Apple button (change 7) and the iPhone widget (change 11).

## The changes, in order

Each one is its own pull request. Android must look and behave exactly the same after changes 1 to 5. You check that on the emulator as usual.

### Before the move: fix and remove

**1. Save a paused sitting, so closing the app does not lose it.** (Android bug today)
- Pausing a sitting saves it on the phone. Home shows the existing "paused sitting" card with Resume and Delete. Resume opens the player where it stopped.
- The paused sitting is stored in the settings store the app already has, not in the database. The database library and its build tool are removed, with the unused sittings table.
- Edge cases:
  - Finishing, deleting or saving the sitting clears the paused copy.
  - Starting a new sitting while one is paused: the Home card already handles this. The new one replaces the old.
  - Deleting your account clears it, as today.
- Tests: a test that fails today (pause, restart the app, the sitting is still there), plus Maestro flow for pause → close → resume.

**2. Remove unused code and repeated code.**
- Delete the stand-in screen nothing opens and two icons nothing shows.
- One clock-time format instead of three copies.
- The settings names written once, not twice.
- The "asked for notifications once" flag moves into the settings store.
- No change anyone can see.

### The move

**3. Dates and times work on both phones.** The app's date code only exists on Android today. It moves to a date library that works on both. This touches 35 files but changes nothing anyone can see. The existing tests prove it. Month and day names in each language stay with Android's own formatting for now; change 5 gives that formatting an iPhone version.

**4. Text, icons and the font work on both phones.** The 195 pieces of text, 56 pictures and the Inter font move to a place both apps read from. Nothing anyone can see changes.

**5. Split the code into a shared part and an Android part.**
- The shared part holds the screens, the rules, the saved data and the sign-in to Firebase.
- Firebase moves to a library that works from shared code (GitLive's Firebase library). It covers every Firebase call the app makes today.
- Photo loading switches to a version that works on iPhone.
- The checks that guard every pull request (`scripts/check-pr-rules.sh`, `scripts/verify.sh`, CI, the colour test) are updated to the new folders, so they keep catching problems.
- `AGENTS.md`, `docs/` and the skills are updated to the new folders.
- If this turns out too big for one pull request, it is split: the rules and data first, then the screens.

### The iPhone app

**6. The iPhone app opens and shows the screens.**
- An Xcode project that shows the shared screens.
- Google sign-in on iPhone.
- The Firebase file for iPhone is handled like the Android one: never committed, filled in from a secret in CI.
- Every screen gets a visible back or close button, because iPhone has no back button. Screens missing one get a mockup first.
- CI builds the iPhone app on a Mac runner.

**7. Sign in with Apple, on both phones.**
- Welcome screen gets an Apple button under the Google button (mockup first, light and dark).
- Apple gives your name only the first time you sign in, and never a photo. The app saves the name the first time and shows your initial in place of a photo.
- Deleting an account signed in with Apple also cancels the app's access with Apple. Apple requires this.
- Needs the Apple Developer account and a one-time setup in the Firebase console. I give you the exact clicks.

**8. Sittings on iPhone: timer, bowls, lock screen.**
- The bowl sounds are converted to a format iPhone can play (iPhone cannot play the Android files).
- A silent sound plays for the whole sitting, so iPhone does not freeze the app.
- The lock screen shows the sitting with a pause button, like a song does.
- A phone call pauses the sitting. It stays paused after the call, so you choose when to go on.
- If iPhone ever stops the app anyway, the time sat is still right: the timer works from the clock, not from counting seconds.

**9. Reminders on iPhone.**
- iPhone cannot run the app's code when a reminder goes off, so the app books the next 7 days of reminders ahead of time.
- It books them again after each sitting, when the app opens and when you change a reminder. That is how "you already sat this morning" still stays quiet, and how Sunday's "Keep your N week streak" gets the right number.

**10. Sharing on iPhone.** The share image opens the iPhone share sheet. Saving goes to Photos, which asks permission the first time.

**11. Home screen widget on iPhone.**
- Apple only allows widgets written in Swift, so this one part is written separately.
- The app hands the widget this week's sittings and the streak each time they change. The widget redraws itself at midnight.
- Follows the app's light or dark choice.

**12. First TestFlight release.**
- App icon, launch screen, App Store privacy answers (no tracking).
- The store text stays high level, as on Android.
- A release step for iPhone next to the Android one.

## What is not in this plan

- iPad layouts.
- A widget on the lock screen.
- The App Store release itself, after TestFlight.

## Weak spots, and what handles each

| Weak spot | What handles it |
|---|---|
| Change 5 is large and could break Android in ways tests miss | Every Maestro flow runs on the emulator before it merges, and you test the APK as usual |
| The shared-code libraries may not support the newest Kotlin on day one | Change 5 starts with a small build that checks the exact versions, before any code moves |
| Apple may question the silent sound | It is a meditation timer that plays bowls for the whole sitting, which is the case Apple allows. Many meditation timers do the same |
| No iPhone to test on | The simulator covers most of it. Change 8 waits for a borrowed phone before it is called done |
| Sign-in cannot be fully automated in end-to-end tests on iPhone | Change 6 checks what Maestro can do on the simulator. What it cannot do goes on your by-hand checklist |
