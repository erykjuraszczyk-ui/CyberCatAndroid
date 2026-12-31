# Cyber Cat — Autonomous Companion v0.9

## What's included

- A low-frequency routine engine selects visual behavior from local time of day, Tamagotchi energy/happiness and the five personality traits.
- The first autonomous reaction requires at least 90 seconds without direct interaction with the cat.
- Further routine decisions are spaced by 45–75 seconds.
- Routines include greeting, exploration, play, grooming, rest, nap and watching.
- The autonomy switch is available in the main screen and is enabled by default.
- Autonomous routines only change the cat's expression and very gradually influence one personality trait. They never consume energy, satiety, happiness or other gameplay resources.
- Personality influence is limited to one trait point no more than once every 15 minutes. Autonomous routines do not increment the user's interaction count.
- Horizontal movement is tuned by energy, playfulness and calmness. Low energy suppresses running and reduces walking speed.
- Emotion changes use a short 220 ms scale/alpha transition.
- The fallback cat has a subtle idle bounce for playful/cognitive moods.
- Manual Polish TTS uses an emotion-sensitive speech rate and pitch. The user must press the read-aloud button; speech is not played automatically.
- Voice recognition still starts only after the user presses the microphone button. No always-on microphone or new permissions were added.

## Routine timing

The autonomous scheduler is evaluated from the visible overlay loop approximately every five seconds. It pauses when the display is off because the overlay frame loop is paused. It also pauses while the user is dragging the cat or when autonomy is disabled.

The inactivity timer measures time since direct interaction with the cat or an explicit assistant emotion update. It does not claim to detect general phone usage or monitor other apps.

## Privacy and safety

- Routine selection is entirely local.
- No network call, sensor, location, accessibility service or additional Android permission is required.
- The routine engine does not launch Android apps, create alarms, send messages or perform actions on behalf of the user.
- The routine engine does not autonomously feed, play with or rest the Tamagotchi. It changes only visual expression and slow personality traits.

## Compatibility

- REDMAGIC 7 / Android 13 is the first target.
- minSdk 26, targetSdk 33, compileSdk 35.
- Version code 9, version name 0.9.0.
- CI builds a debug APK; physical-device validation remains required.
