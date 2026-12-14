#!/usr/bin/env bash
# Installs the debug APK on the running emulator and runs every Maestro flow.
# Videos (startRecording) and screenshots (takeScreenshot) land in build/maestro/.
set -euo pipefail
APK="${1:?usage: ci-e2e.sh path/to/app-debug.apk}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/build/maestro"
mkdir -p "$OUT"

adb wait-for-device
adb install -r "$APK"

cd "$OUT"
maestro test "$ROOT/maestro/flows" \
  --format junit --output "$OUT/report.xml" \
  --test-output-dir "$OUT/debug"
