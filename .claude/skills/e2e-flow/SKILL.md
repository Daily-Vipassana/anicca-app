---
name: e2e-flow
description: Add or update a Maestro end-to-end flow that runs on an Android emulator and records a video. Use when a user flow (a row on the mockup canvas) is added or changed.
---

# End-to-end flows (Maestro)

- Write one YAML file per mockup flow row: `maestro/flows/<NN>-<flow-name>.yaml`. The list is in `docs/testing.md`.
- Use app ID `com.dalmia.anicca.debug`. Flows test the debug build.
- Tag the flow with every screen it checks, by the screen's folder name in `shared/src/commonMain/kotlin/com/dalmia/anicca/ui/` (`home`, `add`, `sitting`, ...). `scripts/e2e-changed.sh` uses the tags to run only the flows a branch touches. Tag `home` or `welcome` only when the flow checks something on that screen, not when it just passes through. When you change a flow, check its tags still match.
- Find elements by **visible text** or **content description**, so flows read like the mockups. Add a `testTag`/content description in code only when there's no visible text, e.g. icon buttons.
- Every flow:
  1. Starts clean: `launchApp: { clearState: true }`.
  2. Starts a recording at the top and stops it at the end, so CI uploads the video.
  3. Asserts the outcome the user cares about, not just that it didn't crash.
- Waits: use `extendedWaitUntil` with a timeout. Never fixed sleeps.
- Long recordings in tests:
  - Use the debug-only short test clips, so flows finish in seconds.
  - Never wait for real audio.
- Signing in opens Google's account sheet. Don't automate it: on a local run, tap the account by hand.
- Flows run on an account that already has sittings and has already seen the tips:
  - Make the tips' Skip `optional: true`. Never check a fixed streak number or the empty Home.
  - Find the card the flow added by its when-line (`copyTextFrom`, then `childOf: containsChild`), and delete it at the end.
  - Maestro runs a folder's flows in any order. A flow without `clearState` signs in first when the welcome screen shows.

## Template
```yaml
appId: com.dalmia.anicca.debug
name: 04 End before 10 minutes
tags:
  - sit
  - player
---
- launchApp:
    clearState: true
- startRecording: 04-end-early
- tapOn: "Continue with Google"
- extendedWaitUntil:
    visible: "Progress"
    timeout: 15000
- tapOn:
    text: "Skip"
    optional: true
- tapOn: "Sit"
- tapOn: "START"
- tapOn: "Pause"
- tapOn: "FINISH"
- assertVisible: "End this sitting?"
- tapOn: "Continue sitting"
- assertVisible: "Pause"
- stopRecording
```

## Run locally
1. Start the emulator in Android Studio.
2. Run `./gradlew installDebug`.
3. Run `maestro test maestro/flows/01-sign-in.yaml`. Run the flows your branch touches with `scripts/e2e-changed.sh`. Run all flows except 14, which deletes the signed-in account, with `maestro test --exclude-tags=deletes-account maestro/flows`.
4. Watch the recording. Check it matches the mockup flow screen by screen.

CI does not run the flows yet. Run them locally before a PR that changes a flow.
