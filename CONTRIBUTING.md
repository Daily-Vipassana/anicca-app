# Contributing Guide

Every Vipassana meditator learns that seva, giving your time to serve others, is an essential part of developing further in Dhamma. The Buddha taught that the gift of Dhamma is the highest gift. Helping others keep up their daily practice is one way to give it. Thank you for choosing to donate your time, effort and care.

This repository contains the code for the app. The code for the website is [here](https://github.com/Daily-Vipassana/anicca-website).

## 1. Pick an issue or create one

Choose an existing issue from the [Issues page](https://github.com/Daily-Vipassana/anicca-app/issues) that you want to take up, or add a new issue suggesting a new feature or reporting a bug. Comment on it indicating your intent before you start, so two people do not do the same work.

For anything bigger than a bug fix, agree on the plan on the issue first. Ideas outside the current scope go on the roadmap (the "Not in v1" list in the [product description](docs/product.md)), not into a pull request.

## 2. Set up your computer

Follow the [setup guide](docs/setup.md). It covers the Android and iPhone apps, your own Firebase project, and the pre-commit checks, which flag problems such as a password or a key before you commit.

## 3. Make mockups first

Any new or changed screen requires mockups first, in light and dark, which are then reviewed. We suggest starting to build only after they are approved, to ensure the best use of your time. The repo already contains a [skill](.claude/skills/feature-mockups/SKILL.md) for making mockups that follow the app's design system, which you can use with your preferred AI coding agent.

Save the mockups in `design/mockups/<feature>/`, push them on your branch, and link the folder on the issue.

## 4. Build the change

1. Make a branch from `main`: `feat/<slice>` for a feature, `fix/<thing>` for a bug fix, `chore/<thing>` for anything else.
2. Write the tests for the rules in `domain` first, then the code.
3. Build in this order: `domain`, then `data`, then the screens in `ui`. Take colours, sizes and spacing from `ui.theme`.
4. For each new or changed screen, add Compose UI tests for each of its states.
5. For each new or changed user flow, add a Maestro flow in `maestro/flows/`, one file per flow row in the mockups.
6. To also run the Maestro flows your change touches, start the virtual phone and run `scripts/verify.sh --e2e`.

The repo has skills for each of these steps in `.claude/skills/`. The table in [CLAUDE.md](CLAUDE.md) says when to use each one.

### Working without a Mac

Only a Mac can build the iPhone app. On Linux or Windows:

1. **For most changes, use Android.** Run the app on an Android emulator or phone from Android Studio. The screens and rules are shared code in `shared/src/commonMain/`, so they look and work the same on iPhone.
2. **For iPhone-only parts** (`shared/src/iosMain/` and `iosApp/`: sound, Apple sign-in, the lock screen card, the widget), let GitHub build your branch and send it to TestFlight on your iPhone. First ask one of the code owners for Write access to this repo and an invite to the app's team in App Store Connect. Then:
   1. Push your branch. On GitHub, open **Actions → ios-build → Run workflow**, type your branch name, and press **Run workflow**.
   2. Wait for the run to finish, about 15 minutes. Its summary shows the build number.
   3. Wait 5 to 15 minutes more for Apple. Then open TestFlight on your iPhone and update Anicca to that build number.

## 5. Rules every pull request must meet

1. Every changed behaviour has a test. For a bug fix, first write a test that fails because of the bug, then fix it.
2. Every new or changed screen works in light and dark.
3. Every new word a person sees goes in `values/strings_*.xml` and in every language folder, in the same pull request. See the [translation rules](AGENTS.md#9a-translations).
4. Colours come only from `ui.theme`. Never type a colour into a screen.
5. No recordings or audio files, ever. See the [audio rules](AGENTS.md#4-audio-important).

The full rules are in [AGENTS.md](AGENTS.md).

## 6. Open a pull request

- Before you open a pull request (PR), run `scripts/verify.sh` and fix anything that fails. It runs the same checks as CI.
- Always work on a branch. Never try to push to `main`.
- Fill in the PR template that is shown when you create a new PR.
- Link every issue the PR solves with a line like `Fixes #12`. A CI check fails the PR without one.
- Answer or fix every review comment.

These checks run on every PR, each on its own line. On your first PR, they start once one of the code owners approves them:

- PR links the issue it solves
- Tests changed with the code
- Mockup folders are complete
- No audio, big or private files
- No secrets in the commits
- Code is formatted (ktlint)
- Android lint passes
- Unit, Robolectric and Compose UI tests pass
- Tests cover at least 80% of domain and data
- Debug APK builds
- iPhone build and widget tests, when the PR changes `shared/`, `iosApp/` or the build files
- review: Claude's review. On a PR from a fork, it starts once one of the code owners adds the `review` label.
