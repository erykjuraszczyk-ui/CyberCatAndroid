# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v1.1 — Sprite Emotion Engine

- Importable pack of 16 transparent PNG character expressions with an in-app ZIP picker.
- The 32 canonical emotions map to the closest matching artwork in the pack.
- Emotion changes cross-fade between character illustrations.
- Time-based breathing, sway and walk/run bounce remain active.
- Imported art is kept in app-private storage; no broad storage permission is requested.
- The detailed Canvas renderer remains the automatic fallback when no sprite pack is installed.

## Previous milestones

- **v1.0 — Visual Evolution:** detailed plated renderer, neon seams, heterochromia and time-based movement.
- **v0.9 — Autonomous Companion:** local routines, personality-driven motion and autonomy toggle.
- **v0.8 — Emotion-Aware AI:** 32 emotions, optional conversation memory and Tamagotchi backup import/export.
- **v0.7 — Assistant AI Brain:** optional OpenAI-compatible local model server.
- **v0.6 — Assistant Core:** Polish chat, offline commands, on-demand voice recognition and Polish TTS.
- **v0.5 — Personality & Memory:** five traits and a local memory of recent care actions.
- **v0.4 — Tamagotchi Core:** locally persisted needs, bond, XP and level.
- **v0.3 — Overlay Engine:** floating draggable cat with autonomous movement.
- **v0.2 — Emotion Core:** 32 canonical emotion identifiers.

## Build and installation

See the Sprite Emotion Engine v1.1 and Visual Evolution v1.0 documentation.

Download the optional CyberCat-SpritePack-v1.zip from this project conversation, open Cyber Cat settings and choose **Importuj paczkę grafik Cyber Kotka (ZIP)**.

## Technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17
- versionCode 11 / versionName 1.1.0

## Privacy

The local model is disabled by default and supports only a user-configured private-LAN endpoint. Chat history persistence is opt-in. Autonomous routines run locally, pause with the screen off and require no additional permissions. Sprite packs are imported through Android's file picker into app-private storage. Microphone starts only after explicit user action; no always-on listening is used. Backups exclude chat history and AI endpoint settings.
