#!/usr/bin/env bash
# Checks the linked issue rule and the --staged file rules of scripts/check-pr-rules.sh in a throwaway git repo.
set -euo pipefail
RULES="$(cd "$(dirname "$0")" && pwd)/check-pr-rules.sh"
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
cd "$T"
git init -q && git -c user.name=t -c user.email=t@t commit -q --allow-empty -m first
fail() { echo "FAIL: $1"; exit 1; }
passes() { "$RULES" "$@" >/dev/null 2>&1; }

for body in 'Fixes #130' 'closes: #7' 'RESOLVED https://github.com/x/y/issues/9' $'## What\nThis fix resolves #12.'; do
  PR_BODY="$body" passes HEAD || fail "the description '$body' links an issue"
done
for body in '' 'No issue' 'Fixes the timer' 'prefixes #130' $'<!-- e.g. Fixes #130 -->\nNo issue'; do
  if PR_BODY="$body" passes HEAD; then fail "the description '$body' has no linked issue"; fi
done
PR_BODY='' PR_AUTHOR='dependabot[bot]' passes HEAD || fail "a dependabot PR needs no linked issue"
passes HEAD || fail "without PR_BODY the linked issue is not checked"

# ONLY runs one group of rules.
PR_BODY='' ONLY=files passes HEAD || fail "ONLY=files does not check the linked issue"
if PR_BODY='' ONLY=issue passes HEAD; then fail "ONLY=issue checks the linked issue"; fi
mkdir -p app/src/main && echo x > app/src/main/A.kt && git add app/src/main/A.kt
git -c user.name=t -c user.email=t@t commit -q -m code
if ONLY=tests passes HEAD~1; then fail "ONLY=tests refuses code without tests"; fi
ONLY=files passes HEAD~1 || fail "ONLY=files does not check for tests"
ONLY=mockups passes HEAD~1 || fail "ONLY=mockups does not check for tests"

passes --staged || fail "nothing staged passes"
mkdir -p app/src/main/res/raw && echo hi > ok.txt && echo x > app/src/main/res/raw/bowl_start.ogg
git add ok.txt app/src/main/res/raw/bowl_start.ogg
passes --staged || fail "a text file and our own bell sound pass"
echo hi > "café.txt" && git add "café.txt"
passes --staged || fail "a file name with non-English letters passes"
for f in talk.mp3 local.properties; do
  touch "$f" && git add "$f"
  if passes --staged; then fail "a staged $f is refused"; fi
  git rm -q --cached "$f"
done
head -c 3000000 /dev/zero > big.bin && git add big.bin && : > big.bin
if passes --staged; then fail "a staged file over 2 MB is refused, even when the copy on disk is small"; fi
echo "check-pr-rules: all checks passed"
