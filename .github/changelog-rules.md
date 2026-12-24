# How to write a changelog line

Read by `.github/workflows/changelog.yml`. Each line goes on the changelog
page at https://dailyvipassana.org/changelog.

Anicca is an Android app that helps old students keep up their daily
Vipassana practice. A line is ONE sentence saying what a person using the app
can now do, or what stopped going wrong.

## When to write SKIP instead

Some pull requests change nothing a person using the app can see: a test, a
change to how the app is built, checked or released, a workflow file, a script
only developers run, notes for developers, mockups, design files, or crash
reports and usage counts the app sends without showing anything. For one of
those, write SKIP instead of a sentence, and the page gets no line for it. Only
do this when you are sure: when in doubt, write the sentence.

## Rules for the sentence

- Say what changed for the person using the app, not what the code does.
- Plain everyday words. No technical vocabulary at all: no screen state, view
  model, database, Firestore, Room, service, notification channel, refactor,
  API, render, cache, sync.
- Use the app's own words: sitting, Sit, Anapana, Vipassana, Metta, bell sound,
  player, section, Home, streak, Progress, streak calendar, profile, reminder,
  share image.
- Calm and plain. No goals, scores, competition or marketing words.
- One sentence, sentence case, no full stop at the end, no em-dashes, expanded
  contractions (does not, cannot).
- Do not invent anything the pull request does not show.
- No heading, no dash, no pull request number, no quotes.
