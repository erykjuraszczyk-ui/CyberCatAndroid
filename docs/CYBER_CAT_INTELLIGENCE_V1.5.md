# Cyber Cat Intelligence v1.5

## Touch-zone recognition
A confirmed single tap is mapped from local view coordinates to one of six coarse regions: head, left cheek, right cheek, back, paws or tail. The mapping accounts for the current mirrored direction and the temporary speech-bubble offset. Raw coordinates are discarded immediately after classification.

Each region returns a deterministic reaction with its own emotion, short Polish line and animation. Affection, playfulness and calmness influence some reactions. Every region still counts as a PET care event, so existing pet needs, personality progression and care history remain intact.

## Persistent touch memory
PersonalityMemoryStore now keeps a count for each CatTouchZone. Only the zone enum and count are persisted; the coordinates, touch path, contact identity and other app activity are not recorded. Counts are bounded to prevent overflow.

## Care-habit inference
CatHabitEngine estimates preferences from:
- lifetime counts of PET, PLAY, SNACK and REST,
- a recency-weighted view of the latest local care events,
- cumulative counts for each touch zone.

It returns a preferred action only after enough interactions and a minimum confidence margin. Routine selection uses that preference as a bias, not as an override: low energy, low happiness and night-time rest decisions retain priority. The inferred summary is shown in the personality/memory panel.

## Laser difficulty
LaserGameDifficulty defines three deterministic local modes:
- Relaxed: 36 dp target, slower chase and wider catch radius.
- Standard: 30 dp target and balanced chase settings.
- Quick: 24 dp target, faster chase and smaller catch radius.

The selected mode is saved in app-private SharedPreferences. The chase engine receives the chosen speed directly; catch radius and target size use the current setting. Difficulty can be changed from the main care screen.

## Backup format v2
PetBackupCodec now writes touch-zone counts to version 2 backups. It still accepts version 1 files and defaults missing touch-zone counts to zero. Counts are validated and bounded before restore. Existing pet needs, personality profile, action totals and recent action memories retain their previous validation.

## Privacy and permissions
No additional permission is added. There is no screen capture, monitoring of other apps, location, sensor access, accessibility service, notification listener or background microphone. Touch processing is local. The memory contains coarse zone/action identifiers and counts only.

## Validation
JVM tests cover all touch regions, zone-specific reactions, learned care preference confidence, influence on autonomous routines, three laser difficulty profiles, actual chase-speed differences and v1/v2 backup compatibility. GitHub Actions runs unit tests and assembles the Android debug APK.

Physical REDMAGIC 7 testing is still required; CI verifies compilation and unit tests, not device-specific feel or performance.
