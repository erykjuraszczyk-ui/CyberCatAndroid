# Living Cyber Pet v1.4

## Four-paw gait
The built-in Canvas character now draws rear legs behind the torso and front legs in front. Their pivots use opposite gait phases through `pawSwing` and `rearPawSwing`, increasing stride amplitude for walking and running. The raster sprite path still receives the existing full-character body motion, because the imported 16-image pack contains whole-character poses rather than independent leg layers.

## Natural idle behavior
The existing local routine selector now maps:
- `GROOM` to a head-lowering and paw-cleaning animation,
- `REST` to a sitting pose,
- `NAP` to a short sleep animation with closed eyes and a relaxed body,
- `WATCH` to a short seated observation,
- `GREET` and `PLAY` to the corresponding existing reactions.

Routine choice continues to depend on local energy, mood, traits and time. These visual routines do not spend Tamagotchi resources or grant extra XP.

## Laser chase mini-game
A compact `LaserPointerView` is created as a separate draggable overlay window. Its small touchable area does not intercept touches elsewhere on the phone. While the target is active, the service temporarily suspends autonomous roaming and steers the cat toward the target. Near the target, the cat pounces, displays a short speech bubble and holds position. Moving the target releases the hold and starts another chase.

The game can be toggled from the care section in the main activity or ended by tapping the laser dot. When closed, autonomous roaming resumes from the cat's current position.

## Safe area and privacy
The target uses its own smaller system-bar/cutout-safe rectangle, so the dot can reach closer to screen edges than the cat window. The catch radius accounts for the character's center offset. The feature reuses the already-required overlay permission. It adds no permissions, accessibility service, notification listener, sensors, location access, network calls or background microphone activity.

## Validation
Unit tests cover opposite-phase four-paw motion, sitting/sleeping/grooming/pounce poses, laser chase, holding after capture and resuming chase after the target is moved. GitHub Actions runs JVM tests and assembles the debug APK.

Physical REDMAGIC 7 testing is still required; CI verifies compilation and unit tests, not device-specific feel or performance.
