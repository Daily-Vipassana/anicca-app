# Anicca design system

This page describes how every Anicca screen looks and reads. It sits alongside three other places:

- **Values:** `tokens.json`. Code mirrors them in `ui.theme`.
- **Pictures:** `assets/`.
- **Approved screens:** `../mockups/v1/`. Open `index.html` in any browser.

If this page and a mockup disagree, the approved mockup wins, and this page gets fixed in the same PR.

## 1. Principles

1. **Strava-like and flat**
   - White cards on a warm light grey. Hairlines separate things, not shadows.
   - The one exception: session cards on Home are raised with a soft shadow, so they read as something to tap.
   - One 4 px corner radius for every rectangle.
   - Anything round (switches, dots, avatars, big buttons) is fully round.
2. **One accent:** orange `#FC5200`.
   - Use it only for the next thing to tap and for "your progress": the Sit button, primary buttons, the current section, the streak flame, the latest bar on Progress charts, switches that are on.
   - Never use orange for decoration.
3. **Black for sitting:** the Sit and player screens are pure black with white text. This keeps them calm in a dark room and saves battery on OLED.
   - **Dark theme:** every light screen also has a dark grey version (`color.night` in `tokens.json`). The Sit and player screens stay black in both themes, and so does the share image.
4. **High contrast only**
   - Text on light screens is always ink `#21211F`. There is no grey secondary text.
   - On black, text is white. The one exception is `#D6D5D0` for paused time.
5. **Very few words**
   - Say only what the user needs to act.
   - One-liners have no full stop.
   - Write numbers out with units: "6 weeks", "1h 0m", never "6 WK".
6. **Never expose logic.** Don't explain rules in the UI. For example, the 10-minute rule shows up only as an "End this sitting?" sheet with Save / Continue / Delete.
7. **Status is an icon, not a word**
   - Done: green tick.
   - Skipped: ring with a skip mark.
   - Playing: orange dot.
   - Still to come: hollow ring.
8. **Hick's Law:** one obvious next step per screen.
   - Home has one Sit button.
   - Sit has two switches and Start.
   - A sheet has at most three choices, with the safe one in the middle.
9. **Fitts's Law**
   - Every tap target is at least 44 × 44 px.
   - The main action is big and near the thumb: a round 64 px Sit button with the word inside, 88 px player buttons, full-width bottom buttons.
10. **Hook model**
    - Trigger: a morning or evening reminder.
    - Action: one tap to Sit.
    - Variable reward: a new sky picture every sitting, and a medal card now and then.
    - Investment: the streak flame and calendar grow.
    - Rewards stay quiet: petals fall once, for about 3 seconds, right after a sitting is saved (timed or added by hand). No sound, no extra celebration screen.
11. **Unofficial disclaimer:** shown once, as one plain line on the welcome screen, and nowhere else.

## 2. Tokens

The full list, with Kotlin names, is in `tokens.json`. These are the main ones.

| Token | Value | Kotlin | Use |
|---|---|---|---|
| accent | `#FC5200` | `AppColors.Accent` | Primary action, progress, streak |
| accentText | `#C2410C` | `AppColors.AccentText` | Orange text on white (readable) |
| ink | `#21211F` | `AppColors.Ink` | All text and icons on light screens |
| inkSoft | `#43423F` | `AppColors.InkSoft` | Avatar, diya base, near hill (not text) |
| surface | `#FFFFFF` | `AppColors.Surface` | Cards, bars, sheets |
| background | `#F2F1EE` | `AppColors.Background` | Light screen background |
| hairline | `#E0E0DE` | `AppColors.Hairline` | Dividers on light |
| night.background / surface | `#1C1C1A` / `#2A2927` | `NightPalette.background` / `surface` | Dark theme: screen and cards |
| night.ink / hairline | `#FFFFFF` / `#3D3C39` | `NightPalette.ink` / `hairline` | Dark theme: text, dividers |
| dark.background | `#000000` | `AppColors.DarkBackground` | Sit and player |
| dark.hairline | `#33322F` | `AppColors.DarkHairline` | Dividers and tracks on black |
| dark.textDim | `#D6D5D0` | `AppColors.DarkTextDim` | Paused time only |
| status.done | `#22A35A` | `AppColors.Done` | Green tick, the up arrow on Progress |
| status.destructive | `#B42318` | `AppColors.Destructive` | Red fills with white text: Delete in a confirm dialog, the sign-in error, the down arrow on Progress |
| status.destructiveText | `#B42318` (dark theme `#F97066`) | `AppColors.DestructiveText` | Red text and the bin icon |
| chart.heat1 … heat4 | `#FDC3A6`, `#FDA97F`, `#FC5200`, `#C9502B` | `AppColors.Heat1` … `Heat4` | Day shades on the Progress calendar and year grid. A day with no time uses `hairlineFaint` |
| medal.fill / border | `#FFF4D6` / `#E8B12C` | `AppColors.MedalFill` / `MedalBorder` | Achievement card |

**Type:** Inter, bundled in `assets/fonts/` (SIL OFL). Numbers that change (timers, durations, counts) use tabular figures.

| Style | Size / weight | Kotlin | Use |
|---|---|---|---|
| timerHero | 88 / 600, −2 tracking | `AppType.TimerHero` | Time sat on the player |
| statHero | 40 / 600 | `AppType.StatHero` | Sitting screen and share card numbers |
| wordmark | 40 / 700 | `AppType.Wordmark` | App name on the welcome screen |
| screenTitle | 30 / 700 | `AppType.ScreenTitle` | Sitting title |
| stat | 24 / 600 | `AppType.Stat` | Card time, Progress numbers |
| sheetTitle | 22 / 700 | `AppType.SheetTitle` | Sheet titles |
| cardTitle | 19 / 700 | `AppType.CardTitle` | Card titles |
| sectionName | 18 / 500 (700 current) | `AppType.SectionName` | Player rows |
| title | 17 / 600 | `AppType.Title` | Bar titles, row labels, buttons |
| body | 16 / 400 | `AppType.Body` | Body |
| label | 15 / 500 | `AppType.Label` | Row values |
| meta | 14 / 500 | `AppType.Meta` | "Today at 6:02 AM" |
| caption | 12 / 400 | `AppType.Caption` | Day letters, stat labels |
| tab | 11 / 600 | `AppType.Tab` | Bottom bar |

**Spacing:** a 4 px grid (`AppSpace.XS` 4 … `XXL` 32).
- Cards: 8 px gap and side margin, 16 px padding.
- Screen padding: 16 px.

**Radius:** `AppShape.Base` = 4 px for everything rectangular. Round items use `AppShape.Pill`.

**Elevation:** none, except session cards on Home, which use `card` (3 px) for a soft shadow. Sheets sit on a scrim (`rgba(0,0,0,.6)` over black, `.45` over light screens).

## 3. Components

Each component lists where it appears in the v1 mockups (`../mockups/v1/`).

**Top bar (light)**
- White. Small diya plus the app name on the left; `+` and the avatar on the right.
- **When:** Home only.
- **Mockups:** 02, F2Home.

**Streak card**
- White card, one row:
  - the week fire (`assets/icons/week-fire.svg`, orange, grey with no streak) with the week count inside and "Weeks" under it ("Week" for 1),
  - 7 day circles of one size (`assets/icons/day-*.svg`): orange with a white tick when done, grey filled when missed, a grey ring with the date for days still to come. Today is an orange ring with the date until done, then the tick circle with an extra orange ring. Today's letter is bold.
  - an arrow on the right.
- Tapping it opens the streak calendar.
- **When:** top of Home, always, and on Progress.
- **Rule:** any sitting in a week keeps the streak. There are no goals.
- **Mockups:** `design/mockups/home-widget/` (2 · Home streak card).

**Home screen widget**
- The same row as the streak card, without the arrow, plus the small Anicca lamp logo in the top-right corner.
- Size 4 × 1, not resizable.
- 16 px corners like other Android widgets (the one exception to 4 px).
- Tap opens the app. Follows Profile → Theme.
- **Mockups:** `design/mockups/home-widget/`.

**Streak banner**
- Orange (`accent`), the white fire icon (`assets/icons/streak-fire.svg`) and white bold text: "N week streak", always in weeks ("52 week streak", not years).
- **Sitting screen:** full width, directly under the sky. **Home card:** a small 4 px banner inside the card, above Achievements. **Share image:** a full-width strip along the bottom edge.
- **When, sitting screen and Home card:** on the first sitting of each week (earliest first), with the weekly streak at that week. Counted only from sittings up to that week, so later sittings never change it.
- **When, share image:** on every sitting, with the weekly streak at that sitting.
- **Mockups:** `design/mockups/streak-banner/`.

**Sitting card**
- White card with:
  - the title first (`cardTitle`), then the when-line under it (`caption`, ink), and the time on the right (`stat`),
  - a 96 px sky strip below: dawn for morning sittings, dusk for evening ones (`assets/illustrations/sky-strip-*.svg`),
  - optionally, a medal row under the strip,
  - a ⋯ button (44 px touch area) at the top right, above the time. It opens a small menu: Edit (pencil, ink) and Delete (bin, `#B42318`). The menu is white with a 1 px hairline border, 4 px radius and no shadow.
- The card is raised (elevation `card`). Tapping anywhere on it, except ⋯ and Share, opens the session screen, without the falling petals.
- **When:** the Home feed, one card per sitting, newest first.
  - for a session tracked in-app, a stats row under the title: Duration, then the minutes of each part sat (Anapana, Vipassana, Metta), side by side with hairlines between them. A skipped part is left out. A session added manually, or saved before parts were recorded, shows Duration alone,
- Nothing else goes on the card: no "skipped" notes.

**Medal card**
- `#FFF4D6` fill, 1 px `#E8B12C` border, 4 px radius, the medal icon and one line (e.g. "Longest sitting this month").
- **When:** only for a real achievement, on the sitting screen and its Home card. It's rare by design, because it is the variable reward.
- 1st, 2nd and 3rd use the badge from the sensai leaderboard: a thick ring, a lighter centre, the number and a ribbon below
  - Sitting screen: the whole badge, ribbon included
  - Home card and share image: the round part only, the same size as the other badges
- **Mockups:** `design/mockups/home-card-medals/`.

**Streak calendar**
- The week fire from the streak card at twice the size, with "week streak" under it. The number is only in the fire.
- One row per week, Monday to Sunday, this week at the top. A day with a session is one circle of one size: orange for morning (before 12 noon), ink for evening, left half orange and right half ink for both. Other days are a small dot.
- The month is named on the left of the row that holds its 1st, and on the oldest row, with the year for an earlier year ("Nov 2025").
- A week that holds a 1st, not on a Monday, is two rows: the new month from the 1st, then the old month up to its last day.
- Goes back to the week of the first session, at least 12 weeks.
- View only.
- **Mockups:** 07, F7Calendar, `design/mockups/streak-calendar-days/`.

**Sit screen (switch rows)**
- Black screen, title "Sit · English only".
- Two rows, each a label with a switch on the right: "Start with Anapana", "Brief instructions only".
- An 88 px orange START circle.
- The two switches pick 1 of the 4 recordings. Never show the 4 recordings as a list.

**Chapter row (player)**
- Each row has a 24 px status icon, the section name (bold when current), and on the right either the time or "elapsed / total".
- States:
  - **Done:** green circle with a white tick (`assets/icons/section-done.svg`).
  - **Skipped:** white ring with a skip mark (`section-skipped.svg`). This icon is still an open question for the code owners; check before reusing it.
  - **Current:** orange dot plus a 3 px progress bar under the name (`section-current.svg`).
  - **Next:** hollow white ring plus the duration (`section-next.svg`).

**Player controls**
- **Playing:** "Skip to {next}" as an outlined button (`#5A5954` border) above an 88 px orange pause circle.
- **Paused:** two 88 px circles: RESUME (orange) and FINISH (white outline). The time turns `#D6D5D0` and the header says "Paused".
- **Saving:** one 88 px circle in the centre, the FINISH outline with a white 24 px spinner. RESUME and the down arrow are gone.

**Buttons**
- **Primary:** orange fill, white `title` text, 52–56 px high, 4 px radius, full width at the bottom of a screen or sheet.
- **Secondary:** white or transparent, 1 px ink border, ink text. Example: Share next to Done.
- **Destructive:** a text-only button in `destructiveText` (`#B42318`, `#F97066` in the dark theme). Example: "Delete sitting".
- **Destructive confirm:** in a confirm dialog only, a `#B42318` filled button with white text, 4 px radius, next to an ink text Cancel. Example: "Delete this sitting?".
- **Text action on white:** `#C2410C` text. Example: Save in the add form.
- Order: primary first. In sheets, the safe choice goes in the middle.
- **Busy:** a white 24 px spinner replaces the words while the action runs, and the button keeps its size. Example: Continue with Google while signing in.

**Error message**
- A `#B42318` box at the top of the screen, white semibold `body` text, centred, 4 px radius. It goes away after 4 seconds or when the person tries again.
- **Example:** "Could not sign in, try again" on the welcome screen.

**Bottom sheet**
- White, top corners 4 px, 24/16/32 px padding, on a scrim.
- The title in `sheetTitle`, then up to 3 stacked full-width buttons.
- **Examples:** "End this sitting?" (Save / Continue / Delete); the reminder time picker.

**Bottom bar**
- White, with a hairline on top.
- Tabs: Home, a round 64 px orange circle with "Sit" written inside (no icon), Progress.
- These three tabs are what the app has. There is no You tab. Row 09 of the mockups shows the three options (A, B, C) that were compared.

**Form rows (add a sitting)**
- White rows split by hairlines: label on the left, value on the right (e.g. Date / Start time / Duration).
- The top bar has ✕ on the left, the title in the middle and Save (`accentText`) on the right.
- The same form edits a past sitting, titled "Edit sitting" and filled in with that sitting.

**Reminder rows (profile)**
- Each row has the name and a switch. The time button ("6:00 AM ▾") appears below it only when the switch is on.
- Tapping the time opens the picker sheet.

**Notification**
- Android draws the real notification. Write the content like this:
  - small white diya (flame and base) on orange,
  - title: "Your morning sitting" / "Your evening sitting" / "Keep your 6 week streak",
  - one line of body text with no full stop.
- **Mockups:** row 10.

**Share card**
- One 4:5 image (1080 × 1350): a gradient by time of day (deep green for a gold longest medal), a sun/moon circle top left, the diya and "Anicca" top right, then "Morning Vipassana", the time and any achievements in white, and the streak banner along the bottom edge. Rules: `design/mockups/share-image/index.md`.
- Below the card: Share (primary, opens the Android Sharesheet) and Save image (secondary).

**Sky hero (sitting screen)**
- A 300 px dawn or dusk illustration with round white back and share buttons on top. It is the "map" of a sitting (`assets/illustrations/sky-dawn.svg`, `sky-dusk.svg`).

**Part split (sitting screen)**
- Under Time: one 12 px bar split by the time in each part, then a row per part (a colour square, the part name, its time), with hairlines between rows.
- Part colours: Anapana `chart.barPast`, Vipassana `accent`, Metta `inkSoft`. A part with no time is left out.
- **When:** a timed sitting with part times. A sitting added by hand, or saved before part times were kept, shows nothing here.

**Progress**
- Four tabs at the top: All time, Week, Month, Year. All time opens first.
- **Period row** (Week, Month, Year): ‹ on the left, the period's name in the middle, › on the right.
  - Names: "Dec 21 - 27", "Nov 30 - Dec 6" for a week across two months, "Dec 28 - Jan 3" across two years, "December", "2026". A month in an earlier year adds the year: "December 2025".
  - › is hidden on the current period. ‹ is hidden on the period of the first session.
- **Totals card** (every tab): "Total time" in large type, then Sessions, Days and Average, two to a row.
  - Week, Month and Year: an arrow and a percentage next to each number, compared with the whole period before. Arrows: a white arrow in a green circle (`status.done`) for up, a white arrow in a red circle (`status.destructive`) for down.
  - No arrow when the period before had no sessions, or when the number is the same. All time has no arrows.
- **All time:**
  - The streak card from Home. Its arrow opens the streak calendar.
  - Hours per month and Average session length: each has one bar per month since the first session, an orange line through the top of each bar, the first and latest values at its ends, and the percentage from the first month to the latest.
- **Week:**
  - Time each day: one bar per day with its time on top. A dashed line and a dark tag show the average time on the days with a session over the last 12 weeks.
  - Hours per week: the last 12 weeks, with the same dashed line and tag.
  - Morning and evening: a dot for each day with a session before noon (sun) and from noon (moon).
  - Time per practice: Anapana, Vipassana and Metta for the week, in the part colours.
- **Month:**
  - Time each day: a calendar, each day shaded by time, with a Less to More key. Today is outlined.
  - Hours per month: the last 12 months, with the average tag.
  - Morning and evening, and Time per practice, as on Week.
  - Session length: how many sessions fall in each length. Lengths with no sessions are hidden.
- **Year:**
  - Hours per year: one bar per year, with the hours on top. No average line.
  - Total time over the year: this year's running total against last year's.
  - Time each day: a small square for every day of the year, shaded by time.
- **Day shades:** no time `hairlineFaint`, under 45m `heat1`, 45m to 1h 15m `heat2`, 1h 15m to 2h `heat3`, 2h or more `heat4`.
- **Everywhere:**
  - Hours per week, month and year show only when at least 2 weeks, months or years have sessions.
  - Nothing is drawn for days after today.
  - Time per practice counts only sessions timed in the app. A part under a minute is left out. The card is hidden when a period has none.
  - Times are written as "2h 40m", "37m", "181h".
  - A bar's time label is left out under a minute.
- **Mockups:** `design/mockups/progress/`.

## 4. Assets

| File | What |
|---|---|
| `assets/icons/logo-diya.svg` | App mark: flame and diya base |
| `assets/icons/week-fire.svg` | Week fire with the number (streak card, widget), tinted orange or grey |
| `assets/icons/day-done.svg`, `day-done-today.svg`, `day-ring.svg`, `day-missed.svg` | Day circles in the streak card and widget |
| `assets/icons/streak-fire.svg` | Fire on the streak banner |
| `assets/icons/notification-diya.svg` | White diya (flame and base) for the notification |
| `assets/icons/medal.svg` | Gold medal |
| `assets/icons/section-*.svg` | Done / skipped / current / next |
| `assets/icons/{play,pause,skip-next,add,close,back,chevron-*,share,home,progress,more,edit,delete}.svg` | UI icons. Stroke icons use `currentColor` |
| `assets/illustrations/sky-{dawn,dusk}.svg` | 390 × 300 hero |
| `assets/illustrations/sky-strip-{dawn,dusk}.svg` | 374 × 96 card strip |
| `assets/fonts/` | Inter variable font (SIL OFL, licence included) |

In the app, import SVGs as Android vector drawables (Android Studio: New → Vector Asset → Local file) and keep the same names in snake_case. For example, `logo-diya.svg` becomes `ic_logo_diya`.

## 5. Copy rules (checklist)

- [ ] As few words as possible. Could a word go? Remove it.
- [ ] No full stop on one-line text: titles, buttons, notifications, sub-lines.
- [ ] No internal rules, thresholds or implementation words ("sections", "logic", "10 minutes").
- [ ] Units written out: "6 weeks", "45 min", "1h 0m".
- [ ] "Vipassana" appears where the user needs context (welcome tagline). No other branding.
- [ ] Sentence case. Only START, RESUME and FINISH are in capitals.
