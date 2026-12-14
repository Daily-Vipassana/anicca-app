#!/usr/bin/env bash
# Deterministic PR rules. Runs in CI on every PR and locally before opening one.
#
# Usage: scripts/check-pr-rules.sh [base-ref]        (default base: origin/main)
# Labels on the PR (CI passes them in PR_LABELS, comma separated) can waive some rules:
#   no-tests-needed   - main code changed without test changes (only Aman adds labels)
#   no-mockup-needed  - UI changed without design/mockups changes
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
mapfile -t CHANGED < <(git diff --name-only --diff-filter=ACMR "$MERGE_BASE"...HEAD)
mapfile -t TOUCHED < <(git diff --name-only "$MERGE_BASE"...HEAD)

any() { # any <regex> : is there a touched path matching regex?
  printf '%s\n' "${TOUCHED[@]}" | grep -Eq "$1"
}

echo "Checking ${#TOUCHED[@]} changed paths against $BASE"

# 1. Product code changes need test changes.
if any '^app/src/main/' && ! any '^app/src/(test|androidTest)/'; then
  has_label no-tests-needed || err "app/src/main changed but no tests changed. Add tests (or Aman adds label no-tests-needed)."
fi

# 2. UI changes need mockups in the repo.
if any '^app/src/main/.*/ui/'; then
  if ! any '^design/mockups/'; then
    has_label no-mockup-needed || err "UI changed but design/mockups/ did not. Export the feature mockups (feature-mockups skill)."
  fi
  # 3. UI changes need an end-to-end flow or screenshot coverage.
  if ! any '^maestro/flows/' && ! any '^app/src/test/.*/ui/' && ! any '^app/src/test/screenshots/'; then
    err "UI changed but no Maestro flow, UI test or screenshot test changed."
  fi
fi

# 4. Every mockup folder must be complete: index.md, at least one HTML and one PNG.
for dir in $(printf '%s\n' "${TOUCHED[@]}" | grep -E '^design/mockups/[^/]+/' | cut -d/ -f1-3 | sort -u); do
  [[ -d "$dir" ]] || continue
  [[ -f "$dir/index.md" ]] || err "$dir is missing index.md"
  compgen -G "$dir/*.html" >/dev/null || err "$dir has no standalone HTML mockups"
  compgen -G "$dir/png/*.png" >/dev/null || err "$dir has no PNG exports in png/"
done

# 5. No audio or video in the repo (recordings live in the private media repo).
for f in "${CHANGED[@]}"; do
  if [[ "$f" =~ \.(mp3|m4a|wav|aac|ogg|flac|opus|mp4|mov|webm)$ ]]; then
    err "$f: audio/video must not be committed. It belongs in the media repo."
  fi
done

# 6. No large files, except PNG exports of mockups.
for f in "${CHANGED[@]}"; do
  [[ -f "$f" ]] || continue
  size=$(wc -c <"$f")
  if ((size > MAX_BYTES)) && [[ ! "$f" =~ ^design/.*/png/.*\.png$ ]]; then
    err "$f is $((size / 1024)) KB (limit 2 MB)."
  fi
done

# 7. Screenshot baselines change only through the record-screenshots workflow,
#    so every baseline is rendered on the same CI machine.
while read -r sha; do
  [[ -z "$sha" ]] && continue
  if git show --name-only --format= "$sha" | grep -q '^app/src/test/screenshots/'; then
    msg=$(git log -1 --format=%B "$sha")
    if [[ "$msg" != *"[record-screenshots]"* ]]; then
      err "Commit ${sha:0:8} edits screenshot baselines by hand. Run the record-screenshots workflow instead."
    fi
  fi
done < <(git rev-list "$MERGE_BASE"..HEAD)

# 8. Secrets and local files must never be committed.
for f in "${CHANGED[@]}"; do
  if [[ "$f" =~ (^|/)(local\.properties|google-services\.json|.*\.jks|.*\.keystore|\.env)$ ]]; then
    err "$f must not be committed."
  fi
done

if ((fail)); then
  echo "PR rules failed." >&2
  exit 1
fi
echo "✓ PR rules passed"
