# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v0.5 — Personality & Memory Core

- Five personality traits: affection, playfulness, curiosity, calmness and independence.
- Traits evolve gradually through care actions and stay within 0–100.
- Local episodic memory stores the latest 20 care interactions.
- Per-action counters identify the pet's favorite activity.
- Personality and pet state influence the floating cat's expression.
- Main screen displays the personality profile and recent memories.
- Memory remains local in app-private SharedPreferences.

## v0.4 — Tamagotchi Core

- Local persistent pet state (energy, happiness, curiosity, satiety, bond, XP and level).
- Care actions: pet, virtual snack, play and rest.
- Gentle offline progression, capped at 72 hours.
- Bond never decays; needs have a floor of 10.

## v0.3 — Overlay Engine

- Kotlin Android application and Gradle Kotlin DSL configuration.
- `TYPE_APPLICATION_OVERLAY` floating window.
- Foreground service and notification.
- Drag-to-move interaction and autonomous horizontal movement.
- Canvas-based fallback Cyber Cat.
- Animation pauses while the display is off.

## v0.2 — Emotion Core

- 32 canonical emotion identifiers.
- Priority-aware emotion selection.
- Downloadable transparent PNG emotion pack for emotions 17-32.

## Build and installation

See:
- [Overlay Engine v0.3](docs/OVERLAY_ENGINE_V0.3.md)
- [Tamagotchi Core v0.4](docs/TAMAGOTCHI_CORE_V0.4.md)
- [Personality & Memory Core v0.5](docs/PERSONALITY_MEMORY_CORE_V0.5.md)

A successful GitHub Actions run publishes a `CyberCatAndroid-debug` artifact containing the APK.

## Technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17

## Privacy

The personality profile and event journal are stored locally. The v0.5 implementation does not add internet, account, microphone, contacts or location permissions. Clearing app data removes the local save.
