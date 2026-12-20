# ROBLOX AI PLAYER

Android companion app for observing a Roblox game screen with the user's explicit permission.

## Current functionality
- Native Android application (Java).
- Requests Android's official screen-capture consent before accessing the display.
- Captures a frame only while the user has started a capture session.
- Keeps capture local on the device; no Roblox password, cookie, or session token is requested.
- Provides a clear stop control.

## Important limitations
This repository does **not** currently contain an autonomous Roblox-playing agent. It does not inject input, automate farming, bypass Roblox protections, or interact with Roblox servers. Screen capture is the first building block for a visual assistant that can explain what it sees and suggest actions while the player remains in control.

AI analysis and game-specific decision support are not implemented yet.

## Build
Open the `android/` directory in Android Studio, or build it with a compatible Android Gradle Plugin installation:

```sh
cd android
gradle assembleDebug
```

Install the generated APK from `app/build/outputs/apk/debug/app-debug.apk`.

## Privacy
Screen capture starts only after the Android system consent dialog. Stop capture from the app at any time. Captured frames are held in app memory and are not uploaded.
