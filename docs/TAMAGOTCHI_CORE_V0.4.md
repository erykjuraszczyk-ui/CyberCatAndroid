# Cyber Cat — Tamagotchi Core v0.4

## Goal

Add a local, persistent virtual-pet simulation to the floating Cyber Cat.

## State model

| Field | Range | Meaning |
|---|---:|---|
| Energy | 0–100 | Energy for play and movement |
| Happiness | 0–100 | Current satisfaction |
| Curiosity | 0–100 | Interest / exploration |
| Satiety | 0–100 | Virtual snack meter |
| Bond | 0–100 | Persistent interaction progress |
| Experience | 0–9,900 | Progress earned through care |
| Level | 1–99 | Derived from experience |

## Actions

- **Pet:** happiness +5, bond +2, XP +2.
- **Virtual snack:** satiety +18, happiness +3, XP +1.
- **Play:** happiness +10, curiosity +8, energy -6, bond +2, XP +5.
- **Rest:** energy +24, happiness +2, XP +1.

All values are clamped to 0–100. Experience is capped at 9,900. Each 100 XP advances one level.

## Gentle offline progression

For every complete hour away:

- Energy decreases by 1.
- Happiness decreases by 1.
- Curiosity decreases by 1.
- Satiety decreases by 2.
- Each need has a floor of 10.
- Bond never decreases.

Offline decay is capped at 72 hours per refresh. This is intentionally forgiving: the app must not punish someone for taking a break.

## Persistence and privacy

The state is stored in app-private SharedPreferences. No account, location, microphone, contacts, network or cloud service is needed. Clearing app data removes the local pet save.

## UI

The main screen shows all pet values and offers four care actions. Tapping the floating cat counts as petting and raises a love/tenderness expression.

## Tests

Unit tests cover action deltas, stat bounds, offline decay, bond persistence and level progression.

## Scope boundary

This is a Tamagotchi-style game state. It is not a biological model and does not imply that software experiences emotions or needs.
