# ROBLOX AI PLAYER

An Android screen-observation companion for Roblox.

## Implemented
- Native Android app written in Java.
- Explicit Android MediaProjection consent before screen capture.
- Live screen-frame capture while the observation session is active.
- Displays the latest captured frame in the app preview.
- Visible start and stop controls.
- No Roblox password, session cookie, or authentication token is requested.
- Captured frames remain on-device; this version does not upload them.

## Not implemented yet
- No ChatGPT model is embedded in the APK. A hosted AI model would require a separately configured service and appropriate credentials.
- No visual AI understanding, game strategy engine, or autonomous gameplay is included yet.
- No automated farming, exploit, input injection, or bypass of Roblox protections.

The app is currently a screen-capture foundation, not a finished autonomous player. The user stays in control of the Roblox account and all in-game actions.

## Build
Open the `android/` folder in Android Studio, or run:

```sh
cd android
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

A GitHub Actions workflow also builds the debug APK on pushes to `main` and manual workflow dispatch. Download it from the workflow's Artifacts section after a successful run.

## Privacy
Screen capture begins only after the Android system consent dialog. Stop capture from the app at any time. Frames are processed locally and are not sent to a server.
