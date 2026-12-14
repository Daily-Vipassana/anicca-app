---
name: release
description: Produce a test release APK for Aman's phone and the phone checklist. Use after a merge to main, or when asked for an APK, build or release.
---

# Test release

Releases are automatic: every merge to `main` runs `.github/workflows/release.yml`.
That workflow builds the release APK (with audio from the media repo) and attaches it to a GitHub **pre-release** named `build-<run number>`.

## When asked for an APK
1. Find the latest run: `gh run list --workflow release.yml --limit 3`.
2. If it failed, explain why in plain words, then fix it on a `fix/` branch through a normal PR.
3. Give Aman:
   - the release link: `gh release list --limit 1`, then `gh release view <tag> --json url`
   - one line on how to install it: open the link on the phone, download the APK, allow installs from the browser if asked
   - the phone checklist items (from `docs/testing.md`) that the merged PRs touched
4. Never publish to the Play Store and never make a release public. Both need VRI permission and Aman's go-ahead.

## Signing
- The `RELEASE_KEYSTORE_*` secrets set → properly signed.
- Not set → signed with the debug key. Fine for Aman's phone; not for the Play Store.
- Never commit a keystore.
