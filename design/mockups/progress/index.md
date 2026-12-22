Approved by Aman on 2026-12-22

# Mockups: Progress, with All time, Week, Month and Year

Hand-written HTML (no canvas). Open any `.html` file in a browser. PNGs are previews of the same screens.

## 1 · All time

[Open flow](01-all-time.html)

- [After tapping Progress: All time opens first](png/01-AllTop.png)
- [After scrolling down](png/01-AllEnd.png)

## 2 · Week

[Open flow](02-week.html)

- [After tapping Week](png/02-WeekTop.png)
- [After scrolling down](png/02-WeekEnd.png)
- [After tapping the back arrow 3 times: a week across two months](png/02-WeekPast.png)

## 3 · Month

[Open flow](03-month.html)

- [After tapping Month](png/03-MonthTop.png)
- [After scrolling down](png/03-MonthMid.png)
- [At the bottom](png/03-MonthEnd.png)
- [After tapping the back arrow: last month](png/03-MonthPast.png)

## 4 · Year

[Open flow](04-year.html)

- [After tapping Year](png/04-YearTop.png)
- [After scrolling down](png/04-YearEnd.png)

## 5 · New person

[Open flow](05-new-person.html)

- [No sessions yet](png/05-Empty.png)
- [After the first session, on Week](png/05-FirstWeek.png)

## 6 · Big numbers

[Open flow](06-big-numbers.html)

- [Three years of practice](png/06-AllBig.png)

## Rules

**Tabs**
- All time, Week, Month, Year. All time is first and opens when Progress opens.

**Choosing a period (Week, Month, Year)**
- A row above the totals: ‹ on the left, the period's name in the middle, › on the right.
- Names: "Dec 21 - 27", "Nov 30 - Dec 6" for a week across two months, "Dec 28 - Jan 3" across two years, "December", and "2026". A month in an earlier year adds the year: "December 2025".
- › is hidden on the current period. ‹ is hidden on the period of the first session.

**Totals card (every tab)**
- "Total time" in large type, then Sessions, Days and Average, two to a row.
- Week, Month and Year: an arrow and a percentage next to each number, compared with the whole period before (all of last week, all of last month, all of last year). Green arrow up, red arrow down.
- No arrow when the period before had no sessions, or when the number is the same.
- All time has no arrows.

**All time**
- The streak card from Home. Its arrow opens the streak calendar.
- Hours per month and Average session length: one bar per month since the first session, an orange line through the top of each bar, the first and latest values at its ends, and the percentage from the first month to the latest.

**Week**
- Time each day: one bar per day with its time on top. A dashed line and a dark tag show the average time per day over the last 12 weeks.
- Hours per week: the last 12 weeks, with the average as the same dashed line and tag.
- Morning and evening: a dot for each day with a session before noon (sun) and from noon (moon).
- Time per practice: Anapana, Vipassana and Metta for the week.

**Month**
- Time each day: a calendar, each day shaded by time (Less to More). Today is outlined.
- Hours per month: the last 12 months, with the average tag.
- Morning and evening, Time per practice, as on Week.
- Session length: how many sessions fall in each length. Lengths with no sessions are hidden.

**Year**
- Hours per year: one bar per year, with the hours on top. No average line.
- Total time over the year: this year's running total against last year's.
- Time each day: a small square for every day of the year, shaded by time.

**Everywhere**
- Hours per week, Hours per month and Hours per year show only when at least 2 weeks, months or years have sessions.
- Nothing is drawn for days after today.
- Time per practice counts only sessions that saved their parts (timed in the app). It is hidden when a period has none.
- Times are written as "2h 40m", "37m", "181h".
- No "sit", "sat" or "sitting" in this screen's text.

**Later**
- A "Your patterns" card: [issue #94](https://github.com/Daily-Vipassana/anicca-app/issues/94).
