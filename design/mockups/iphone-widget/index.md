Approved by Aman on 2026-12-22

# Mockups: iPhone home screen widget with the weekly streak and this week's days

Hand-written HTML, made by `source/gen.py`. Open the `.html` file in a browser. PNGs are previews of the same screens.

Re-make after a change, from the repo root:

```bash
python3 design/mockups/iphone-widget/source/gen.py design/mockups/iphone-widget/01-iphone-widget.html
node design/mockups/iphone-widget/source/snap.mjs $PWD/design/mockups/iphone-widget/01-iphone-widget.html $PWD/design/tools
```

## 1 · iPhone home screen widget (medium size, 4 wide, 2 tall)

[Open flow](01-iphone-widget.html)

| State | Light | Dark |
|---|---|---|
| Monday and Tuesday done, today is Tuesday | [png](png/01-WNormalLight.png) | [png](png/01-WNormalDark.png) |
| Monday done, nothing yet today | [png](png/01-WTodayLeftLight.png) | [png](png/01-WTodayLeftDark.png) |
| No streak yet (new person), or signed out | [png](png/01-WNoStreakLight.png) | [png](png/01-WNoStreakDark.png) |
| 104 weeks | [png](png/01-WBigLight.png) | [png](png/01-WBigDark.png) |

## Rules

- Same content, words, icons and colours as the Android widget (`design/mockups/home-widget/`): the fire with the week count and "Weeks" ("Week" for 1), then 7 day circles with M T W T F S S under them.
- One line, the same as Android: the fire and "Weeks" on the left, the 7 days to their right. (Aman, 2026-12-22.)
- iPhone has no 4 × 1 size, so this is the medium size, with the one line in the middle.
- The small Anicca lamp logo in the top-right corner, the same as Android. (Aman, 2026-12-22.)
- Corners and the space around the edge come from the iPhone, not from us.
- Text is 12 to 15 points, never smaller.
- Signed out looks the same as no streak yet, as on Android.
- Screen readers hear "6 week streak", then "Monday, done", "Tuesday, not done" and so on, as on Android.
- Tapping the widget opens the app.
- Light or dark follows Profile → Theme.
- The widget gallery shows "Anicca" and "Your weekly streak and this week's days".
