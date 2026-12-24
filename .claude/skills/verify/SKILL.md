---
name: verify
description: Run every local check this repo's CI runs, and fix failures before opening or updating a PR. Use before any push, PR, or when asked "is it ready" / "run the checks".
---

# Verify before a PR

1. Run `scripts/verify.sh`. It runs, in CI order:
   1. `scripts/check-pr-rules.sh`: diff rules (tests changed, mockups changed, no audio, file sizes)
   2. `./gradlew spotlessCheck`. If this fails, run `./gradlew spotlessApply` and re-run.
   3. `./gradlew lintDebug`. Warnings count as errors.
   4. `./gradlew testDebugUnitTest :shared:testAndroidHostTest`: unit, Robolectric and Compose UI tests, in `app` and `shared`
   5. `./gradlew :app:koverVerifyLogic`: ≥80% lines on `domain` + `data`
   6. `./gradlew assembleDebug`
   7. `./gradlew :shared:compileKotlinIosSimulatorArm64`: the shared code still builds for iPhone
2. If an emulator is running, also run `./gradlew installDebug && scripts/e2e-changed.sh`. It runs only the flows the branch touches, and never 14, which deletes the signed-in account.
3. Fix the cause of each failure. Never:
   - delete, skip or weaken tests
   - add lint suppressions without a comment explaining why
   - lower the coverage bound
4. A change to anything a person sees or does is not ready until it has been tried on the Android emulator and the iPhone simulator, as the `build-feature` skill says in step 7.
5. Report in one line: "All checks pass", or which check fails and why, in plain words. Add what was tried on each phone, and what was not.

Reports:
- lint: `app/build/reports/lint-results-debug.html`
- tests: `app/build/reports/tests/testDebugUnitTest/` and `shared/build/reports/tests/testAndroidHostTest/`
- coverage: `app/build/reports/kover/htmlLogic/`
