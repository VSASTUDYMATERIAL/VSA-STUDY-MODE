# VSA Study Mode

VSA Study Mode is an Android focus app with a Hinglish dark interface. This phase implements a timer, stopwatch, 25+5 Pomodoro, strict sessions, user-selected app blocking, and best-effort blocking of YouTube Shorts and Instagram Reels. The existing prototype also has basic subject totals, daily goal, streak, and focus noise. Timer data and app selections remain on the device; the app requests no Internet permission.

## Permission explanation

App blocking is optional. Android Accessibility access lets the service identify the foreground app during a running focus session so it can display a full-screen block overlay. To recognize Shorts/Reels it checks the relevant visible Android view IDs while YouTube or Instagram is open. It does not collect or transmit screen text. Android shows this permission in Settings, and it can be disabled there at any time. Shorts/Reels detection depends on third-party app layouts and may need updates if those apps change.

## Build an APK

1. Install Android Studio (or JDK 17, Android SDK 35, and Gradle 8.9).
2. Open this project in Android Studio and allow Gradle sync.
3. Run **Build > Build Bundle(s) / APK(s) > Build APK(s)**, or run `gradle assembleDebug`.
4. Find the debug APK at `app/build/outputs/apk/debug/app-debug.apk`.
5. Install it on an Android device. Open VSA, read the permission explanation, choose apps, then enable **VSA app blocking** under Android **Settings > Accessibility**. Test blocking on a real device; a simulator may not have the same installed apps or accessibility behavior.

The GitHub Actions workflow also builds and uploads the unsigned debug APK as an artifact.

## Scope

This phase focuses on requested items 1–5. A weekly chart and Focus Rooms/leaderboard are not implemented. A release APK needs a signing key and should be tested on supported Android versions before distribution.
