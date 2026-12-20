# ROBLOX AI PLAYER

A native Android app foundation for a multi-purpose assistant with a dedicated game-observation module.

## Current app modules

- **AI task hub:** accepts a task and routes it to a capability area.
- **Game observation:** Android MediaProjection consent, live screen preview, and on-device brightness / color / frame-change measurements.
- **Coding task route:** recognizes coding and app-building requests.
- **Research task route:** recognizes research and information lookup requests.
- **General assistant route:** accepts other requests.
- **Local task memory:** stores the last task and a simple task count in app-private SharedPreferences.
- **Privacy:** no Roblox password, session cookie, or authentication token is requested; captured frames are processed locally and are not uploaded.

## Important capability boundary

This is an extensible app foundation, **not yet a full autonomous AI**. The task router currently uses simple keyword classification. It is not a language model and does not generate full code, browse the internet, or provide human-level answers.

The game module currently measures visual changes only. It does not recognize game objects, enemies, inventory, maps, quests, or game rules, and it does not control a Roblox character. A real game-playing agent needs a capable vision model, game-specific evaluation, and a permitted, user-visible control interface. This project will not bypass Roblox protections, inject hidden inputs, or automate unattended farming.

No cloud AI provider or API key is configured in this version. A model provider should be added behind the AiCore boundary with clear user consent, safe key storage, and explicit privacy disclosure.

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
