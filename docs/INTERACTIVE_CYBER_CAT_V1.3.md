# Interactive Cyber Cat v1.3

## Gestures
The overlay uses Android's GestureDetector alongside the existing drag handler:
- A confirmed single tap pets the cat.
- A double tap records a PLAY care action.
- A long press records a PET care action and triggers a stretch response.
- A dragged swipe releases the cat into a brief run toward a clamped point beyond the swipe direction.
- Direct drag positioning is preserved.

Gesture detection is performed on the cat view. No accessibility service, notification listener, or new permission is introduced.

## Expressive animation
CatAnimationEngine supports one-shot GREET, PLAY, STRETCH and REST actions, each driven by elapsed time and normalized progress. The Canvas character uses these values to animate paw swing, head tilt, tail movement, body bounce and vertical stretch/compression. The optional sprite art receives full-character pose transforms while preserving the previous emotion cross-fade behavior.

## Speech bubbles
Short Polish messages are drawn directly into the existing overlay Canvas, using the same transparent overlay window. The artwork is temporarily fitted beneath the bubble while it is visible; the full-size character returns when the message expires. No additional WindowManager view or permission is needed.

## Tamagotchi integration
Double tap updates the local PLAY action and personality record. Tap/long-press update the PET action. Energy, happiness, bond and personality continue to use existing PetStateStore and PersonalityMemoryStore rules. A swipe chase is a movement reaction only and does not award care or XP.

## Privacy and performance
No new permissions, network calls, sensors, location access or background microphone are introduced. Gestures are processed locally. Speech bubbles are short-lived and not persisted. The existing screen-off pause and safe roaming bounds remain.

## Validation
Unit tests cover bounded swipe-chase movement, safe target clamping, expressive action pose changes and existing movement invariants. GitHub Actions runs JVM tests and builds the debug APK.

Physical REDMAGIC 7 testing is still required; CI verifies compilation and unit tests, not device-specific feel or performance.
