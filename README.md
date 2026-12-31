# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v0.9 — Autonomous Companion

- Local routine engine chooses low-frequency visual behaviors from time of day, Tamagotchi needs and personality.
- First autonomous reaction follows 90 seconds without direct interaction; further reactions are spaced 45–75 seconds apart.
- Autonomy can be disabled from the main screen.
- Routines do not consume Tamagotchi resources or execute Android actions.
- Personality traits evolve slowly from autonomous behavior, with a 15-minute throttle.
- Movement speed and idle/walk/run balance respond to energy and personality.
- Emotion transitions use a short scale/alpha animation.
- Manual Polish TTS adjusts speech rate and pitch to the last emotion; voice remains user-initiated.

## Previous milestones

- **v0.8 — Emotion-Aware AI:** 32 emotions, optional conversation memory and Tamagotchi backup import/export.
- **v0.7 — Assistant AI Brain:** optional OpenAI-compatible local model server.
- **v0.6 — Assistant Core:** Polish chat, offline commands, on-demand voice recognition and Polish TTS.
- **v0.5 — Personality & Memory:** five traits and a local memory of recent care actions.
- **v0.4 — Tamagotchi Core:** locally persisted needs, bond, XP and level.
- **v0.3 — Overlay Engine:** floating draggable cat with autonomous movement.
- **v0.2 — Emotion Core:** 32 canonical emotion identifiers.

## Build and installation

See:
- [Autonomous Companion v0.9](docs/AUTONOMOUS_COMPANION_V0.9.md)
- [Emotion-Aware AI v0.8](docs/EMOTION_AWARE_AI_V0.8.md)
- [Assistant AI Brain v0.7](docs/ASSISTANT_AI_BRAIN_V0.7.md)

A successful GitHub Actions run publishes a CyberCatAndroid-debug artifact containing the APK.

## Technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17
- versionCode 9 / versionName 0.9.0

## Privacy

The local model is disabled by default and supports only a user-configured private-LAN endpoint. Chat history persistence is opt-in. Autonomous routines run locally, pause with the screen off and require no additional permissions. Microphone starts only after explicit user action; no always-on listening is used. Backups exclude chat history and AI endpoint settings.
