#!/usr/bin/env bash
# Runs every fast check in the same order as CI. Run before opening a PR.
# End-to-end Maestro flows need a running emulator: add --e2e to run the flows this branch touches,
# or --e2e-all to run every flow.
set -euo pipefail
cd "$(dirname "$0")/.."

step() { printf '\n==> %s\n' "$1"; }

step "PR rules"
scripts/check-pr-rules.sh "${BASE_REF:-origin/main}"

step "Changelog page script"
scripts/test-append-changelog.sh

step "PR rules script"
scripts/test-check-pr-rules.sh

step "Firebase config"
scripts/google-services.sh

step "Format (spotlessApply, then spotlessCheck)"
./gradlew --quiet spotlessApply spotlessCheck

step "Android lint"
./gradlew --quiet lintDebug

step "Unit, Robolectric and Compose UI tests (app and shared) + coverage gate"
./gradlew --quiet testDebugUnitTest :shared:testAndroidHostTest :app:koverVerifyLogic :app:koverHtmlReportLogic

step "Shared code builds and its tests pass for iPhone"
if xcodebuild -version >/dev/null 2>&1; then ./gradlew --quiet :shared:iosSimulatorArm64Test; else echo "Skipped: needs a Mac with Xcode"; fi

step "Debug APK"
./gradlew --quiet assembleDebug

if [[ "${1:-}" == --e2e* ]]; then
  step "End-to-end flows (needs a running emulator)"
  adb install -r app/build/outputs/apk/debug/app-debug.apk
  # 14-delete-your-account.yaml deletes the signed-in account, so it is left out
  if [[ "$1" == "--e2e-all" ]]; then
    maestro test --exclude-tags=deletes-account maestro/flows
  else
    scripts/e2e-changed.sh
  fi
fi

printf '\n✓ All checks passed. Coverage report: app/build/reports/kover/htmlLogic/index.html\n'
