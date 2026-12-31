# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v1.5 — Cyber Cat Intelligence

- Taps are mapped to six local touch zones: head, left cheek, right cheek, back, paws and tail.
- Each zone triggers a distinct emotional response and animation; affection, playfulness and calmness influence selected reactions.
- The app remembers touch-zone counts locally without storing raw coordinates.
- A care-habit engine combines lifetime care totals with a recency-weighted local journal to estimate the user's preferred style of care.
- The learned preference can influence autonomous greetings, play, exploration and rest, while energy, mood and time-of-day rules remain higher priority.
- The local habit profile appears in the personality/memory panel.
- Laser play has three selectable modes: Relaxed, Standard and Quick. Higher levels use a smaller target, a tighter catch radius and faster chasing.
- Tamagotchi backup format v2 includes touch-zone counts and remains backward-compatible with v1 backups.
- No new permissions, sensors, location, accessibility service, screen monitoring, network access or background microphone use.

## Previous milestones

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

## Intelligence features

### Touch zones
Touch the head, cheeks, back, paws or tail. Each area has a different visual reaction. A simple tap still counts as a PET care event, while the exact zone count gradually builds a preference for the place the user most often pets.

### Learned care preferences
The app derives a preference from saved care counters and the latest local action journal. Recent actions have additional weight, so a change in routine is reflected gradually. The preference can shape the cat's next autonomous routine after the usual inactivity cooldown. Energy, happiness and night-time rest conditions always take priority.

### Laser difficulty
- **Spokojny:** larger target, slower chase and wider catch radius.
- **Normalny:** balanced target size, speed and catch radius.
- **Szybki:** smaller target, faster chase and tighter catch radius.

Choose the difficulty in the care section before starting the laser game.

## Backup compatibility

New backups use format v2 and include touch-zone counts. The decoder still accepts v1 backups; old files simply start with an empty touch-zone history. Existing pet state, personality traits, care counts and recent action memories remain preserved.

## Technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17
- versionCode 15 / versionName 1.5.0

## Privacy

The local model is disabled by default and supports only a user-configured private-LAN endpoint. Chat history persistence is opt-in. Care habits and touch-zone counts are stored locally in app-private preferences and backups. Only category identifiers and counts are saved; raw touch coordinates are not retained. The app does not monitor other apps or the screen. Roaming and laser play use no sensors or location. Gestures are processed locally. Microphone starts only after explicit user action; no always-on listening is used. Backups exclude chat history and AI endpoint settings.
