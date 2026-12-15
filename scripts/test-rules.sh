#!/usr/bin/env bash
# Tests firestore.rules on the local Firestore emulator. Needs Node 20+ and Java 21+.
# Talks to no real Firebase project (it uses the demo project "demo-anicca").
set -euo pipefail
cd "$(dirname "$0")/../firebase/rules-test"
npm ci --silent
npx firebase emulators:exec --only firestore --project demo-anicca --config ../../firebase.json "npm test"
