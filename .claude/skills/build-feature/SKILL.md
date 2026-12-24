---
name: build-feature
description: Build one feature or v1 slice end to end in this repo, from approved mockups to a PR. Use when asked to build, implement or add a feature, screen or slice.
---

# Build a feature

Follow these steps in order. Don't skip any.

## 0. Check scope and mockups
- The feature must be in `docs/product.md` v1. If it isn't, stop and ask one of the code owners.
- Approved mockups must exist in `design/mockups/<feature>/`. If they don't, run the `feature-mockups` skill first and wait for approval.
- Read `design/system/design-system.md` and the mockups' `index.md`.

## 1. Branch
`git checkout -b feat/<slice-name>` from an up-to-date `main`.

## 2. Plan in plain words (in your reply)
- The rules (domain), data, screens and flows you'll touch.
- Which parts are independent. Those can go to parallel agents.

## 3. Tests first for rules
- Write the failing unit tests in `shared/src/androidHostTest/kotlin/com/dalmia/anicca/domain/`. Use the `write-tests` skill.
- Then write the code in `domain/` until they pass. No Android imports in `domain`.

## 4. Data
- Room entities and DAOs in `data/`, plus repositories.
- Robolectric tests for each DAO query and repository method.

## 5. UI
- One package per screen under `shared/src/commonMain/kotlin/com/dalmia/anicca/ui/<screen>/`, for both phones:
  - stateless `XScreen(state, onAction)`
  - `XViewModel` that maps domain/data to the state
- Use only `ui.theme` tokens. No hex values, no hard-coded dp outside the tokens.
- Copy must match the mockups exactly. Very few words, no full stops on one-liners.
- Every new or changed string goes in `shared/src/commonMain/composeResources/values/strings_*.xml` and every `values-*` language folder there (text only a notification or the widget shows: `app/src/main/res/`). List the ids in the PR description (see AGENTS.md, Translations).
- Tests for each screen:
  - a Compose UI test for its main action
  - a Compose UI test for each state in the mockups, checking the copy and elements shown

## 6. End to end
- Add or update a Maestro flow for each mockup flow row it touches. Use the `e2e-flow` skill.

## 7. Verify
- Run the `verify` skill (`scripts/verify.sh`). Fix everything it reports.
- Run the app on an emulator and compare each screen with the mockup PNGs yourself.

## 8. PR
- Push the branch.
- Find or create the issues this PR solves, as AGENTS.md §10 says.
- `gh pr create`, filling in `.github/PULL_REQUEST_TEMPLATE.md` completely:
  - `Fixes #<number>` for each issue it solves
  - link to the mockups
  - emulator test steps for the code owners
  - phone checklist items
- Never merge. Report to the person you are working with in one or two lines: what changed, the PR link, what to try on the emulator.

## 9. After CI
- Read the CI results and the Claude review.
- Fix real problems. If a fix is large or changes scope, explain it to the person you are working with in plain words first.
