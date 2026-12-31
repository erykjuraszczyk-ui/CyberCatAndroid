# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v0.8 — Emotion-Aware AI

- All 32 canonical cat emotions can be selected by the AI response contract.
- Local phrase recognition provides simple emotion-aware replies while offline.
- Up to eight recent conversation turns support continuity during a session.
- Persistent chat memory is opt-in and disabled by default.
- Tamagotchi state and personality can be exported/imported as a validated JSON backup.
- Backup excludes conversation text and AI endpoint configuration.

## Previous milestones

- **v0.7 — Assistant AI Brain:** optional OpenAI-compatible local model server.
- **v0.6 — Assistant Core:** Polish chat, offline commands, on-demand voice recognition and Polish TTS.
- **v0.5 — Personality & Memory:** five traits and a local memory of recent care actions.
- **v0.4 — Tamagotchi Core:** locally persisted needs, bond, XP and level.
- **v0.3 — Overlay Engine:** floating draggable cat with autonomous movement.
- **v0.2 — Emotion Core:** 32 canonical emotion identifiers.

## Build and installation

See:
- [Emotion-Aware AI v0.8](docs/EMOTION_AWARE_AI_V0.8.md)
- [Assistant AI Brain v0.7](docs/ASSISTANT_AI_BRAIN_V0.7.md)

A successful GitHub Actions run publishes a CyberCatAndroid-debug artifact containing the APK.

## Technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17

## Privacy

The local model is disabled by default and supports only a user-configured private-LAN endpoint. Chat history stays in RAM for the current session; persistent chat memory is a separate opt-in and is stored in app-private preferences (not encrypted in this milestone). Backups exclude chat history and AI settings. Microphone starts only after explicit user action and permission.
