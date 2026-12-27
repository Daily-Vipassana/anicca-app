@AGENTS.md

## Claude Code notes

### Skills (in `.claude/skills/`)

| Skill | Use when |
|---|---|
| `feature-mockups` | Any new or changed screen, and any screen options shown while brainstorming. Always first, before code |
| `build-feature` | Building a slice or feature end to end |
| `write-tests` | Adding or fixing unit, Robolectric or Compose UI tests |
| `write-issue` | Creating or editing a GitHub issue |
| `e2e-flow` | Adding or changing a Maestro end-to-end flow |
| `verify` | Before opening or updating a PR |
| `review-pr` | Reviewing a PR (CI uses this too) |
| `release` | Cutting a test release APK and Play bundle, and iPhone builds for TestFlight and App Store updates |

### Hooks

`.claude/hooks/guard.sh` runs before every Bash command. It blocks:
- `--no-verify`
- force pushes
- pushes to `main`
- `git add` of audio files

If it blocks you, don't work around it. Tell the person you are working with.

### Style of replies

- Short, plain, PM-level. Lead with the answer.
- When you finish a PR, give one line on what changed, the PR link, and what to test on the emulator.
