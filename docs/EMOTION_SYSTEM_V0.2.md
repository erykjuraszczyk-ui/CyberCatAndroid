# Cyber Cat — Emotion System v0.2

**Status:** specification + initial Kotlin implementation  
**Target:** Android 13 / REDMAGIC 7  
**Catalog size:** 32 emotions

## Goals

- One canonical identifier per expression.
- Static emotion portraits are separate from movement animations.
- High-priority interactions cannot be overwritten by ambient random behavior.
- Emotion state is deterministic and easy to test.

## Emotion catalog

| # | Kotlin ID | Polish label | Asset |
|---:|---|---|---|
| 1 | JOY | Radość | 01_joy.png |
| 2 | SADNESS | Smutek | 02_sadness.png |
| 3 | ANGER | Złość | 03_anger.png |
| 4 | FEAR | Strach | 04_fear.png |
| 5 | CALM | Spokój | 05_calm.png |
| 6 | DETERMINATION | Determinacja | 06_determination.png |
| 7 | EMBARRASSMENT | Zakłopotanie | 07_embarrassment.png |
| 8 | AMAZEMENT | Zachwyt | 08_amazement.png |
| 9 | PRIDE | Duma | 09_pride.png |
| 10 | SHAME | Wstyd | 10_shame.png |
| 11 | BOREDOM | Nuda | 11_boredom.png |
| 12 | EXCITEMENT | Podekscytowanie | 12_excitement.png |
| 13 | SURPRISE | Zaskoczenie | 13_surprise.png |
| 14 | LOVE | Miłość | 14_love.png |
| 15 | CURIOSITY | Ciekawość | 15_curiosity.png |
| 16 | SLEEPINESS | Senność | 16_sleepiness.png |
| 17 | GRATITUDE | Wdzięczność | 17_gratitude.png |
| 18 | TRUST | Zaufanie | 18_trust.png |
| 19 | TENDERNESS | Czułość | 19_tenderness.png |
| 20 | AMUSEMENT | Rozbawienie | 20_amusement.png |
| 21 | MISCHIEF | Figlarność | 21_mischief.png |
| 22 | SHYNESS | Nieśmiałość | 22_shyness.png |
| 23 | FRUSTRATION | Frustracja | 23_frustration.png |
| 24 | IRRITATION | Irytacja | 24_irritation.png |
| 25 | UNCERTAINTY | Niepewność | 25_uncertainty.png |
| 26 | CONFUSION | Zagubienie | 26_confusion.png |
| 27 | FOCUS | Skupienie | 27_focus.png |
| 28 | ANTICIPATION | Oczekiwanie | 28_anticipation.png |
| 29 | IMPATIENCE | Zniecierpliwienie | 29_impatience.png |
| 30 | RELIEF | Ulga | 30_relief.png |
| 31 | LONGING | Tęsknota | 31_longing.png |
| 32 | COMPASSION | Współczucie | 32_compassion.png |

## Rendering assets

New assets are supplied in the separate `CyberCat_EmotionPack_v0.2.zip` package:

- 16 PNG files, RGBA, transparent background, 384 × 384 px.
- Original 4 × 4 source sheet.
- `emotion_manifest.json`.

Copy the PNGs to:

`app/src/main/assets/cybercat/emotions/`

The first 16 assets are reserved by filename in the catalog and must be sliced from the four existing 2 × 2 emotion boards before the complete catalog is visually wired up.

## Emotion arbitration

Requests have a source priority:

| Source | Priority | Example |
|---|---:|---|
| AMBIENT | 0 | background mood |
| AUTONOMOUS | 10 | idle curiosity or boredom |
| PET_INTERACTION | 20 | petting, play, feeding |
| ASSISTANT | 30 | spoken assistant response |
| DIRECT_USER | 40 | explicit user action |

A lower-priority source cannot replace an active higher-priority emotion. A request at equal or higher priority can replace it.

- Transient expressions use their configured duration.
- `CALM` uses duration `0`, meaning persistent until replaced.
- Once a transient expression expires, the engine returns to `CALM`.
- Random autonomous behavior must never override a direct user or assistant interaction.

## Important implementation boundary

The 16 generated portraits are **static emotion illustrations**, not walk-cycle frames. Movement animations (idle, walk, run, turn, blink) will be authored as separate sequences. This prevents the app from treating a different facial expression as if it were a movement frame.

## Files introduced in v0.2

- `CatEmotion.kt`: canonical 32-value enum and asset paths.
- `EmotionEngine.kt`: priority-aware state selection and expiration.
