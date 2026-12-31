# Cyber Cat World v1.6

## Day and night
`CatWorldEngine` derives dawn, day, dusk and night from the device's local clock. The overlay refreshes the world state at a low frequency and pauses its frame loop when the display is off.

## Simulated weather
Weather is deliberately fictional and offline. AUTO chooses a stable weather pattern for the current local day; the main screen can cycle through AUTO, CLEAR, CLOUDY, RAIN and SNOW. There is no network weather API, location permission, GPS, sensor access or claim about the real weather.

## Ambient renderer
The existing cat canvas draws a restrained halo and edge effects around the character:
- dawn/dusk warm glow,
- night moon and stars,
- clouds,
- animated rain streaks,
- drifting snow particles,
- subtle clear-weather sparkles.

The effect is drawn behind the character, inside the existing 156 dp cat overlay window, so it does not create a full-screen window or intercept other apps.

## Interactive world objects
After the user has been inactive for a short interval, a small touchable world object can appear near the cat. Object selection reflects the world state: flowers in clear daytime, data orbs under clouds, rain drops during rain, crystals in snow and stars at night. Objects expire automatically. Tapping one removes its small overlay window, records a discovery, triggers a cat reaction and sends the cat toward the object's former position.

The object window is compact and non-modal. Other parts of the phone screen remain usable. It is cleaned up when the laser game starts or the overlay service stops.

## World memory and backup v3
The latest 20 world discoveries are stored locally as event identifiers and timestamps. No free-form user text or precise coordinates are recorded. The memory is shown in the personality/memory panel and included in backup format v3. The decoder continues to accept v1 and v2; missing world history defaults to an empty list. Existing pet needs, personality, care action journal and touch-zone counts remain preserved.

## UI
The main care screen displays the current day phase and weather mode. The weather button cycles the offline simulation and refreshes the running overlay without starting the cat when the overlay service is not already active.

## Privacy and permissions
No additional permission is added. There is no screen capture, monitoring of other apps, location, weather network request, sensor access, accessibility service, notification listener or background microphone. All world simulation and discovery tracking run locally.

## Validation
JVM tests cover day-phase boundaries, all manual weather modes, daily AUTO weather stability, object selection, object-to-event mapping, weather-mode cycling and v1/v2/v3 backup compatibility. GitHub Actions runs unit tests and assembles the Android debug APK.

Physical REDMAGIC 7 testing is still required; CI verifies compilation and unit tests, not device-specific feel or performance.
