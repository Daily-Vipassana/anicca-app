# Product

## Why

Many old students stop practising after their 10-day course. This app makes daily sitting easy to start, satisfying to track, and hard to drop. It works like Strava does for runs, but there's no comparing with others.

## v1: personal tracking (Android only)

### Sign in
- One welcome screen. It has the app name, the line "Keep your Vipassana practice alive", and a "Continue with Google" button.
- One plain line at the bottom: "This is an unofficial app, not affiliated with Dhamma.org or the Vipassana Research Institute". This is the only place the disclaimer appears.

### Sit
- English only, and the screen says so clearly.
- Two switches:
  - **Start with Anapana:** on → Anapana + Vipassana + Metta. Off → Vipassana + Metta.
  - **Brief instructions only:** on → short instructions at the start and end. Off → full guided.
- This gives 4 bundled recordings. Each has fixed section timestamps.

### Player
- Black screen. Large "TIME SAT" counter.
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
  - "Morning Sitting" or "Evening Sitting"
  - Time and Streak
  - an optional gold achievement card (e.g. "Longest sitting this month")
- Buttons: Share and Done.

### Home
- App name top-left, + (add a sitting by hand) and profile avatar top-right.
- Weekly streak card with a flame icon, "N week streak", and this week's day bubbles.
- Paused sitting card with Resume / Delete.
- Sitting cards: when, title, time, sky strip, optional medal.

### Streak
- **Strava rule:** at least one sitting in a calendar week keeps the streak alive.
- No goals and no "x of y" wording anywhere.
- Streak calendar: 12 weeks, view only.

### Add a sitting by hand
- Fields: date, start time, duration. Save is at the top right.

### Progress
- This week: time, sittings, days.
- A 12-week bar chart.
- All time: total time, sittings, average.

### Profile
- Google photo, name, email, log out.
- Morning and evening reminders. Each has an on/off switch; when on, a time button shows below it and opens a picker.
- Reminder copy:
  - "Your morning sitting": "One hour for yourself, before the day begins"
  - "Your evening sitting": "Close the day with an hour of stillness"
  - Sunday, if no sitting yet this week: "Keep your N week streak": "One sitting today keeps it going"
- Reminders don't fire if you have already sat in that slot.

### Share
- A share image via the Android Sharesheet (`ACTION_SEND`), in Story or Post format, with a Save image option.
- A direct Instagram Stories integration is deferred, because it needs a Facebook App ID.

## Not in v1 (roadmap)

**Personal**
- Backup and restore
- Course and seva history (10-day, 20-day, …)
- Hindi and other languages
- Home-screen widget (streak + minutes per day)
- Daily streaks and a heatmap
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

- The recordings are VRI copyright.
  - They are bundled only for personal use.
  - They are kept in the private media repo.
  - No public release until VRI/dhamma.org gives permission.
- The code is planned to be open source, with a public roadmap on GitHub Projects. The audio is never in the code repo.
