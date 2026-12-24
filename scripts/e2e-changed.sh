#!/usr/bin/env bash
# Runs only the Maestro flows this branch touches, on a running emulator.
# A changed screen folder runs the flows tagged with that screen; code every screen uses runs every flow;
# a changed flow runs itself. 14-delete-your-account.yaml never runs.
# --list prints the flows without running them. BASE_REF sets the branch to compare with (default origin/main).
set -euo pipefail
cd "$(dirname "$0")/.."

ui=shared/src/commonMain/kotlin/com/dalmia/anicca/ui
tests=app/src/test/java/com/dalmia/anicca/ui
base=$(git merge-base "${BASE_REF:-origin/main}" HEAD)
# The branch's commits, edits not committed yet, and new files
changed=$({ git diff --name-only --no-renames "$base"; git ls-files --others --exclude-standard; } | sort -u)

flow_tags() { awk '/^tags:/{t=1; next} t && /^  - /{print $2; next} {t=0} /^---/{exit}' "$1"; }

all=false
screens=" "
flows=" "
while IFS= read -r f; do
  case "$f" in
    $ui/common/* | $ui/nav/* | $ui/theme/* | $ui/achievements/* | \
      $tests/common/* | $tests/nav/* | $tests/theme/* | $tests/achievements/*) all=true ;;
    $ui/*/* | $tests/*/*)
      s=${f#"$ui"/}
      s=${s#"$tests"/}
      screens+="${s%%/*} "
      ;;
    shared/src/commonMain/* | shared/src/androidMain/* | app/src/main/* | *.gradle.kts | gradle/* | gradle.properties) all=true ;;
    maestro/flows/*.yaml) if [[ -f $f ]]; then flows+="$f "; fi ;;
  esac
done <<<"$changed"

picked=()
known=" "
for flow in maestro/flows/*.yaml; do
  tags=" $(flow_tags "$flow" | tr '\n' ' ')"
  known+="$tags"
  [[ $tags == *" deletes-account "* ]] && continue
  if $all || [[ $flows == *" $flow "* ]]; then
    picked+=("$flow")
    continue
  fi
  for t in $tags; do
    if [[ $screens == *" $t "* ]]; then
      picked+=("$flow")
      break
    fi
  done
done

for s in $(tr ' ' '\n' <<<"$screens" | sort -u); do
  [[ $known == *" $s "* ]] || echo "Warning: no flow is tagged '$s', so a change to that screen runs no flow" >&2
done

if [[ ${#picked[@]} -eq 0 ]]; then
  echo "No flows to run"
  exit 0
fi
printf '%s\n' "${picked[@]}"
[[ "${1:-}" == "--list" ]] && exit 0
maestro test "${picked[@]}"
