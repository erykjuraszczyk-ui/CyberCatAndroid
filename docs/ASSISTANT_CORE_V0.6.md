# Cyber Cat — Assistant Core v0.6

## Included

- Polish text chat in the main activity.
- Offline command parser for Polish phrases.
- Android intents for Settings, YouTube, Camera, Calendar and browser.
- Android Clock timer intent with validated duration.
- Tamagotchi actions from chat: pet, virtual snack, play and rest.
- Current pet status response.
- On-demand voice recognition via the Android speech-recognition activity.
- Polish text-to-speech through Android TextToSpeech.
- Unit tests for command parsing.

## Supported examples

| User phrase | Action |
|---|---|
| Otwórz ustawienia | Opens Android Settings |
| Otwórz YouTube | Opens YouTube or a browser handler |
| Uruchom aparat | Opens the camera app |
| Otwórz kalendarz | Opens an installed calendar app |
| Otwórz przeglądarkę | Opens a web browser |
| Ustaw minutnik na 5 minut | Opens Android Clock with a 5-minute timer |
| Pogłaszcz kotka | Updates Tamagotchi and personality |
| Daj mu przekąskę | Updates satiety and memory |
| Pobaw się z kotkiem | Updates play and curiosity |
| Kotek, czas odpocząć | Rest action |
| Pokaż status kotka | Reads local pet state |

## Voice and privacy

- Microphone permission is requested only after the user taps the voice button.
- Recognition is launched through the device's visible speech-recognition UI.
- No always-listening microphone service is used.
- Speech recognition may be processed by the installed Android recognition provider; availability and network behavior depend on that provider.
- Text-to-speech uses the installed Android TTS engine.
- Chat transcript exists only in the current app session and is not saved to disk.
- No network, contacts, SMS, location or accessibility permission is added.

## Important scope boundary

The v0.6 Assistant Core is a local deterministic command assistant, not a connected LLM. It does not claim general conversational intelligence. An optional local or remote model can be added later behind an explicit provider interface.

## Target

REDMAGIC 7, Android 13 (API 33), minSdk 26, targetSdk 33.
