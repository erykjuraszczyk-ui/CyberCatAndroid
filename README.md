# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v1.3 — Interactive Cyber Cat

- Single tap pets the cat and triggers a short greeting animation.
- Double tap starts a playful reaction and records a PLAY care action.
- Long press triggers a gentle stretch/cuddle reaction and records a PET care action.
- Dragging remains direct manipulation; a quick release swipe sends the cat running a short distance in the swipe direction.
- Speech bubbles are drawn inside the existing overlay view and disappear automatically.
- Greeting, play, stretch and rest poses animate the head, tail, torso and front paws.
- Existing full-screen 2D roaming, safe display bounds, emotion sprites, personality and Tamagotchi persistence remain.
- Gestures take priority over autonomous motion. No new permissions or background sensors are added.

## Previous milestones

- **v1.2 — Living Motion & Full-Screen Roaming:** two-dimensional roaming and procedural body animation.
- **v1.1 — Sprite Emotion Engine:** importable 16-image emotion pack and emotion cross-fades.
- **v1.0 — Visual Evolution:** detailed plated renderer, neon seams, heterochromia and time-based movement.
- **v0.9 — Autonomous Companion:** local routines, personality-driven motion and autonomy toggle.
- **v0.8 — Emotion-Aware AI:** 32 emotions, optional conversation memory and Tamagotchi backup import/export.
- **v0.7 — Assistant AI Brain:** optional OpenAI-compatible local model server.
- **v0.6 — Assistant Core:** Polish chat, offline commands, on-demand voice recognition and Polish TTS.
- **v0.5 — Personality & Memory:** five traits and a local memory of recent care actions.
- **v0.4 — Tamagotchi Core:** locally persisted needs, bond, XP and level.
- **v0.3 — Overlay Engine:** floating draggable cat with autonomous movement.
- **v0.2 — Emotion Core:** 32 canonical emotion identifiers.

## Gestures

- **Tap:** pet and greet.
- **Double tap:** play.
- **Long press:** gentle cuddle/stretch reaction.
- **Drag + quick release:** the cat chases forward in the swipe direction.
- Speech bubbles provide brief visual feedback. Direct drag remains available at all times.

## Build and installation

See [Interactive Cyber Cat v1.3](docs/INTERACTIVE_CYBER_CAT_V1.3.md), [Full-Screen Roaming v1.2](docs/FULL_SCREEN_ROAMING_V1.2.md) and [Sprite Emotion Engine v1.1](docs/SPRITE_EMOTION_ENGINE_V1.1.md).

## Technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17
- versionCode 13 / versionName 1.3.0

## Privacy

The local model is disabled by default and supports only a user-configured private-LAN endpoint. Chat history persistence is opt-in. Autonomous routines run locally, pause with the screen off and require no additional permissions. Roaming is local, uses no sensors or location and can be disabled. Sprite packs are imported through Android's file picker into app-private storage. Gestures and speech bubbles are processed locally. Microphone starts only after explicit user action; no always-on listening is used. Backups exclude chat history and AI endpoint settings.
