#!/usr/bin/env bash
# Publishes firestore.rules to the real Firebase project. One of the code owners runs this after merging a rules change.
# Usage: scripts/deploy-rules.sh <firebase-project-id>   (needs `npx firebase login` once)
set -euo pipefail
project="${1:?Usage: scripts/deploy-rules.sh <firebase-project-id>}"
cd "$(dirname "$0")/../firebase/rules-test"
npm ci --silent
npx firebase deploy --only firestore:rules --project "$project" --config ../../firebase.json
