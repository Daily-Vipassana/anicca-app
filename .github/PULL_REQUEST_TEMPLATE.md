Fixes #
<!-- List every issue this PR solves, one line each: Fixes #<number> -->

## What and why
<!-- One or two plain sentences. Which v1 slice or fix is this? -->

## Mockups
<!-- Link to design/mockups/<feature>/index.md. Write "No UI change" if none. -->

## Tests
<!-- One line per changed behaviour, naming the test that proves it. -->
- [ ] Rules → unit tests in `domain`
- [ ] Data → Robolectric tests
- [ ] Each changed screen → Compose UI test
- [ ] Each changed flow → Maestro flow in `maestro/flows/`
- [ ] Tests added or updated for every changed behaviour
- [ ] All tests pass: `scripts/verify.sh` on my computer and every check on this PR
- [ ] Screen changes checked in light and dark (Profile → Theme)
- [ ] New or changed text is translated in every language, ids listed below

## Before you ask for a review
- [ ] I reviewed my code and checked the change works for all edge cases
- [ ] Tried it on the Android emulator
- [ ] Tried it on the iPhone simulator, if shared or iPhone code changed
- [ ] Screen changes checked on a small phone and a large phone

## Try it on the emulator
<!-- Steps to test it: check out the branch in Android Studio → Run → … -->
1.

## Phone checklist
<!-- Tick the items this change touches, after trying them on your phone. -->
- [ ] Timer and bell sounds with the screen off
- [ ] Notification Pause / Resume
- [ ] Reminders arrive on time and stay quiet after a sitting
- [ ] Share to WhatsApp and Instagram
- [ ] Sign out and in: sittings come back
- [ ] None

## Notes
<!-- New dependencies and why. Anything the reviewer should decide. -->

New or changed string ids: <!-- comma-separated, or "none" -->
