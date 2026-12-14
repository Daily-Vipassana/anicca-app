#!/usr/bin/env bash
# Copies the recordings from the private media repo into app/src/main/assets/audio/
# (gitignored). Needs read access to dalmia/strava-for-vipassana-media:
#   - locally: your own git credentials
#   - in CI:   MEDIA_REPO_TOKEN secret (fine-grained token, read-only, that repo only)
# Without access it exits 0 with a warning so builds still work without audio.
set -euo pipefail
cd "$(dirname "$0")/.."

DEST="app/src/main/assets/audio"
REPO="dalmia/strava-for-vipassana-media"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

if [[ -n "${MEDIA_REPO_TOKEN:-}" ]]; then
  URL="https://x-access-token:${MEDIA_REPO_TOKEN}@github.com/${REPO}.git"
else
  URL="https://github.com/${REPO}.git"
fi

if ! git clone --quiet --depth 1 "$URL" "$TMP/media" 2>/dev/null; then
  echo "::warning::Could not fetch $REPO. Building without recordings."
  exit 0
fi

mkdir -p "$DEST"
find "$TMP/media" -type f \( -name '*.mp3' -o -name '*.m4a' -o -name '*.json' \) \
  -not -path '*/.git/*' -exec cp {} "$DEST"/ \;
echo "Copied $(find "$DEST" -type f | wc -l) media files into $DEST"
