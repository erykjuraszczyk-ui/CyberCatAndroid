# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v1.2 — Living Motion & Full-Screen Roaming

- The cat now walks in two dimensions across the usable phone display, not only left and right.
- Randomized local waypoints take it to different heights; it walks, occasionally runs, pauses and turns around.
- The roaming area is recalculated periodically and respects the status bar, navigation bar and display cutouts.
- Full-screen roaming can be enabled or disabled in settings; drag-and-drop remains available.
- The procedural Canvas character independently animates the tail, head tilt, ears and alternating front paws, in addition to breathing and blinking.
- Imported emotion sprites receive smooth full-body motion, facing changes and emotion cross-fades.
- No new permissions, sensors, location or network access.

## Previous milestones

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

## Build and installation

See [Full-Screen Roaming v1.2](docs/FULL_SCREEN_ROAMING_V1.2.md), [Sprite Emotion Engine v1.1](docs/SPRITE_EMOTION_ENGINE_V1.1.md) and [Visual Evolution v1.0](docs/VISUAL_EVOLUTION_V1.0.md).

A successful GitHub Actions run publishes a CyberCatAndroid-debug artifact containing the APK. The optional CyberCat-SpritePack-v1.zip can be imported in the app using **Importuj paczkę grafik Cyber Kotka (ZIP)**.

## Technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17
- versionCode 12 / versionName 1.2.0

## Privacy

The local model is disabled by default and supports only a user-configured private-LAN endpoint. Chat history persistence is opt-in. Autonomous routines run locally, pause with the screen off and require no additional permissions. Roaming is local, uses no sensors or location and can be disabled. Sprite packs are imported through Android's file picker into app-private storage. Microphone starts only after explicit user action; no always-on listening is used. Backups exclude chat history and AI endpoint settings.
