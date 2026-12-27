---
name: release
description: Produce a test release APK for a code owner's phone and the phone checklist, and point to the Play bundle; build the iPhone app for TestFlight and App Store updates. Use after a merge to main, or when asked for an APK, bundle, build, release, TestFlight build or App Store update.
---

# Test release

Releases are automatic: every merge to `main` runs `.github/workflows/release.yml`.
That workflow builds the release APK and the Play bundle (`.aab`) and attaches both to a GitHub **pre-release** named `build-<run number>`.

## When asked for an APK
1. Find the latest run: `gh run list --workflow release.yml --limit 3`.
2. If it failed, explain why in plain words, then fix it on a `fix/` branch through a normal PR.
3. Give the person you are working with:
   - the release link: `gh release list --limit 1`, then `gh release view <tag> --json url`
   - one line on how to install it: open the link on the phone, download the APK, allow installs from the browser if asked
   - the phone checklist items (from `docs/testing.md`) that the merged PRs touched
4. Never upload to the Play Store: One of the code owners uploads the `.aab` to Play Console by hand. Never make a release public: that needs VRI permission and the code owners' go-ahead.

## Signing
- CI signs both files with the upload key from the `RELEASE_KEYSTORE_*` secrets. If any secret is missing, the job fails.
- A release build on a laptop has no secrets, so it is signed with the debug key. Never upload that to Play.
- Never commit a keystore.

## iPhone app
- To build any branch for TestFlight: `gh workflow run ios-dev-build.yml --ref <branch>`. It uploads to App Store Connect, and the same build can be submitted to the App Store. ios-prod-build only makes an `.ipa` for a code owner to upload by hand with Transporter.
- To send an App Store update, run ios-dev-build on `main`. Never change `MARKETING_VERSION` for it. The build picks its own version: one above the version live on the App Store, or the repo's version if that is higher (`scripts/app-store-connect.rb`, the `version` part). The run's summary shows the version and the build number.
- Check the build on an iPhone from TestFlight before it goes to Apple. Then create the new version in App Store Connect with that same version number and attach the build.
