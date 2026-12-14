## What and why
<!-- One or two plain sentences. Which v1 slice or fix is this? -->

## Mockups
<!-- Link to design/mockups/<feature>/index.md. Write "No UI change" if none. -->

## Tests
<!-- One line per changed behaviour, naming the test that proves it. -->
- [ ] Rules → unit tests in `domain`
- [ ] Data → Robolectric tests
- [ ] Each changed screen → UI test + screenshot test (small phone, large phone, font scale 1.3)
- [ ] Each changed flow → Maestro flow in `maestro/flows/`
- [ ] Screenshot baselines changed? Why:
- [ ] `scripts/verify.sh` passes locally

## Try it on the emulator
<!-- Steps for Aman: check out the branch in Android Studio → Run → … -->
1.

## Phone checklist after merge
<!-- Tick the items this change touches. -->
- [ ] Playback with the screen off
- [ ] Lock-screen and headphone controls
- [ ] Calls and interruptions pause playback
- [ ] Reminders arrive on time and stay quiet after a sitting
- [ ] Share to WhatsApp and Instagram
- [ ] Sign out and in: sittings come back
- [ ] None

## Notes
<!-- New dependencies and why. Anything Aman should decide. -->
