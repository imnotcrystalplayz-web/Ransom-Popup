# RANSOM.exe

An Android visual simulation inspired by the Ransom encounter. The overlay starts only after the user presses **START RANSOM** and grants Android's overlay permission. It does not take focus or intercept touches; the underlying app remains usable. Closing the app from Android Recents stops the service and removes the overlay.

## Open the project

Open this repository in Android Studio and let Gradle sync. Build and install the app on an Android device.

## Encounter sequence

1. Show `ransom_appear.png` and play `R4NS0M_CAUGHT_YOU.mp3`.
2. After 0.5 seconds, show `ransom_stop_sign.png` for a short beat.
3. Show `ransom_caught_you.png`, then start `R4NS0M.mp3` and the user-selected countdown.
4. Randomly show `popup_1.png` through `popup_5.png`. Each popup is temporary.
5. Keep `encryption_popup.png` fixed and visible throughout the ransom phase.
6. End when the countdown reaches zero or `R4NS0M.mp3` finishes.
7. Show `ransom_caught_you.png` again and play `ransom_TIMES_UP.mp3`.
8. When the times-up audio finishes, show `success_screen.png`.

The default countdown is 90 seconds; the user can choose 1–3600 seconds.

## Asset locations

- `app/src/main/assets/images/` — encounter images
- `app/src/main/assets/audio/` — sound files

The source assets remain in `assets/popups/` and at the repository root for reference.
