# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v0.6 — Assistant Core

- Polish text chat.
- Offline command parsing for phone actions and Tamagotchi care.
- Android intents for Settings, YouTube, Camera, Calendar, browser and Clock timer.
- On-demand voice recognition, after explicit microphone permission.
- Polish TextToSpeech using the installed Android engine.
- Chat transcript is session-only and is not written to persistent storage.
- No always-listening microphone service.

## v0.5 — Personality & Memory Core

- Five personality traits: affection, playfulness, curiosity, calmness and independence.
- Local episodic memory of the latest 20 care actions.
- Personality-driven expression selection.

## v0.4 — Tamagotchi Core

- Local pet state (energy, happiness, curiosity, satiety, bond, XP and level).
- Care actions and gentle offline progression.

## v0.3 — Overlay Engine

- Floating Android overlay, touch dragging and autonomous horizontal movement.
- Canvas-based fallback Cyber Cat.
- Animation pauses while the display is off.

## v0.2 — Emotion Core

- 32 canonical emotion identifiers and priority-aware emotion selection.

## Build and installation

See:
- [Assistant Core v0.6](docs/ASSISTANT_CORE_V0.6.md)
- [Personality & Memory Core v0.5](docs/PERSONALITY_MEMORY_CORE_V0.5.md)
- [Tamagotchi Core v0.4](docs/TAMAGOTCHI_CORE_V0.4.md)
- [Overlay Engine v0.3](docs/OVERLAY_ENGINE_V0.3.md)

A successful GitHub Actions run publishes a `CyberCatAndroid-debug` artifact containing the APK.

## Technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17

## Privacy

Pet state and personality are stored locally. Chat history is session-only. Microphone recognition starts only after the user taps the voice control and grants RECORD_AUDIO. No internet, account, contacts, SMS, location or accessibility permission is added.
