# Development flow

## Per feature

1. **Mockups:** use the `feature-mockups` skill. Save to `design/mockups/<feature>/`: standalone HTML, `png/`, and `index.md`.
2. **Approval:** Aman approves the mockups. No UI code before this.
3. **Branch:** `feat/<slice>` from `main`.
4. **Tests first:** write domain rules as unit tests.
5. **Code:** domain → data → UI, using tokens from `ui.theme`.
6. **Screens and flows:** Compose UI tests for each state, plus a Maestro flow per mockup flow row.
7. **Verify:** run `scripts/verify.sh` locally.
8. **PR:** fill in the template fully and link the mockups.
9. **CI and Claude review:**
   - checks: rules, format, lint, tests, coverage, APK
   - end-to-end flows: run locally on your emulator for now (`scripts/verify.sh --e2e`); back in CI with the player slice
   - Claude review
10. **Aman tests on the emulator.** In Android Studio, check out the branch, press Run, then follow the PR's test steps.
11. **Merge:** Aman only.
12. **Release:** `release.yml` attaches the APK and the Play bundle (`.aab`) to a GitHub Release.
13. **Phone checklist:** Aman installs the APK and ticks the items the PR touched.

Agents never push to `main`, never merge, and never add override labels.

## One-time setup

### Aman's Mac
1. Install Android Studio: `brew install --cask android-studio`. Run the setup wizard and accept the SDK licences.
2. Create a virtual phone: Device Manager → Pixel, newest stable Android with Google Play.
3. Clone the repo, then in Android Studio: File → Open → the repo folder.
4. Optional, for running end-to-end flows locally: install Maestro with `curl -fsSL "https://get.maestro.mobile.dev" | bash`.
5. Put the `google-services.json` downloaded from Firebase into `app/` (never commit it).

### GitHub repo secrets (Settings → Secrets and variables → Actions)

| Secret | Needed for | Notes |
|---|---|---|
| `ANTHROPIC_API_KEY` **or** `CLAUDE_CODE_OAUTH_TOKEN` | Claude review and `@claude` | Use the OAuth token if you use a Claude subscription (`claude setup-token`) |
| `GOOGLE_SERVICES_JSON` | Google sign-in in CI-built APKs | The whole `google-services.json` from Firebase. Without it, builds use a placeholder and sign-in can't work |
| `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` | The upload key that signs the release APK and Play bundle | Required: the release job fails without them |

### Labels
- `no-tests-needed` is an override label. Only Aman adds it.

### Branch protection
- If the GitHub plan allows it, protect `main`:
  - changes only through a PR
  - required checks: `checks`
  - no force pushes
- Otherwise, the agent rules in `AGENTS.md` plus the local guard hook enforce the same thing.
