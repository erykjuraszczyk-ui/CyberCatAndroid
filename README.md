# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v1.4 — Living Cyber Pet

- The Canvas character now has a visible four-paw gait: front and rear pairs swing in opposite phases while walking and running.
- Autonomous idle behavior includes sitting, grooming and short naps, selected from the existing local personality, energy and time-of-day context.
- Sleeping closes the eyes, lowers the body and relaxes the tail; grooming animates the head and a raised paw.
- A compact draggable neon laser target can be enabled from the care screen. The cat runs toward it, catches it with a pounce, and holds position until the target is moved.
- The laser uses its own small overlay window. It does not create a full-screen touch layer, so other apps remain touchable.
- Tapping the laser dot closes the game; the app's same button also toggles it off.
- Existing full-screen roaming, safe display bounds, emotion sprites, gestures, speech bubbles, personality and Tamagotchi persistence remain.
- No new permissions, sensors, location, network access or background microphone use.

## Previous milestones

- **v1.3 — Interactive Cyber Cat:** tap/double-tap/long-press gestures, short chase swipe, expressive one-shot animations and speech bubbles.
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

## Play with the laser

1. Start Cyber Cat and grant the overlay permission if Android asks.
2. In **OPIEKA NAD TAMAGOTCHI**, tap **Wskaźnik świetlny — Kotek będzie go gonił**.
3. Drag the small red/cyan target around the screen. The cat chases it and performs a pounce when it gets close.
4. Tap the target or press the same button again to finish the game.

## Technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17
- versionCode 14 / versionName 1.4.0

## Privacy

The local model is disabled by default and supports only a user-configured private-LAN endpoint. Chat history persistence is opt-in. Autonomous routines run locally, pause with the screen off and require no additional permissions. Roaming and laser play use no sensors or location. Sprite packs are imported through Android's file picker into app-private storage. Gestures and speech bubbles are processed locally. Microphone starts only after explicit user action; no always-on listening is used. Backups exclude chat history and AI endpoint settings.
