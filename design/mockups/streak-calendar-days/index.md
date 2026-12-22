Approved by Aman on 2026-12-22: Option A

# Mockups: Streak calendar with morning and evening sessions

Hand-written HTML (no canvas). Open the `.html` file in a browser. PNGs are previews of the same screens.

## 1 · Pick a look for morning and evening

[Open flow](01-day-looks.html)

| Option | Light | Dark |
|---|---|---|
| A · Morning orange, evening black (white in dark), both half and half | [png](png/01-OptionALight.png) | [png](png/01-OptionADark.png) |
| B · Top half for morning, bottom half for evening, full for both | [png](png/01-OptionBLight.png) | [png](png/01-OptionBDark.png) |
| C · Sun for morning, moon for evening, both icons for both | [png](png/01-OptionCLight.png) | [png](png/01-OptionCDark.png) |
| D · Two small dots: left for morning, right for evening | [png](png/01-OptionDLight.png) | [png](png/01-OptionDDark.png) |

## 2 · Pick how to show the months

[Open flow](02-month-labels.html). Approved by Aman on 2026-12-22: Option A

| Option | Light | Dark |
|---|---|---|
| A · Short month name on the row where that month starts | [png](png/02-MonthALight.png) | [png](png/02-MonthADark.png) |
| B · A month heading above its weeks | [png](png/02-MonthBLight.png) | [png](png/02-MonthBDark.png) |
| C · The Monday's date on every row | [png](png/02-MonthCLight.png) | [png](png/02-MonthCDark.png) |

## 3 · A week split where a month starts

[Open flow](03-split-weeks.html). Approved by Aman on 2026-12-22

- [Light](png/03-SplitLight.png)
- [Dark](png/03-SplitDark.png)

## Rules

- The top uses the same orange fire as the home streak card, with "week streak" under it. The number is only in the fire (Aman, 2026-12-22).
- No small flame at the end of each week row.
- Every day with a session is drawn at one size.
- A session started before 12 noon is a morning session. From 12 noon on, it is an evening session.
- The month is named on the left of the row that holds its 1st ("Dec"), and on the oldest row. A month from an earlier year also gets the year ("Nov 2025").
- A week that holds a 1st, not on a Monday, is two rows: the new month from the 1st on top, then the old month up to its last day. The other days of each row are blank.
- Scrolling down goes back week by week to the week of the first session. With less history, it still shows 12 weeks.
