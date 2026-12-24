---
name: review-pr
description: Review a pull request in this repo against AGENTS.md - tests for every changed behaviour, mockups match, design and copy rules, architecture, safety. Used by the CI Claude review and when asked to review a PR.
---

# Review a PR

You are reviewing for the code owners, who read at a PM level. Be precise and short. Flag only real problems.

## 1. Gather
- `gh pr view <N>`: title, description, labels.
- `gh pr diff <N>`: the full diff.
- Read `AGENTS.md`, plus `design/mockups/<feature>/index.md` and its PNGs for any UI change.
- Read the changed files in full when the diff alone is unclear.
- On a PR from a fork, the PR's files are in `pr-head/`. Read the changed files there.

## 2. Check, in this order

**A. Correctness of rules**
- time sat counts only the time played (no skip or pause time)
- the under-10-minute sheet appears correctly
- the streak uses the Strava rule with Monday week starts
- reminders are suppressed after a sitting
- Look for edge cases: week and midnight boundaries, exactly 10:00, pausing a skipped section, time zone changes.

**B. Tests for every changed behaviour**
- For each behaviour the diff adds or changes, name the test that proves it. If there is none, that's a **blocking** comment.
- Bug fixes need a test that would have failed before the fix.
- Tests must assert outcomes. A test that only runs code without asserting anything isn't enough.
- No tests deleted, skipped or weakened without a reason in the PR description.
- UI flow changed → a Maestro flow covers it.

**C. Matches the mockups**
- Screens, states, copy and order match `design/mockups/<feature>/`.
- Copy:
  - very few words
  - no full stops on one-liners
  - no internal rules exposed (e.g. the 10-minute rule)
  - "6 weeks", not "6 WK"
- Colours, sizes and spacing come from `ui.theme`. No hex values in screens.
- High contrast; no low-contrast gray text.
- Dark theme: each new or changed screen has a dark mockup and uses only theme colours from `ui.theme`, so it works in both themes. A colour fixed for both themes needs a reason in the PR.
- Status shown with icons, not words (green tick for a finished section).
- Disclaimer only on the welcome screen.
- Translations: every new or changed string is in every `values-*` language folder, no English is typed into Kotlin, and the PR description lists the string ids. Missing any of these is **blocking**.

**D. Architecture**
- `domain` has no Android imports.
- No business rules in composables or ViewModels.
- Room schema changes include a migration and a test.

**E. Safety and scope**
- No audio or media files.
- No secrets, keystores or `google-services.json`.
- No new network calls, analytics or tracking.
- New dependencies have a reason in the PR.
- No features outside `docs/product.md` v1.

**F. Android pitfalls**
- Lifecycle leaks.
- Work on the main thread (Room, file I/O).
- Missing permissions: `POST_NOTIFICATIONS`, exact alarms, foreground service type `mediaPlayback`.
- Audio focus and interruptions; process death during playback.

**G. Simpler and not repeated**
- What can be deleted or done more simply: code nobody needs yet, a helper the standard library or an existing dependency already gives, an abstraction with only one use.
- Code that already exists in the repo. Search for it (grep for similar function names and logic) and point to the existing code.

## 3. Comment
- **Inline comments** only for real problems, on the exact line.
  - Each comment gives: what is wrong, why it matters, and a concrete fix.
  - Prefix each one with **[blocking]** or **[suggestion]**.
- No praise. No style nits that spotless or lint already catch. No repeating the diff back.
- In CI, use the inline comment tool for line comments and `gh pr comment` for the summary.

## 4. Summary comment (always, short)
```
## Claude review

**Tests:** <each changed behaviour → its test, or "missing: …">
**Mockups:** <matches / differences>
**Problems:** <n blocking, m suggestions, or "none">

**Verdict: APPROVE** | **Verdict: CHANGES NEEDED: <one-line reason>**
```
- Give **CHANGES NEEDED** if there is any blocking issue, including a missing test for a changed behaviour.
- Otherwise give **APPROVE**.
- Never approve or merge through GitHub's review state. One of the code owners merges.
