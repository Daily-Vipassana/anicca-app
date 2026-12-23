# Settings and secrets

A contributor needs only the two Firebase files. Everything else is for CI and releases.

## Firebase files

How to get both: [firebase-setup.md](firebase-setup.md). Git leaves both out (`.gitignore`).

| Name | What it is for | Who needs it | Where it is set | Without it |
|---|---|---|---|---|
| `app/google-services.json` | The Android app's Firebase settings: sign-in and Firestore | Contributor | Downloaded from the Firebase console into `app/` | `scripts/google-services.sh` copies in a sample file, `config/google-services.placeholder.json`. The app builds and the tests run, but Google sign-in does not work |
| `iosApp/Anicca/GoogleService-Info.plist` | The iPhone app's Firebase settings | Contributor on a Mac | Downloaded from the Firebase console into `iosApp/Anicca/` | The iPhone app does not start |

## GitHub secrets

Set in the repo on GitHub: Settings → Secrets and variables → Actions.

| Name | What it is for | Who needs it | Where it is set | Without it |
|---|---|---|---|---|
| `CLAUDE_CODE_OAUTH_TOKEN` or `ANTHROPIC_API_KEY` | Claude's review of pull requests (`claude-review.yml`) and answers to `@claude` (`claude.yml`). Make the OAuth token with `claude setup-token` | CI | GitHub secrets | The claude-review check fails, and `@claude` gets no answer |
| `CLAUDE_CODE_OAUTH_TOKEN` | Claude writes the changelog line for each merged pull request (`changelog.yml`). This one needs the OAuth token, not the API key | CI | GitHub secrets | The line uses the pull request title instead, and the changelog run fails so it is noticed |
| `WEBSITE_TOKEN` | A GitHub token of an admin of `Daily-Vipassana/anicca-website`. `changelog.yml` uses it to commit the changelog line to the website's `main` | CI | GitHub secrets | The line does not reach https://dailyvipassana.org/changelog |
| `GOOGLE_SERVICES_JSON` | The whole `google-services.json` of the real Firebase project, for the APKs CI builds (`checks.yml`, `release.yml`, through `scripts/google-services.sh`) | CI | GitHub secrets | CI uses the sample file, and Google sign-in does not work in its APKs |
| `GOOGLE_SERVICE_INFO_PLIST` | The whole `GoogleService-Info.plist` of the real Firebase project, for the iPhone app CI builds (`release.yml`, through `scripts/google-services.sh`) | Release only | GitHub secrets | The `ios` job in `release.yml` fails |
| `RELEASE_KEYSTORE_BASE64` | The upload key that signs the release APK and Play bundle, as base64 | Release only | GitHub secrets | The `build` job in `release.yml` fails |
| `RELEASE_KEYSTORE_PASSWORD` | The upload key file's password | Release only | GitHub secrets | The `build` job in `release.yml` fails |
| `RELEASE_KEY_ALIAS` | The name of the key inside the upload key file | Release only | GitHub secrets | The `build` job in `release.yml` fails |
| `RELEASE_KEY_PASSWORD` | The key's password | Release only | GitHub secrets | The `build` job in `release.yml` fails |
| `IOS_DIST_CERT_P12_BASE64` | The Apple Distribution certificate that signs the iPhone app, as base64 | Release only | GitHub secrets | The `ios` job in `release.yml` fails |
| `IOS_DIST_CERT_PASSWORD` | The certificate's password | Release only | GitHub secrets | The `ios` job in `release.yml` fails |
| `ASC_KEY_ID` | The ID of the App Store Connect API key, so Xcode can get the App Store signing profiles | Release only | GitHub secrets | The `ios` job in `release.yml` fails |
| `ASC_ISSUER_ID` | The issuer ID of the App Store Connect API key | Release only | GitHub secrets | The `ios` job in `release.yml` fails |
| `ASC_KEY_P8` | The App Store Connect API key itself, the text of its `.p8` file | Release only | GitHub secrets | The `ios` job in `release.yml` fails |

## Settings read when building or running scripts

| Name | What it is for | Who needs it | Where it is set | Without it |
|---|---|---|---|---|
| `RELEASE_KEYSTORE_PATH` | Where the upload key file is, for release builds (`app/build.gradle.kts`) | Release only | `release.yml`, after it writes the key file | Release builds are signed with the debug key |
| `VERSION_CODE` | The app's version number for Play (`app/build.gradle.kts`) | Release only | `release.yml`: the run number | `1` |
| `VERSION_NAME` | The version people see (`app/build.gradle.kts`) | Release only | `release.yml`: `0.1.<run number>` | `0.1.0` |
| `BASE_REF` | The branch `scripts/verify.sh` compares your changes with, for the PR rules check | Optional | Your terminal, for example `BASE_REF=origin/some-branch scripts/verify.sh` | `origin/main` |
| `PR_LABELS` | The pull request's labels, comma separated, for `scripts/check-pr-rules.sh`. The label `no-tests-needed` lets code change without test changes | CI | `pr-rules.yml` | No labels |
| `PR_BODY` | The pull request description, for `scripts/check-pr-rules.sh` to check that it links an issue with `Fixes #<number>` | CI | `pr-rules.yml` | The linked issue check is skipped, as on your own computer |
| `PR_AUTHOR` | The login of whoever opened the pull request, for `scripts/check-pr-rules.sh`. Pull requests from `dependabot[bot]` skip the linked issue check | CI | `pr-rules.yml` | The linked issue check applies to everyone |
| `TEST_RUNNER_SHOTS_DIR` | A folder where the iPhone widget tests save pictures of the widget in light and dark (`iosApp/AniccaWidgetTests/StreakWidgetTests.swift`) | Optional | Your terminal, before `xcodebuild ... test`. See [iosApp/README.md](../iosApp/README.md) | The picture test is skipped |
