Approved by Aman on 2026-12-22

# Mockups: Show the weekly streak as its own orange banner

Hand-written HTML (no canvas). Open the `.html` file in a browser. PNGs are previews of the same screens.

## 1 · Streak banner

[Open flow](01-streak-banner.html)

- [Icon options: A, "Fire", was chosen](png/01-AIcons.png)
- [Home: a small banner inside the session card, above Achievements](png/01-AHome.png)
- [Sitting screen: first sitting of a 10th week, the banner under the sky](png/01-ASitOne.png)
- [Sitting screen: first sitting of the 52nd week, no achievements](png/01-ASitYear.png)
- [Sitting screen: any other sitting, no banner and no Streak number](png/01-ASitNone.png)
- [Share image: the banner along the bottom, achievements above it](png/01-AShareFive.png)
- [Share image: one achievement and the banner](png/01-AShareOne.png)

## Rules

- A sitting gets the banner when it is the first sitting of its Monday-to-Sunday week, and the weekly streak at that week reaches 4, 10 or 25 weeks, or any multiple of 52.
- "First" means the earliest by start time. If it is deleted, the next one that week gets the banner. A sitting added by hand earlier in the week takes it.
- The streak is counted only from sittings up to that week, so later sittings never change an old banner.
- Text: "4 week streak", "10 week streak", "25 week streak", then "1 year streak", "2 year streak" and so on.
- Orange banner, the white fire icon, white bold text.
- Sitting screen: full width, directly under the sky. The Streak number next to Time is gone.
- Home card: a small banner with 4 px corners, above Achievements. The streak card at the top of Home does not change.
- Share image: a full-width strip along the bottom edge, below the achievements, on every sitting, not only milestones: "6 week streak", "1 year streak". It replaces the "🔥 N week streak" line. No sitting's image turns gold any more. (Aman, 2026-12-22: the share image shows the streak the same way on every sitting.)
