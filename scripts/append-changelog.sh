#!/usr/bin/env bash
# Adds one line to the top of the changelog page on the website, under a
# heading for the current month, newest first, and sets its Last updated date. Called by
# .github/workflows/changelog.yml once per merged pull request.
#
# The page keeps its lines right under a marker comment, in this shape:
#   <!-- changelog lines -->
#   <h2>December 2026</h2>
#   <ul>
#   <li>A sentence <a href="...">#89</a></li>
#   </ul>
#
# Usage: append-changelog.sh <page.html> <sentence> <pr number> <pr url>
set -euo pipefail
PAGE="$1" NUMBER="$3" URL="$4"
MONTH=$(date -u +'%B %Y')
TODAY=$(date -u +'%-d %B %Y')
MARKER='<!-- changelog lines -->'

grep -qxF "$MARKER" "$PAGE" || { echo "::error::No '$MARKER' line in $PAGE"; exit 1; }
# Run again for the same pull request: the line is already there.
if grep -qF "/pull/${NUMBER}\"" "$PAGE"; then echo "#$NUMBER is already on the page"; exit 0; fi

# The sentence is written by Claude from a pull request anyone can open, so
# it goes in as text, never as HTML.
TEXT=$(printf '%s' "$2" | sed -e 's/&/\&amp;/g' -e 's/</\&lt;/g' -e 's/>/\&gt;/g')
LI="<li>${TEXT} <a href=\"${URL}\">#${NUMBER}</a></li>"

MARKER="$MARKER" MONTH="$MONTH" LI="$LI" awk '
  BEGIN { m = ENVIRON["MARKER"]; h = "<h2>" ENVIRON["MONTH"] "</h2>"; li = ENVIRON["LI"] }
  # This month already has a heading: the line goes under its <ul>.
  after_marker == 1 && $0 == h { print; same = 1; after_marker = 0; next }
  same == 1 { print; print li; same = 2; next }
  # A new month: a new heading and list right under the marker.
  after_marker == 1 { print h; print "<ul>"; print li; print "</ul>"; after_marker = 0 }
  $0 == m { print; after_marker = 1; next }
  { print }
  END { if (after_marker == 1) { print h; print "<ul>"; print li; print "</ul>" } }
' "$PAGE" | sed -E "s/Last updated: [^<]*/Last updated: ${TODAY}/" > "$PAGE.new"
mv "$PAGE.new" "$PAGE"
