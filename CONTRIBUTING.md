# Contributing to Anicca

Every Vipassana meditator learns that seva, giving your time to serve others, is an essential part of developing further in Dhamma. The Buddha taught that the gift of Dhamma is the highest gift. Helping others keep up their daily practice is one way to give it. Thank you for choosing to donate your time, effort and care.

## 1. Pick an issue

- Pick an open issue at https://github.com/Daily-Vipassana/anicca-app/issues.
- Comment on it before you start, so two people do not work on the same thing.
- For anything bigger than a bug fix, agree the plan on the issue first.
- Ideas outside the v1 scope go on the roadmap (the "Not in v1" list in [docs/product.md](docs/product.md)), not into a pull request.

## 2. Set up your computer

Follow [docs/setup.md](docs/setup.md).

## 3. Mockups first

- Any new or changed screen starts with mockups.
- Make them with the `feature-mockups` skill: [.claude/skills/feature-mockups/SKILL.md](.claude/skills/feature-mockups/SKILL.md). If you do not use Claude Code, follow its steps by hand.
- Save them in `design/mockups/<feature>/`, with every screen in light and dark.
- Push them on your branch and link the folder on the issue.
- Wait for Aman to approve them before you write any code for that screen.

## 4. Build the change

1. Make a branch from `main`: `feat/<slice>` for a feature, `fix/<thing>` for a bug fix, `chore/<thing>` for anything else.
2. Write the tests for the rules in `domain` first, then the code.
3. Build in this order: `domain`, then `data`, then the screens in `ui`. Take colours, sizes and spacing from `ui.theme`.
4. For each new or changed screen, add Compose UI tests for each of its states.
5. For each new or changed user flow, add a Maestro flow in `maestro/flows/`, one file per flow row in the mockups.
6. To also run the Maestro flows, start the virtual phone and run `scripts/verify.sh --e2e`.

## 5. Rules every pull request must meet

1. Every changed behaviour has a test. For a bug fix, first write a test that fails because of the bug, then fix it.
2. Every new or changed screen works in light and dark.
3. Every new word a person sees goes in `values/strings_*.xml` and in every language folder, in the same pull request. See [AGENTS.md §9a](AGENTS.md#9a-translations).
4. Colours come only from `ui.theme`. Never type a colour into a screen.
5. No recordings or audio files, ever. See [AGENTS.md §4](AGENTS.md#4-audio-important).

The full rules are in [AGENTS.md](AGENTS.md).

## 6. Open the pull request

1. Run `scripts/verify.sh` and fix anything that fails. It runs the same checks as CI.
2. Fill in every part of [.github/PULL_REQUEST_TEMPLATE.md](.github/PULL_REQUEST_TEMPLATE.md).
3. In the description, link every issue the pull request solves, one line each: `Fixes #<number>`. A check fails the pull request without one.

## 7. Review

- Claude reviews pull requests from forks after Aman adds the `review` label. Aman adds the label again for each new review.
- Answer or fix every comment.
- These checks run on every pull request. On your first pull request, they start after Aman approves them:
  - PR rules, including the linked issue
  - gitleaks, which looks for passwords and keys
  - format and Android lint
  - unit, Robolectric and Compose UI tests, and the coverage gate
  - the debug APK
  - the iPhone build and the widget tests
- Aman tests the change on the emulator and merges it.
- Never push to `main`.

## 8. Using Claude Code

The repo has skills for Claude Code in `.claude/skills/`. The table in [CLAUDE.md](CLAUDE.md) says when to use each one.

When you open the repo, Claude Code offers to install the ponytail plugin.

## 9. Licence

The code is under the MIT NON-AI License: the code, and anything made from it, may not be used to train AI. The full text is in [LICENSE](LICENSE).

By opening a pull request, you agree that your contribution is under this licence.
