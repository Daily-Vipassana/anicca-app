#!/usr/bin/env bash
# Makes sure app/google-services.json exists before a build.
#
# - Aman's laptop: the real file (downloaded from Firebase) is already there. Nothing happens.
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
