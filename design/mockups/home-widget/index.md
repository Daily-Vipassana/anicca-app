Approved by Aman on 2026-12-22

# Mockups: Home screen widget with the weekly streak and this week's days

Hand-written HTML (no canvas). Open the `.html` file in a browser. PNGs are previews of the same screens.

## 1 · Home screen widget

[Open flow](01-home-widget.html)

| State | Light | Dark |
|---|---|---|
| Monday and Tuesday done, today is Tuesday | [png](png/01-WNormalLight.png) | [png](png/01-WNormalDark.png) |
| Monday done, nothing yet today | [png](png/01-WTodayLeftLight.png) | [png](png/01-WTodayLeftDark.png) |
| Monday morning, nothing yet this week | [png](png/01-WNewWeekLight.png) | [png](png/01-WNewWeekDark.png) |
| Sunday, 4 days done, 2 missed | [png](png/01-WMissedLight.png) | [png](png/01-WMissedDark.png) |
| No streak yet, or signed out | [png](png/01-WNoStreakLight.png) | [png](png/01-WNoStreakDark.png) |
| 104 week streak | [png](png/01-WBigLight.png) | [png](png/01-WBigDark.png) |

## Rules

- 4 cells wide, 2 tall, full width. It cannot be resized.
- The same flame and "N week streak" as the streak card at the top of Home.
- Days are circles of one size: orange with a white tick when done, a grey filled circle when missed, a grey ring for days still to come.
- Today and the days still to come show their date inside the ring (Aman, 2026-12-22).
- Today: an orange ring if nothing yet; when done, the orange tick circle gets an extra orange ring around it. Today's letter is bold.
- Tapping it opens the app on Home.
- Light or dark follows Profile → Theme.
- Updates when a session is saved, edited or deleted, at midnight, and on sign-out.
