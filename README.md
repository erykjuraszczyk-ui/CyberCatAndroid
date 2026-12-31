# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v1.0 — Visual Evolution & Smooth Motion

- Detailed cyber-cat renderer: plated dark shell, cyan/magenta neon accents, amber/pink eyes, ear modules, chest emblem and segmented tail.
- Overlay size increased to 156dp for a clearer home-screen character.
- Time-based breathing, body sway, ear twitch, tail motion and blinking.
- Walk/run poses use distinct cadence and movement amplitude.
- 32-emotion bitmap loading remains supported; Canvas renderer is used when an emotion asset is unavailable.
- No new permissions, sensors, network calls or background microphone use.

## Previous milestones

- **v0.9 — Autonomous Companion:** local routines, personality-driven motion and autonomy toggle.
- **v0.8 — Emotion-Aware AI:** 32 emotions, optional conversation memory and Tamagotchi backup import/export.
- **v0.7 — Assistant AI Brain:** optional OpenAI-compatible local model server.
- **v0.6 — Assistant Core:** Polish chat, offline commands, on-demand voice recognition and Polish TTS.
- **v0.5 — Personality & Memory:** five traits and a local memory of recent care actions.
- **v0.4 — Tamagotchi Core:** locally persisted needs, bond, XP and level.
- **v0.3 — Overlay Engine:** floating draggable cat with autonomous movement.
- **v0.2 — Emotion Core:** 32 canonical emotion identifiers.

## Build and installation

See [Visual Evolution v1.0](docs/VISUAL_EVOLUTION_V1.0.md) and [Autonomous Companion v0.9](docs/AUTONOMOUS_COMPANION_V0.9.md).

A successful GitHub Actions run publishes a CyberCatAndroid-debug artifact containing the APK.

## Technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17
- versionCode 10 / versionName 1.0.0

## Privacy

The local model is disabled by default and supports only a user-configured private-LAN endpoint. Chat history persistence is opt-in. Autonomous routines run locally, pause with the screen off and require no additional permissions. Microphone starts only after explicit user action; no always-on listening is used. Backups exclude chat history and AI endpoint settings.
