# Cyber Cat — Emotion-Aware AI v0.8

## Included

- Local model returns JSON with two fields: reply and emotion.
- Emotion is validated against the 32 canonical CatEmotion values before it can change the floating cat's expression.
- The model cannot invoke Android intents, control the overlay, change Tamagotchi values or execute arbitrary tool calls.
- Local Polish phrase classifier provides a small set of empathy-oriented offline responses when AI is disabled.
- Current emotion cue and personality/pet state are added to the model's system context.
- Up to eight previous conversational turns are kept in the current app session to support dialogue context.
- Optional persistent conversation memory is disabled by default. When enabled, the latest eight exchanges are stored in app-private SharedPreferences.
- Turning persistent conversation memory off removes the saved chat text. "Clear conversation and memory" removes both active and persistent conversational context.
- Tamagotchi backup export/import uses Android's system document picker.
- Backup includes pet needs, bond, XP/level, personality traits, action counts and up to 20 recent care events.
- Backup intentionally excludes conversation history, microphone recordings, model endpoint settings and account data.
- Import validates the file and asks for confirmation before replacing the current Tamagotchi state.

## Emotion response format

The local model is asked to return an object with:
- reply: the Polish text shown to the user.
- emotion: one canonical identifier such as JOY, COMPASSION, CURIOSITY or CALM.

An invalid emotion label is ignored and replaced with a locally detected cue or CURIOSITY. The model's output remains display-only.

## Conversation memory and privacy

- The current session keeps at most eight previous exchanges in memory so the local model can maintain conversational continuity.
- Persistent memory is an explicit opt-in checkbox and is off by default.
- When enabled, the latest eight user/assistant text pairs are stored locally in app-private preferences. They are not encrypted by this milestone; use the toggle only on a device you control.
- Turning persistence off deletes saved conversation turns. Clearing conversation deletes both session and saved turns.
- When a local model is enabled, recent session turns are included in requests to the configured private-LAN model server. The server sees the current message, up to eight recent turns and generated gameplay/personality context.
- Chat memory is not included in Tamagotchi backup files.

## Backup format and use

- Export writes cyber-cat-backup.json through Android's document picker.
- Import uses Android's document picker, validates the version and field ranges, then displays a confirmation prompt.
- Backups are capped at 128 KB and are versioned.
- Import restores only Tamagotchi gameplay state and personality. It does not modify AI configuration or conversation memory.
- No broad storage permission is requested.

## Compatibility and status

- Android minSdk 26, targetSdk 33, compileSdk 35.
- Intended first device: REDMAGIC 7 / Android 13.
- Debug build; physical-device verification is still required.
