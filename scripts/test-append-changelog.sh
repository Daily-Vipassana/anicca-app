#!/usr/bin/env bash
# Checks scripts/append-changelog.sh on a throwaway page.
set -euo pipefail
cd "$(dirname "$0")/.."
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
MONTH=$(date -u +'%B %Y')
fail() { echo "FAIL: $1"; cat "$T/p.html"; exit 1; }
add() { scripts/append-changelog.sh "$T/p.html" "$1" "$2" "https://github.com/x/y/pull/$2" > /dev/null; }

printf '<p class="date">Last updated: 1 January 2000</p>\n<main>\n<!-- changelog lines -->\n<h2>January 2000</h2>\n<ul>\n<li>Old <a href="https://github.com/x/y/pull/1">#1</a></li>\n</ul>\n</main>\n' > "$T/p.html"

add "First line this month" 2
[ "$(sed -n 4p "$T/p.html")" = "<h2>$MONTH</h2>" ] || fail "a new month gets its own heading on top"
grep -qxF '<h2>January 2000</h2>' "$T/p.html" || fail "older months stay"
grep -qxF "<p class=\"date\">Last updated: $(date -u +'%-d %B %Y')</p>" "$T/p.html" || fail "the Last updated date is today"

add "Second line this month" 3
[ "$(grep -c "<h2>$MONTH</h2>" "$T/p.html")" = 1 ] || fail "the same month gets one heading"
[ "$(sed -n 6p "$T/p.html")" = '<li>Second line this month <a href="https://github.com/x/y/pull/3">#3</a></li>' ] || fail "the newest line goes first"

add "Second line this month" 3
[ "$(grep -c 'pull/3"' "$T/p.html")" = 1 ] || fail "the same pull request is added once"

add 'Tap <b>Sit</b> & go' 4
grep -qF '<li>Tap &lt;b&gt;Sit&lt;/b&gt; &amp; go' "$T/p.html" || fail "the sentence goes in as text"

printf '<main>\n</main>\n' > "$T/p.html"
if add "No marker" 5 2>/dev/null; then fail "a page with no marker is refused"; fi
echo "append-changelog: all checks passed"
