# iPhone app

The Xcode project for the iPhone app and its home screen widget. Open `iosApp.xcodeproj` in Xcode 26.

| Folder | What is in it |
|---|---|
| `Anicca/` | The app. For now it only shows its name. The shared Compose screens from the Gradle module `:shared` go in `AniccaApp.swift`, where the comment marks the spot |
| `AniccaWidget/` | The home screen widget (SwiftUI and WidgetKit, as Apple requires) |
| `AniccaWidgetTests/` | Tests for the widget's day and streak rules, its words, and pictures of its four mockup states |
| `Sounds/` | The two bowl sounds, copied into the app |
| `scripts/gen_widget_resources.py` | Writes the widget's colours and words from the Android sources |

Targets: `Anicca` (`com.dalmia.anicca`) and `AniccaWidget` (`com.dalmia.anicca.widget`), iPhone only, iOS 14 and later (the lowest Compose Multiplatform 1.13 supports). Both are in the App Group `group.com.dalmia.anicca`.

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
  "theme": "DEVICE"
}
```

| Field | What it holds |
|---|---|
| `weekStart` | Monday of the current week, `yyyy-MM-dd`, on the phone's own date |
| `done` | 7 values, Monday first: whether that day has a sitting |
| `weeks` | The weekly streak, from the shared `weeklyStreak` |
| `theme` | Profile → Theme: `LIGHT`, `DARK` or `DEVICE` |

When the app writes it:
- after any change to the sittings or to Profile → Theme, then it calls `WidgetCenter.shared.reloadAllTimelines()`
- on sign-out and account deletion, it deletes the file, so the widget shows no streak

Without the app, the widget moves on by itself at midnight:
- In the same week, today moves on and earlier days without a sitting turn grey.
- In the next week, no day is done yet. The streak stays if last week had a sitting, and goes to 0 if it did not.
- Two or more weeks later, the streak is 0.

With no file, the widget shows no streak and follows the phone's light or dark mode.
