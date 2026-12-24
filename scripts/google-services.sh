#!/usr/bin/env bash
# Makes sure app/google-services.json exists before a build.
#
# - A code owner's computer: the real file (downloaded from Firebase) is already there. Nothing happens.
# - CI: the GOOGLE_SERVICES_JSON secret holds the real file. It is written out.
# - Anyone else (or CI without the secret): a placeholder is copied in. The app builds and every
#   test runs, but Google sign-in can't work in that build.
#
# The file is gitignored and must never be committed.
set -euo pipefail
cd "$(dirname "$0")/.."
target=app/google-services.json

if [[ -f "$target" ]]; then
  echo "google-services.json: already present"
elif [[ -n "${GOOGLE_SERVICES_JSON:-}" ]]; then
  printf '%s' "$GOOGLE_SERVICES_JSON" > "$target"
  echo "google-services.json: written from the GOOGLE_SERVICES_JSON secret"
else
  cp config/google-services.placeholder.json "$target"
  echo "google-services.json: placeholder copied (Google sign-in won't work in this build)"
fi

# The iPhone app's Firebase file, iosApp/Anicca/GoogleService-Info.plist. Also gitignored.
# - A code owner's Mac keeps one copy outside every working copy, at ~/.config/anicca/. It is copied in.
# - CI: the GOOGLE_SERVICE_INFO_PLIST secret holds the real file, once an iPhone build runs there.
# - Anyone else: nothing is copied. Only the iPhone app's own build needs it.
ios_target=iosApp/Anicca/GoogleService-Info.plist
ios_copy="$HOME/.config/anicca/GoogleService-Info.plist"
if [[ -f "$ios_target" ]]; then
  echo "GoogleService-Info.plist: already present"
elif [[ -f "$ios_copy" ]]; then
  cp "$ios_copy" "$ios_target"
  echo "GoogleService-Info.plist: copied from ~/.config/anicca/"
elif [[ -n "${GOOGLE_SERVICE_INFO_PLIST:-}" ]]; then
  printf '%s' "$GOOGLE_SERVICE_INFO_PLIST" > "$ios_target"
  echo "GoogleService-Info.plist: written from the GOOGLE_SERVICE_INFO_PLIST secret"
else
  echo "GoogleService-Info.plist: not found (only the iPhone build needs it)"
fi
