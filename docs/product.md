# Product

## Why

Many old students stop practising after their 10-day course. This app makes daily sitting easy to start, satisfying to track, and hard to drop. It works like Strava does for runs, but there's no comparing with others.

## v1: personal tracking (Android only)

### Sign in
- One welcome screen. It has the app name, the line "Keep your Vipassana practice alive", and a "Continue with Google" button.
- One plain line at the bottom: "This is an unofficial app, not affiliated with Dhamma.org or the Vipassana Research Institute". This is the only place the disclaimer appears.

### Sit
- A silent timed sitting. No recordings.
- One switch, **Start with Anapana**:
  - on → Anapana 10 min · Vipassana 45 min · Metta 10 min
  - off → Vipassana 55 min · Metta 10 min
- Sounds: the full singing bowl at the start and when the sitting ends on its own; a soft bowl at each section change.

### Player
- Black screen. A large timer, with no label above it.
- Section rows:
  - finished: green tick
  - current: orange dot + progress bar
  - next: hollow ring + duration
- A "Skip to {next section}" button.
- Pause / Resume / Finish.
- **Time sat counts only the time actually played.** Skipped and paused time don't count.
- **Ending before 10 minutes** shows the sheet "End this sitting?" with three buttons:
  - Save sitting (orange)
  - Continue sitting
  - Delete sitting (red)

  The UI never mentions the 10-minute threshold.
- Playback continues with the screen off and has lock-screen controls.

### After a sitting
- One sitting screen with:
  - a sky picture (dawn or dusk by time of day)
  - "Morning Sitting", "Afternoon Sitting" (from noon), "Evening Sitting" (from 4 PM) or "Night Sitting" (8 PM to 4 AM)
  - an orange streak banner under the sky ("10 week streak") on the first sitting of each week
  - Time
  - the achievements it earned (e.g. "Longest sitting this month")
- Buttons: Share and Done.

### Home
- App name top-left, + (add a sitting by hand) and profile avatar top-right.
- Weekly streak card with a flame icon, "N week streak", and this week's day bubbles.
- Paused sitting card with Resume / Delete.
- Sitting cards: when, title, time, the same streak banner (smaller), sky strip, optional medal, and a Share row that opens the share image for that sitting.

### Streak
- **Strava rule:** at least one sitting in a calendar week keeps the streak alive.
- No goals and no "x of y" wording anywhere.
- Streak calendar: every week back to the first session (at least 12), view only.

### Home screen widget
- Weekly streak and this week's days, 4 × 1, follows the app theme. Tap opens the app.

### Add a sitting by hand
- Fields: date, start time, duration. Save is at the top right.

### Progress
- Four tabs: All time, Week, Month, Year. All time opens first.
- Week, Month and Year have a row to go back and forward one period at a time, from the first session to now.
- Every tab starts with the totals: total time, sessions, days and average. Week, Month and Year show a green arrow up or a red arrow down, with a percentage, against the whole period before.
- All time: the weekly streak card, hours per month and average session length since the first session.
- Week: time each day, hours per week, morning and evening, and time per practice (Anapana, Vipassana, Metta).
- Month: a calendar with each day shaded by time, hours per month, morning and evening, time per practice, and how many sessions fall in each length.
- Year: hours per year, this year's running total against last year's, and a small square for every day of the year, shaded by time.
- Nothing is drawn for days after today. Full rules: `design/mockups/progress/index.md`.

### Profile
- Google photo, name, email, logout.
- Morning and evening reminders. Each has an on/off switch; when on, a time button shows below it and opens a picker.
- Reminder copy:
  - "Your morning sitting": "One hour for yourself, before the day begins"
  - "Your evening sitting": "Close the day with an hour of stillness"
  - Sunday, if no sitting yet this week: "Keep your N week streak": "One sitting today keeps it going"
- Reminders don't fire if you have already sat in that slot.
- Data storage: one switch, "Store all meditation sessions only on the phone", off for everyone at first. Off, sessions are saved in the account in the cloud. On, they are saved only on this phone, and are lost if the person uninstalls the app or logs in on a new device. Each way asks to confirm first, then moves every session and deletes it from the old place. Both need a connection. The choice follows the account like the other settings; the sessions do not. Logging out hides the phone's sessions, and logging back in shows them again.
- Contribute, Logout and Delete account sit in the three-dots menu at the top right of Profile. Contribute opens https://dailyvipassana.org in the browser, where the WhatsApp community and the ways to help are. Logout and Delete account each ask to confirm first. Delete account deletes every sitting and the settings in the cloud, the account, and everything the app keeps on the phone, then shows the welcome screen. It needs a connection. Google confirms the account first.

### Share
- One share image (4:5) via the Android Sharesheet (`ACTION_SEND`), with a Save image option. Rules in `design/mockups/share-image/index.md`.
- A direct Instagram Stories integration is deferred, because it needs a Facebook App ID.

## Not in v1 (roadmap)

**Personal**
- Backup and restore
- Course and seva history (10-day, 20-day, …)
- Hindi and other languages
- Daily streaks
- Yearly recap

**Social**
- A feed that motivates rather than compares

**Finding sittings and courses**
- Group-sitting explorer (in person and online)
- Course finder chatbot
- Alerts when courses or registration open in chosen areas

**Platform**
- iPhone app

## Constraints

- Goenka-ji's recordings are VRI copyright, and the old-student terms forbid copying or sharing them. The app has none. Guided recordings come back only with VRI's written permission.
- The code is open source under the MIT Non-AI licence, with a public roadmap on GitHub Projects.
