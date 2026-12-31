# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v1.6 — Cyber Cat World

- The local world follows the phone's clock through dawn, day, dusk and night.
- The overlay renders subtle ambient effects: night stars and moonlight, dawn/dusk glow, clouds, rain streaks or snow particles.
- Weather is a fictional local simulation. It can run automatically or be manually selected as clear, cloudy, rain or snow. It is not a real forecast and uses no location or weather service.
- Small interactive world objects appear near the cat after a quiet period: neon flowers, data orbs, ice crystals, stars and rain drops.
- Tapping an object makes the cat approach and react; discovered objects are recorded in a local history of the latest 20 world events.
- The main care screen displays the current world phase/weather and offers a weather-mode cycle.
- World event history is included in backup format v3. The decoder remains compatible with v1 and v2 backups.
- World effects use the existing cat overlay plus short-lived, small touchable windows; no full-screen touch layer is added.
- No new permissions, sensors, location, accessibility service, screen monitoring, network access or background microphone use.

## Previous milestones

- **v1.5 — Cyber Cat Intelligence:** touch-zone recognition, learned care habits and three laser difficulty settings.
- **v1.4 — Living Cyber Pet:** four-paw gait, idle life states, grooming, sleeping and laser chase.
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

## World controls

- **Zmień pogodę świata** cycles through simulated weather: automatic, clear, cloudy, rain and snow.
- The day phase comes from local device time: dawn, day, dusk and night.
- A small world object may appear beside the cat after a quiet moment. Tap it before it disappears to see a reaction and add it to the discovery history.
- Recent discoveries are shown in the personality/memory panel.

## Backup compatibility

New backups use format v3 and include the latest 20 world discoveries. The decoder accepts v1 and v2 backups; missing touch-zone or world-event history is initialized empty. Existing pet state, personality, action counts, recent care journal and touch-zone history remain preserved.

## Technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17
- versionCode 16 / versionName 1.6.0

## Privacy

The local model is disabled by default and supports only a user-configured private-LAN endpoint. Chat history persistence is opt-in. Care habits, touch-zone counts and world discoveries are stored locally in app-private preferences and backups. Only category identifiers and event timestamps are saved; raw touch coordinates are not retained. The app does not monitor other apps or the screen. Weather is simulated locally and uses no location or network service. Roaming and world objects use no sensors. Microphone starts only after explicit user action; no always-on listening is used. Backups exclude chat history and AI endpoint settings.
