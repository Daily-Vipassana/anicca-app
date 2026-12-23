Approved by Aman on 2026-12-23

# Mockups: iPhone message when Photos access is off

A sketch, not made from the design system: the message is iOS's own alert, so it looks the same as every other iPhone alert, in light and dark.

[Open the mockup](01-photos-access.html) · [png](png/01-photos-access.png). Aman chose the right-hand option, "Show a message".

## 1 · Save image on the share screen, after the person refused Photos access earlier

iOS asks for Photos only once. After a "Don't Allow", tapping Save image shows this alert instead of doing nothing:

- Title: Allow Photos access
- Message: To save images, let Anicca add to Photos in Settings
- Buttons: Not now (closes the alert), Open Settings (bold; opens Anicca's page in iPhone Settings, where the person can turn Photos on)

Also shown when Photos is blocked on the iPhone by Screen Time.

## Rules

- iPhone only. Android saves to the gallery without asking.
- The words follow the app's language (string ids `share_photos_off_title`, `share_photos_off_message`, `share_photos_not_now`, `share_photos_open_settings`).
- "Saved to Gallery" after a save stays as it is.
