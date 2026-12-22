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
| 104 weeks | [png](png/01-WBigLight.png) | [png](png/01-WBigDark.png) |

## 2 · Home streak card

[Open flow](01-home-widget.html)

- [Light](png/02-HLight.png)
- [Dark](png/02-HDark.png)

## Rules

- Widget: 4 cells wide, 1 tall, one row. It cannot be resized. (Aman, 2026-12-22: two rows did not fit his home screen.)
- Widget and the streak card on Home and Progress share one look:
  - Left: an orange fire with the week count inside, and "Weeks" under it ("Week" for 1). Grey fire when there is no streak. Screen readers hear "6 week streak".
  - Then 7 day circles of one size: orange with a white tick when done, a grey filled circle when missed, a grey ring with the date for days still to come.
  - Today: an orange ring with the date until done; once done, the tick circle gets an extra orange ring. Today's letter is bold.
- Widget only: the small Anicca lamp logo in the top-right corner, 16 px corners like other Android widgets.
- Streak card only: the arrow on the right; tapping it opens the streak calendar. The calendar keeps the lamp flame.
- Tapping the widget opens the app.
- Light or dark follows Profile → Theme.
- The widget updates when a session is saved, edited or deleted, at midnight, and on sign-out.
