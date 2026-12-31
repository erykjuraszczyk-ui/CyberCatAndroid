# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v0.7 — Assistant AI Brain

- Optional OpenAI-compatible local model server.
- Offline command parser always handles supported phone and Tamagotchi actions first.
- Model receives only the current message and a short Tamagotchi/personality context.
- Model output is text-only; it cannot execute Android actions.
- Local AI is disabled by default; no cloud endpoint is supported.

## Previous milestones

- **v0.6 — Assistant Core:** Polish chat, offline commands, on-demand voice recognition and Polish TTS.
- **v0.5 — Personality & Memory:** five traits and a local memory of recent care actions.
- **v0.4 — Tamagotchi Core:** locally persisted needs, bond, XP and level.
- **v0.3 — Overlay Engine:** floating draggable cat with autonomous movement.
- **v0.2 — Emotion Core:** 32 canonical emotion identifiers.

## Build and installation

See:
- [Assistant AI Brain v0.7](docs/ASSISTANT_AI_BRAIN_V0.7.md)
- [Assistant Core v0.6](docs/ASSISTANT_CORE_V0.6.md)
- [Personality & Memory Core v0.5](docs/PERSONALITY_MEMORY_CORE_V0.5.md)

A successful GitHub Actions run publishes a CyberCatAndroid-debug artifact containing the APK.

## Technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17

## Privacy

Pet state and personality remain local. Chat transcript is session-only. Microphone starts only after explicit user action and permission. The optional local model connection is off by default, accepts only private LAN/loopback IPv4 endpoints, and sends only the current message plus gameplay context. No account, contact, SMS, location or accessibility permission is requested.
