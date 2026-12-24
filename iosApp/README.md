# iPhone app

The Xcode project for the iPhone app and its home screen widget. Open `iosApp.xcodeproj` in Xcode 26.2 or later (the Firebase iOS SDK 13 needs it).

| Folder | What is in it |
|---|---|
| `Anicca/` | The app. `AniccaApp.swift` starts Firebase and shows the shared Compose screens from the Gradle module `:shared` full screen. Everything else is in `shared/src/iosMain/` |
| `KotlinMultiplatformLinkedPackage/` | Made by Gradle, do not edit. It links the Firebase iOS SDK and Google Sign-In into the app |
| `AniccaWidget/` | The home screen widget (SwiftUI and WidgetKit, as Apple requires) |
| `AniccaWidgetTests/` | Tests for the widget's day and streak rules, its words, and pictures of its four mockup states |
| `Anicca/InfoPlist.xcstrings` | The Photos permission question in all 33 languages. `Info.plist` lists the same languages under `CFBundleLocalizations`, so iOS shows its own screens in the app's language and Settings → Anicca has a Language row |
| `Sounds/` | The two bell sounds, copied into the app |
| `scripts/gen_widget_resources.py` | Writes the widget's colours and words from the Android sources |
| `scripts/add_sign_in_url_scheme.sh` | Build step: copies `REVERSED_CLIENT_ID` from `Anicca/GoogleService-Info.plist` into the built app, so Google's sign-in page can send the person back to the app |

Targets: `Anicca` (`com.dalmia.anicca`) and `AniccaWidget` (`com.dalmia.anicca.widget`), iPhone only, iOS 15 and later (the lowest the Firebase iOS SDK 13 and Xcode 27 support). Both are in the App Group `group.com.dalmia.anicca`.

## Firebase and Google sign-in

- `Anicca/GoogleService-Info.plist` is the iPhone app's Firebase file. It is not in git. Without it the app does not start.
- The Firebase iOS SDK and Google Sign-In come from `shared/build.gradle.kts` (the GitLive libraries and `swiftPMDependencies`). Do not add them in Xcode.
- The app's build runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode` first, which builds `Shared.framework`.
- After a change to the iPhone libraries in `shared/build.gradle.kts`, Gradle updates `KotlinMultiplatformLinkedPackage/` and `.swiftpm-locks/` at the repo root. Commit both.

## Build and test

There is no Apple Developer account yet, so builds are for the simulator only.

```bash
xcodebuild -project iosApp/iosApp.xcodeproj -scheme Anicca -destination 'platform=iOS Simulator,name=iPhone 17 Pro' build
```

Tests, with pictures of the widget in light and dark saved to a folder:

```bash
mkdir -p /tmp/widget-shots
TEST_RUNNER_SHOTS_DIR=/tmp/widget-shots xcodebuild -project iosApp/iosApp.xcodeproj -scheme Anicca -destination 'platform=iOS Simulator,name=iPhone 17 Pro' test
```

Compare the pictures with `design/mockups/iphone-widget/png/`.

## Try your branch on your iPhone, without a Mac

You need Write access to this repo and an invite to the app's team in App Store Connect (ask one of the code owners), and the TestFlight app on your iPhone. GitHub only emails about failed runs unless you untick **Only notify for failed workflows** under **GitHub → Settings → Notifications → Actions**.

1. Push your branch. On GitHub, open **Actions → ios-build → Run workflow**, type your branch name, and press **Run workflow**.
2. Wait for GitHub's email that the run finished, about 30 minutes. A green tick means the build is ready. The run's summary shows its build number.
3. Open TestFlight on your iPhone and update Anicca to that build number.

## The widget's colours and words

Do not edit `AniccaWidget/Palette.swift` or `AniccaWidget/Localizable.xcstrings` by hand. After a change to `design/system/tokens.json` or to the widget's Android strings, run from the repo root:

```bash
python3 iosApp/scripts/gen_widget_resources.py
```

It copies these Android strings, in every language under `app/src/main/res/values*/`: `home_app_name`, `widget_description`, `home_streak`, `home_streak_weeks`, `home_day_letters`, `widget_day_done`, `widget_day_not_done`.

## What the app writes for the widget

The widget cannot read Firestore. The app writes a small file into the App Group, and the widget reads it.

File: `widget.json` in the App Group container (`FileManager.containerURL(forSecurityApplicationGroupIdentifier: "group.com.dalmia.anicca")`).

```json
{
  "weekStart": "2026-12-21",
  "done": [true, true, false, false, false, false, false],
  "weeks": 6,
  "theme": "DEVICE",
  "language": "hi"
}
```

| Field | What it holds |
|---|---|
| `weekStart` | Monday of the current week, `yyyy-MM-dd`, on the phone's own date |
| `done` | 7 values, Monday first: whether that day has a sitting |
| `weeks` | The weekly streak, from the shared `weeklyStreak` |
| `theme` | Profile → Theme: `LIGHT`, `DARK` or `DEVICE` |
| `language` | The account's language, such as `hi`, for the widget's words and day letters. Left out when none is saved: the widget follows the phone's language |

When the app writes it:
- after any change to the sittings, to Profile → Theme or to the account's language, then it calls `WidgetCenter.shared.reloadAllTimelines()`
- on sign-out and account deletion, it deletes the file, so the widget shows no streak

Without the app, the widget moves on by itself at midnight:
- In the same week, today moves on and earlier days without a sitting turn grey.
- In the next week, no day is done yet. The streak stays if last week had a sitting, and goes to 0 if it did not.
- Two or more weeks later, the streak is 0.

With no file, the widget shows no streak and follows the phone's light or dark mode.
