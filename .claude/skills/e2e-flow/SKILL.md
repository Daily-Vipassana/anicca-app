---
name: e2e-flow
description: Add or update a Maestro end-to-end flow that runs on an Android emulator and records a video. Use when a user flow (a row on the mockup canvas) is added or changed.
---

# End-to-end flows (Maestro)

- Write one YAML file per mockup flow row: `maestro/flows/<NN>-<flow-name>.yaml`. The list is in `docs/testing.md`.
- Use app ID `com.dalmia.vipassana.debug`. Flows test the debug build.
- Find elements by **visible text** or **content description**, so flows read like the mockups. Add a `testTag`/content description in code only when there's no visible text, e.g. icon buttons.
- Every flow:
  1. Starts clean: `launchApp: { clearState: true }`.
  2. Starts a recording at the top and stops it at the end, so CI uploads the video.
  3. Asserts the outcome the user cares about, not just that it didn't crash.
- Waits: use `extendedWaitUntil` with a timeout. Never fixed sleeps.
- Long recordings in tests:
  - Use the debug-only short test clips, so flows finish in seconds.
  - Never wait for real audio.
- Google sign-in on CI: the debug build has a test sign-in path behind a debug-only flag. Don't automate the real Google account screen.

## Template
```yaml
appId: com.dalmia.vipassana.debug
name: 04 End before 10 minutes
---
- launchApp:
    clearState: true
- startRecording: 04-end-early
- tapOn: "Sit"
- tapOn:
    id: "start"
- tapOn:
    id: "pause"
- tapOn: "Finish"
- assertVisible: "End this sitting?"
- tapOn: "Continue sitting"
- assertVisible: "TIME SAT"
- stopRecording
```

## Run locally
1. Start the emulator in Android Studio.
2. Run `./gradlew installDebug`.
3. Run `maestro test maestro/flows/04-end-early.yaml`. Run all flows with `maestro test maestro/flows`.
4. Watch the recording. Check it matches the mockup flow screen by screen.

CI runs all flows on API 26 (small phone), 34 and 36 (large phone) and uploads the videos to the PR.
