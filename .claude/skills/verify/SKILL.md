---
name: verify
description: Run every local check this repo's CI runs, and fix failures before opening or updating a PR. Use before any push, PR, or when asked "is it ready" / "run the checks".
---

# Verify before a PR

1. Run `scripts/verify.sh`. It runs, in CI order:
   1. `scripts/check-pr-rules.sh`: diff rules (tests changed, mockups changed, no audio, file sizes)
   2. `./gradlew spotlessCheck`. If this fails, run `./gradlew spotlessApply` and re-run.
   3. `./gradlew lintDebug`. Warnings count as errors.
   4. `./gradlew testDebugUnitTest`: unit, Robolectric and Compose UI tests
   5. `./gradlew koverVerifyDebug`: ≥80% lines on `domain` + `data`
   6. `./gradlew verifyRoborazziDebug`: screenshots match the baselines
   7. `./gradlew assembleDebug`
2. If an emulator is running, also run `./gradlew installDebug && maestro test maestro/flows`.
3. Fix the cause of each failure. Never:
   - delete, skip or weaken tests
   - add lint suppressions without a comment explaining why
   - lower the coverage bound
   - re-record screenshots to hide an unintended change
4. If a screenshot difference is intended:
   - run `./gradlew recordRoborazziDebug`
   - look at the new PNGs
   - say why they changed in the PR
5. Report in one line: "All checks pass", or which check fails and why, in plain words.

Reports:
- lint: `app/build/reports/lint-results-debug.html`
- tests: `app/build/reports/tests/testDebugUnitTest/`
- coverage: `app/build/reports/kover/htmlDebug/`
- screenshot diffs: `app/build/outputs/roborazzi/`
