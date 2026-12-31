# Visual Evolution & Smooth Motion v1.0

## Goal
Bring the floating pet closer to the original cyber-cat concept: a dark plated robotic kitten with cyan/magenta neon seams, heterochromatic eyes, headset-like ear modules, a luminous chest emblem and an articulated tail.

## Visual changes
- Replace the minimal icon-like fallback with a layered Canvas character.
- Add armor plates, shoulder/hip shells, paw segments, whiskers, ear insets, circular audio modules, circuit seams and a chest chevron.
- Use amber and pink eyes to match the early concept art.
- Keep the 32-emotion bitmap hook; the detailed renderer is the fallback when no emotion asset is installed.
- Increase the overlay footprint from 112dp to 156dp so the silhouette reads clearly on a phone home screen.

## Motion
- Time-based breathing, soft body sway, tail motion, ear twitch and periodic blinking.
- Walk and run use different bob amplitudes and step frequencies.
- Motion is calculated from elapsed time, not frame counts, so dropped frames do not change the animation speed.
- The existing 30 FPS overlay loop remains screen-on only; the display-off pause is unchanged.

## Compatibility and privacy
- Android minSdk 26 / targetSdk 33.
- No new permissions, sensors, network calls or background microphone use.
- No additional libraries.
- Existing drag, tap, emotion priority, Tamagotchi state, backup format and local assistant behavior remain unchanged.

## Validation
- Unit tests cover pose bounds, movement differences and blink timing.
- GitHub Actions runs JVM tests and builds the debug APK.
- Physical REDMAGIC 7 testing is still required; CI build success is not a substitute for device testing.
