# Architecture

## Stack

| Part | Choice | Why |
|---|---|---|
| Language/UI | Kotlin, Jetpack Compose, Material 3 (restyled) | Standard native Android; needed later for the widget |
| Build | AGP 9 (built-in Kotlin), Gradle version catalog `gradle/libs.versions.toml` | One place for versions |
| Audio | Media3 ExoPlayer + `MediaSessionService` | Background playback, lock-screen and headset controls |
| Local data | Room | Works offline; the source of truth on the phone |
| Account/sync | Firebase Auth (Google) + Firestore | Sign-in, plus copies of sittings that survive a reinstall |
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
data (Room DAOs, Firestore sync, repositories)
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
  - Room entities, DAOs and repositories.
  - Writes locally first, then syncs to Firestore in the background.
  - Conflicts: last write wins, per sitting ID.
- **`player`**
  - Wraps Media3.
  - Exposes position, the current section and playing/paused state as a `Flow`.
  - Section timestamps for each of the 4 recordings live in one Kotlin table, filled in once the audio is uploaded.
- **`ui`**
  - One package per screen.
  - ViewModels turn domain/data into simple UI state.
  - Screens are stateless composables, so they're easy to test and screenshot.
- **`ui.theme`**
  - Colours, type, spacing and shapes.
  - Values must match `design/system/tokens.json`. No hex values in screens.

## Data model (v1)

- **`Sitting`**
  - Saved fields: id, startedAt, timeSatSeconds, recording (instruction × sections), source (`player` | `manual`), createdAt, updatedAt, deleted flag.
  - Not saved, derived instead: morning/evening, which week it falls in, medals.
- **`PausedSitting`**: at most one; holds the recording, position and time sat so far.
- **`ReminderSettings`**: morning/evening on/off + time.

Raw events are stored so that future analytics (daily streaks, heatmap, yearly recap) can be computed later without a migration.

## Build variants

- `debug`
  - App ID `com.dalmia.vipassana.debug`, named "Anicca Debug".
  - Installs next to the real app, so test data never mixes with real data.
- `release`
  - Minified.
  - Signed with the `RELEASE_KEYSTORE_*` secrets when present, otherwise with the debug key, for phone testing only.

## Audio pipeline

1. The private repo `dalmia/strava-for-vipassana-media` holds the 4 English recordings.
2. CI and `scripts/fetch-media.sh` copy them into `app/src/main/assets/audio/`, which is gitignored.
3. If the media is missing, the app still builds and tests still run. The player uses a short silent test clip in tests.
