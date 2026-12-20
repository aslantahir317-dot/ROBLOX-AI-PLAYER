# ROBLOX AI PLAYER

Android companion app for observing a Roblox game screen.

## Implemented
- Native Android app written in Java.
- Explicit Android MediaProjection consent before screen capture.
- Live preview of captured screen frames.
- On-device visual measurements: average brightness, color saturation, and frame-to-frame pixel change.
- Basic context-based hints generated from those measurements.
- Visible start and stop controls.
- No Roblox password, session cookie, or authentication token is requested.
- Captured frames are processed locally and are not uploaded.

## Important: current capability
This is an early visual-assistant build, **not an autonomous Roblox player**. The local analyzer does not understand game objects, enemies, inventory, maps, quests, or game rules. Its hints are generic and must not be treated as reliable gameplay decisions.

There is no embedded ChatGPT model, no cloud AI connection, and no automated character control. A real game-playing agent would need a suitable vision model, game-specific testing, and a permitted control interface. This project will not bypass Roblox protections, inject hidden inputs, or automate farming.

## Build
Open the `android/` folder in Android Studio, or run:

```sh
cd android
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions builds the debug APK on pushes to `main` and manual workflow dispatch. Download the `ROBLOX-AI-PLAYER-debug` artifact from the Actions run after a successful build.

## Privacy
Screen capture starts only after the Android system consent dialog. Stop capture from the app at any time. Frames stay on-device in this version.
