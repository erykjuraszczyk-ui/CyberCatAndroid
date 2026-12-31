# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v0.4 — Tamagotchi Core

- Local persistent pet state (energy, happiness, curiosity, satiety, bond, XP and level).
- Care actions: pet, virtual snack, play and rest.
- Gentle offline progression, capped at 72 hours.
- Bond never decays; needs have a floor of 10.
- Floating cat tap counts as a petting interaction.
- Main screen displays current stats and offers care controls.
- State is stored locally in app-private SharedPreferences.

## v0.3 — Overlay Engine

- Kotlin Android application and Gradle Kotlin DSL configuration.
- Polish launcher screen.
- `TYPE_APPLICATION_OVERLAY` floating window.
- Foreground service and persistent low-importance notification.
- Drag-to-move interaction.
- Canvas-based fallback Cyber Cat.
- Autonomous horizontal idle / walk / run motion.
- Pauses the animation loop while the display is off.
- GitHub Actions workflow to run unit tests and assemble a debug APK.

## v0.2 — Emotion Core

- 32 canonical emotion identifiers.
- Priority-aware emotion selection.
- Downloadable transparent PNG emotion pack for emotions 17-32.

## Build and installation

See [Overlay Engine v0.3](docs/OVERLAY_ENGINE_V0.3.md) and [Tamagotchi Core v0.4](docs/TAMAGOTCHI_CORE_V0.4.md).

A successful GitHub Actions run publishes a `CyberCatAndroid-debug` artifact containing the APK.

## Target device and technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17

## Validation

Source, unit tests and CI workflow are in the repository. A successful CI build verifies compilation and unit tests, but a separate physical-device acceptance test is still required for overlay permissions, REDMAGIC OS background behavior, touch interaction and battery impact.
