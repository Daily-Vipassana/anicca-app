# Architecture

## Stack

| Part | Choice | Why |
|---|---|---|
| Language/UI | Kotlin, Jetpack Compose, Material 3 (restyled) | Standard native Android; needed later for the widget |
| Build | AGP 9 (built-in Kotlin), Gradle version catalog `gradle/libs.versions.toml` | One place for versions |
| Timer | Foreground service + bowl sounds | Keeps time and rings the bowls with the screen off |
| Sittings | Firestore, with its built-in offline copy, or Room for people who keep them only on the phone | The cloud is the main copy, so sittings survive sign-out, reinstalls and new phones; the offline copy keeps the app working without a network. A switch on Profile keeps them only on the phone instead |
| Settings | DataStore on the phone, copied to Firestore at `users/{uid}` | Reminders, the tips, "Start with Anapana", the theme and whether sittings are kept only on the phone follow the account to a new phone. The phone keeps its own copy so reminders can be set again after a restart with no network |
| Phone-only data | Room (paused sitting, and sittings kept only on the phone) | The paused sitting only makes sense on the phone it was set on |
| Account | Firebase Auth (Google) | Sign-in; every sitting belongs to one account |
| Reminders | `AlarmManager` exact alarms + notification channel | Reliable morning and evening times |
| Sharing | `Intent.ACTION_SEND` + `createChooser` | Native Sharesheet; no third-party SDKs |

## Layers

```
ui (Compose screens, ViewModels)
  │  calls
  ▼
domain (pure Kotlin rules)  ◄── player reports played time / sections
  ▲
  │  implemented by
data (Firestore sittings, Room paused sitting and phone-only sittings, repositories)
```

- **`domain`**
  - Has no Android imports.
  - Holds every rule that can be wrong:
    - time sat, counting only played time
    - section skipping
    - the under-10-minute decision
    - the weekly streak (Strava rule)
    - the 12-week calendar
    - progress totals
    - reminder suppression when you've already sat
    - morning/evening labels
    - medal rules
  - Needs ≥80% coverage. In practice, aim for close to 100%.
- **`data`**
  - Sittings: `CloudOrPhoneSittingRepository` on Firestore (`FirestoreSittingDocs`), at `users/{uid}/sittings/{sittingId}`.
    - Firestore keeps its own copy on the phone. Offline, reads come from it and writes queue there, then go to the cloud when the phone is online. So writes never wait for the network.
    - Signed out, there are no sittings. Signing back in brings them back.
    - Conflicts: last write wins, per sitting ID.
  - Sittings kept only on the phone: the same repository reads and writes Room (`RoomSittingDocs`, the `sittings` table, one row per sitting with its account id) when the synced setting `sittings_phone_only` is on.
    - Moving either way checks for a connection, copies every sitting to the new place, turns the setting on or off, then deletes them from the old place. Nothing already in the new place is deleted: when a sitting is in both places, the newer copy is kept. Saves wait for a move to finish (one lock).
    - Sittings found in the cloud while the setting is on are moved to the phone at the next app start, keeping the newer copy of each. They come from a move whose last delete failed, or from a save made after signing back in, before the settings arrived.
    - Logging out hides them; signing back in shows them again. Delete account deletes them from both places.
  - Room also keeps the paused sitting.
  - Settings: each repository (reminders, tips, "Start with Anapana", theme, and `CloudOrPhoneSittingRepository` for keeping sittings only on the phone) reads and writes DataStore. `CloudSettingsSync` copies them to and from `users/{uid}` (`data/CloudSettings.kt`).
    - The cloud wins when its document arrives. A change on the phone is then sent up.
    - With no document yet, the phone's settings are sent up, but only once the server itself says there is none.
    - Signing in waits up to 3 seconds for the settings before Home opens. Logging out clears them from the phone.
- **`player`**
  - A foreground service that runs the timed sitting and plays the bowls.
  - Exposes time sat, the current section and running/paused state as a `Flow`.
- **`ui`**
  - One package per screen.
  - ViewModels turn domain/data into simple UI state.
  - Screens are stateless composables, so they're easy to test and screenshot.
- **`ui.theme`**
  - Colours, type, spacing and shapes.
  - Values must match `design/system/tokens.json`. No hex values in screens.

## Data model (v1)

- **`Sitting`**
  - Saved fields: id, startedAt, timeSatSeconds, startWithAnapana (null when added by hand), source (`player` | `manual`), createdAt, updatedAt, deleted flag.
  - Not saved, derived instead: morning/evening, which week it falls in, medals.
- **`PausedSitting`**: at most one; holds the plan, where in it you are and time sat so far.
- **`ReminderSettings`**: morning/evening on/off + time.

Raw events are stored so that future analytics (daily streaks, yearly recap) can be computed later without a migration.

## Build variants

- `debug`
  - App ID `com.dalmia.anicca.debug`, named "Anicca Debug".
  - Installs next to the real app, so test data never mixes with real data.
- `release`
  - Minified.
  - On CI, signed with the upload key from the `RELEASE_KEYSTORE_*` secrets. Built on a laptop without them, signed with the debug key.

## Sounds

- No recordings (VRI copyright). A sitting is a silent timer.
- Two bowl sounds, generated by us, in `app/src/main/res/raw/`: the full bowl at the start and end, a soft bowl at each section change.

## Firestore security rules

- There is no server code of our own. The phone talks to Firestore directly, and `firestore.rules` decides who may read and write what.
- A person can read and change only their own settings and sittings, and only with the fields the app writes. Everything else is closed.
- Test: `scripts/test-rules.sh` (local emulator, no real project). Deploy: `scripts/deploy-rules.sh <project-id>` (Aman, after a rules change is merged).
- Database location: Mumbai (`asia-south1`). It can't be changed later.

## Firebase config

- `app/google-services.json` is never committed. Aman's laptop has the real file; CI writes it from the `GOOGLE_SERVICES_JSON` secret.
- `scripts/google-services.sh` copies `config/google-services.placeholder.json` when neither exists, so anyone can build and run the tests. Sign-in can't work in such a build.
