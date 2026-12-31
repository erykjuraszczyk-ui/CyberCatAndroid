# Cyber Cat — Personality & Memory Core v0.5

## Scope

Version 0.5 adds a deterministic personality profile and a local episodic memory journal. This is a game/simulation model for character behavior; it does not assert that software has subjective feelings or consciousness.

## Personality traits

All traits are integers from 0 to 100:

- Affection (Czułość): rises through petting and snacks.
- Playfulness (Figlarność): rises through play.
- Curiosity (Ciekawość): rises through play and snack interactions.
- Calmness (Spokój): rises through petting and rest.
- Independence (Niezależność): rises through play and rest.

Trait changes are intentionally small and capped. Repeated interactions shape behavior gradually.

## Memory

A local journal records the latest 20 care actions with timestamps:

- Petting.
- Virtual snack.
- Play.
- Rest.

The store also maintains total counts per action so the app can display the favorite activity.

No free-form user text, account identifier, contact, location, microphone recording or network data is stored. Everything stays in app-private SharedPreferences.

## Expression selection

The personality engine selects an expression using both the latest action and the profile. For example, a highly playful profile responds to play with EXCITEMENT, while a calmer profile selects AMUSEMENT. Low energy and low happiness can override the action-specific expression.

## UI integration

The main screen shows:
- current trait profile,
- interaction count,
- favorite activity,
- last six memories.

The floating cat records a petting event when tapped and selects its response from the current profile.

## Tests

Unit tests cover gradual trait changes, bounds, personality-driven expression selection and state overrides.

## Reset and privacy

No cloud sync is included. Clearing the app's local data removes the pet, personality and memory stores together.
