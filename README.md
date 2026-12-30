# CyberCatAndroid

**Cyber Cat** is a native Android virtual pet and floating assistant for phones such as the REDMAGIC 7.

## Project direction

- Native Android app written in Kotlin.
- A small movable overlay cat using `WindowManager`.
- Tamagotchi-style state, local memory and interaction.
- 32 visual emotion states.
- Optional voice and AI assistant modules.

## Milestones

- [x] v0.2 emotion catalog defined (32 emotions).
- [x] v0.2 emotion arbitration engine added.
- [ ] v0.1 overlay service and movable cat view.
- [ ] v0.2 sprite animation integration and on-device tests.
- [ ] v0.3 persistent pet state and local memory.
- [ ] v0.4 assistant commands and optional voice.

## Documentation

- [Emotion System v0.2](docs/EMOTION_SYSTEM_V0.2.md)

## Target device

REDMAGIC 7, Android 13 (API 33). Overlay, background execution and battery behavior must be validated on the physical device.

> Repository status: foundational project files are being added in stages. The current emotion classes are initial implementation files and are not yet a complete, buildable Android application.
