# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant, initially tuned for REDMAGIC 7 running Android 13.

## Current milestone: v0.3 — Overlay Engine

Implemented in the repository:

- Kotlin Android application skeleton and Gradle Kotlin DSL configuration.
- Polish launcher screen with permission, start, stop and emotion controls.
- `TYPE_APPLICATION_OVERLAY` floating window.
- Foreground service and persistent low-importance notification.
- Drag-to-move interaction and tap-to-change-expression behavior.
- Canvas-based fallback Cyber Cat, so the overlay has a visible character before image assets are imported.
- Autonomous horizontal idle / walk / run motion.
- Unit tests for emotion priority/expiry and motion bounds.
- GitHub Actions workflow to run unit tests and assemble a debug APK.

## Earlier milestone: v0.2 — Emotion Core

- 32 canonical emotion identifiers in `CatEmotion.kt`.
- Priority-aware emotion selection in `EmotionEngine.kt`.
- Documentation in `docs/EMOTION_SYSTEM_V0.2.md`.
- Downloadable pack with transparent PNGs for emotions 17-32.

## Build and installation

See [Overlay Engine v0.3](docs/OVERLAY_ENGINE_V0.3.md) for permissions, REDMAGIC 7 setup, local build commands and limitations.

The debug APK is produced by GitHub Actions as the `CyberCatAndroid-debug` artifact after a successful workflow run.

## Emotion graphics

Import the v0.2 pack with:

```bash
python3 scripts/import_emotion_pack.py /path/to/CyberCat_EmotionPack_v0.2.zip
```

The current pack supplies art assets for emotions 17-32. The renderer uses its Canvas fallback for emotions 1-16 until transparent character exports are prepared.

## Target device and technical baseline

- REDMAGIC 7 / Android 13 (API 33)
- minSdk 26, targetSdk 33, compileSdk 35
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Java 17

## Validation status

The source files and workflow are committed. The app has **not yet been verified on the physical REDMAGIC 7**, and this environment did not contain the Android SDK or Gradle installation needed to produce the APK locally. Treat the first CI run and on-device test as required acceptance checks.
