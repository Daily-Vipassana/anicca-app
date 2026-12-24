# Architecture

## Stack

| Part | Choice | Why |
|---|---|---|
| Language/UI | Kotlin, Jetpack Compose, Material 3 (restyled) | Standard native Android; needed later for the widget |
| Build | AGP 9 (built-in Kotlin), Gradle version catalog `gradle/libs.versions.toml` | One place for versions |
| Shared code | Kotlin Multiplatform module `shared` (`org.jetbrains.kotlin.multiplatform` + `com.android.kotlin.multiplatform.library`), for Android and iPhone | The rules and storage are written once for both apps |
| Firestore from shared code | GitLive `dev.gitlive:firebase-firestore` | The same Firestore calls build for iPhone. On Android it calls the Firebase Android SDK |
| Timer | Foreground service + bell sounds | Keeps time and rings the bell sounds with the screen off |
| Sittings | Firestore, with its built-in offline copy | The cloud is the main copy, so sittings survive sign-out, reinstalls and new phones; the offline copy keeps the app working without a network |
| Settings | DataStore on the phone, copied to Firestore at `users/{uid}` | Reminders, the tips, "Start with Anapana" and the theme follow the account to a new phone. The phone keeps its own copy so reminders can be set again after a restart with no network |
| Account | Firebase Auth (Google) | Sign-in; every sitting belongs to one account |
| Reminders | `AlarmManager` exact alarms + notification channel | Reliable morning and evening times |
| Sharing | `Intent.ACTION_SEND` + `createChooser` | Native Sharesheet; no third-party SDKs |

## Modules

- **`shared`**: code for both the Android and the iPhone app.
  - `shared/src/commonMain/kotlin/`: the screens (`ui`, Compose Multiplatform), the root composable `App`, `AppContainer` (the interface the screens read everything from), `domain`, `player/SittingController.kt` and `player/SittingPlayer.kt`, and in `data` the Firestore sittings and settings code and the DataStore settings repositories.
  - `shared/src/commonMain/composeResources/`: the screens' text in every language (`values*/strings_*.xml`) and their pictures (`drawable/`).
  - `shared/src/androidMain/` and `shared/src/iosMain/`: what each phone does its own way: dates and numbers in the chosen language, asking for notifications, the share sheet, the status bar icons, the Inter font (`androidMain/res/font/inter.ttf`, which the iPhone reads too), writing a warning to the log. `iosMain/` also has the iPhone app's container (`IosAppContainer`, the same Firestore and settings code as Android, with the settings file `settings.preferences_pb` in the app's Documents folder), Google sign-in (`IosGoogleAuth`: Google's sign-in page, then Firebase Auth) and `appViewController()`, the screens for the iPhone app (built as `Shared.framework`). The Firebase iOS SDK and Google Sign-In are linked by Gradle (`swiftPMDependencies` in `shared/build.gradle.kts`), not added in Xcode.
  - `shared/src/androidHostTest/kotlin/`: the tests of the code above, run on the computer.
  - `shared/src/fakes/kotlin/`: fakes used by the tests in both modules.
- **`app`**: the Android app. `MainActivity` (it shows `App`), `DefaultAppContainer`, Google sign-in (`GoogleAuthRepository`), `AndroidAccountSteps`, `FirebaseEventLog`, the DataStore file itself, `player/SittingService.kt` and `SoundPoolBowls`, `reminders` and `widget`. The text and pictures only they show (notifications, the widget, the launcher icon) are in `app/src/main/res/`; the few words also shown on a screen are in both places (`TextInBothPlacesTest` keeps them equal).

## Layers

```
ui (Compose screens)
  │  calls
  ▼
domain (pure Kotlin rules)  ◄── player reports played time / sections
  ▲
  │  implemented by
data (Firestore sittings, DataStore settings, repositories)
```

- **`domain`**
  - Has no Android imports.
  - Holds every rule that can be wrong:
    - time sat, counting only played time
    - section skipping
    - the under-10-minute decision
    - the weekly streak (Strava rule)
    - the streak calendar
    - progress totals
    - reminder suppression when you've already sat
    - morning/evening labels
    - medal rules
  - Needs ≥80% coverage. In practice, aim for close to 100%.
- **`data`**
  - Sittings: `CloudSittingRepository` on Firestore (`FirestoreSittingDocs`), at `users/{uid}/sittings/{sittingId}`.
    - Firestore keeps its own copy on the phone. Offline, reads come from it and writes queue there, then go to the cloud when the phone is online. So writes never wait for the network.
    - Signed out, there are no sittings. Signing back in brings them back.
    - Conflicts: last write wins, per sitting ID.
  - Settings: each repository (reminders, tips, "Start with Anapana", theme) reads and writes DataStore. `CloudSettingsSync` copies them to and from `users/{uid}` (`shared/src/commonMain/kotlin/com/dalmia/anicca/data/CloudSettings.kt`).
    - The cloud wins when its document arrives. A change on the phone is then sent up.
    - With no document yet, the phone's settings are sent up, but only once the server itself says there is none.
    - Signing in waits up to 3 seconds for the settings before Home opens. Logging out clears them from the phone.
- **`player`**
  - A foreground service that runs the timed sitting and plays the bell sounds.
  - Exposes time sat, the current section and running/paused state as a `Flow`.
- **`ui`**
  - One package per screen, in `shared`, for both phones.
  - Each screen's route turns domain/data into simple UI state.
  - Screens are stateless composables, so they're easy to test and screenshot.
- **`ui.theme`**
  - Colours, type, spacing and shapes.
  - Values must match `design/system/tokens.json`. No hex values in screens.

## Data model (v1)

- **`Sitting`**
  - Saved fields: id, startedAt, timeSatSeconds, startWithAnapana (null when added by hand), source (`player` | `manual`), createdAt, updatedAt, deleted flag.
  - Not saved, derived instead: morning/evening, which week it falls in, medals.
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
- Two bell sounds, generated by us, in `app/src/main/res/raw/`: the full bell sound at the start and end, a soft bell sound at each section change.

## Firestore security rules

- There is no server code of our own. The phone talks to Firestore directly, and `firestore.rules` decides who may read and write what.
- A person can read and change only their own settings and sittings, and only with the fields the app writes. Everything else is closed.
- Test: `scripts/test-rules.sh` (local emulator, no real project). Deploy: `scripts/deploy-rules.sh <project-id>` (one of the code owners, after a rules change is merged).
- Database location: Mumbai (`asia-south1`). It can't be changed later.

## Firebase config

- `app/google-services.json` is never committed. Each person puts their own Firebase project's file there (see [Firebase setup](firebase-setup.md)); CI writes it from the `GOOGLE_SERVICES_JSON` secret.
- `scripts/google-services.sh` copies `config/google-services.placeholder.json` when neither exists, so anyone can build and run the tests. Sign-in can't work in such a build.
