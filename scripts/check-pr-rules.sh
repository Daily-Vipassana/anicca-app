#!/usr/bin/env bash
# Deterministic PR rules. Runs in CI on every PR and locally before opening one.
#
# Usage: scripts/check-pr-rules.sh [base-ref]        (default base: origin/main)
# Labels on the PR (CI passes them in PR_LABELS, comma separated) can waive some rules:
#   no-tests-needed   - main code changed without test changes (only Aman adds labels)
set -euo pipefail

BASE="${1:-origin/main}"
LABELS=",${PR_LABELS:-},"
MAX_BYTES=$((2 * 1024 * 1024))
fail=0

err() {
  echo "::error::$1"
  echo "✗ $1" >&2
  fail=1
}
has_label() { [[ "$LABELS" == *",$1,"* ]]; }

MERGE_BASE="$(git merge-base "$BASE" HEAD)"
# Read with while loops, not mapfile: the bash that ships with macOS (3.2) has no mapfile.
CHANGED=()
while IFS= read -r f; do CHANGED+=("$f"); done < <(git diff --name-only --diff-filter=ACMR "$MERGE_BASE"...HEAD)
TOUCHED=()
while IFS= read -r f; do TOUCHED+=("$f"); done < <(git diff --name-only "$MERGE_BASE"...HEAD)

if ((${#TOUCHED[@]} == 0)); then
  echo "No changes against $BASE"
  exit 0
fi

any() { # any <regex> : is there a touched path matching regex?
  printf '%s\n' "${TOUCHED[@]}" | grep -Eq "$1"
}

echo "Checking ${#TOUCHED[@]} changed paths against $BASE"

# Product code: app/src/main/ and shared/src/<platform>Main/. Tests: app/src/test/ and androidTest/,
# shared/src/<platform>Test/ (for example androidHostTest) and the fakes in shared/src/fakes/.
MAIN='^(app/src/main|shared/src/[A-Za-z]+Main)/'
TESTS='^(app/src/(test|androidTest)|shared/src/([A-Za-z]+Test|fakes))/'

# 1. Product code changes need test changes.
if any "$MAIN" && ! any "$TESTS"; then
  has_label no-tests-needed || err "App or shared code changed but no tests changed. Add tests (or Aman adds label no-tests-needed)."
fi

# 2. UI changes need a UI test or an end-to-end flow.
if any '^(app/src/main|shared/src/[A-Za-z]+Main)/.*/ui/'; then
  if ! any '^maestro/flows/' && ! any '^(app/src/test|shared/src/[A-Za-z]+Test)/.*/ui/'; then
    err "UI changed but no Maestro flow or UI test changed."
  fi
fi

# 3. Every mockup folder must be complete: index.md, at least one HTML and one PNG.
for dir in $(printf '%s\n' "${TOUCHED[@]}" | grep -E '^design/mockups/[^/]+/' | cut -d/ -f1-3 | sort -u); do
  [[ -d "$dir" ]] || continue
  [[ -f "$dir/index.md" ]] || err "$dir is missing index.md"
  compgen -G "$dir/*.html" >/dev/null || err "$dir has no standalone HTML mockups"
  compgen -G "$dir/png/*.png" >/dev/null || err "$dir has no PNG exports in png/"
done

# CHANGED can be empty (a PR that only deletes files). ${CHANGED[@]+...} below keeps macOS bash 3.2 from
# calling an empty list unset.

# 4. No audio or video in the repo (recordings are VRI copyright and never committed).
#    Only exception: our own generated singing bowls, app/src/main/res/raw/bowl_*.ogg and iosApp/Sounds/bowl_*.caf.
for f in ${CHANGED[@]+"${CHANGED[@]}"}; do
  [[ "$f" =~ ^app/src/main/res/raw/bowl_[a-z0-9_]+\.ogg$ ]] && continue
  [[ "$f" =~ ^iosApp/Sounds/bowl_[a-z0-9_]+\.caf$ ]] && continue
  if [[ "$f" =~ \.(mp3|m4a|wav|aac|ogg|caf|flac|opus|mp4|mov|webm)$ ]]; then
    err "$f: audio/video must not be committed (only our own bowl_*.ogg and bowl_*.caf sounds are allowed)."
  fi
done

# 5. No large files, except PNG exports of mockups.
for f in ${CHANGED[@]+"${CHANGED[@]}"}; do
  [[ -f "$f" ]] || continue
  size=$(wc -c <"$f")
  if ((size > MAX_BYTES)) && [[ ! "$f" =~ ^design/.*/png/.*\.png$ ]]; then
    err "$f is $((size / 1024)) KB (limit 2 MB)."
  fi
done

# 6. Secrets and local files must never be committed.
for f in ${CHANGED[@]+"${CHANGED[@]}"}; do
  if [[ "$f" =~ (^|/)(local\.properties|google-services\.json|GoogleService-Info\.plist|.*\.jks|.*\.keystore|\.env)$ ]]; then
    err "$f must not be committed."
  fi
done

if ((fail)); then
  echo "PR rules failed." >&2
  exit 1
fi
echo "✓ PR rules passed"
