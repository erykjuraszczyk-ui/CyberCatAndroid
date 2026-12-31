# Full-Screen Roaming & Living Motion v1.2

## Two-dimensional roaming
The movement engine maintains an (x, y) position and a randomized target point. Walk/run movement follows a normalized vector, so it travels diagonally across the usable screen instead of being confined to one horizontal line. Low energy lowers speed and suppresses running; playfulness and calmness continue to influence behavior.

## Safe display area
The service reads real display dimensions and subtracts system-bar and display-cutout insets. It periodically refreshes the safe rectangle to accommodate display rotation and changes in system UI geometry. The full overlay window is clamped inside that rectangle. On devices where Android does not expose window insets to the overlay context, status/navigation resource dimensions are used as a fallback.

## User control
The main screen contains a **Pozwól kotkowi spacerować po całym ekranie** toggle. It is enabled by default. When turned off, the cat retains horizontal wandering but remains at its current vertical coordinate. Direct drag interaction continues to work, and user movement resets the autonomous routine timer.

## Character animation
The built-in Canvas model now animates the tail, head tilt, ears and alternating front paws using elapsed-time values. It retains body breathing, blink, idle sway, and different walk/run cadence. The optional raster sprite pack receives full-body bounce, sway, mirroring and emotion cross-fades; its artwork is still a set of static poses, not separate transparent limb layers. A future layered art pack can make every raster limb independently articulable.

## Safety and privacy
No additional permission is required. The cat uses no location, accelerometer, gyroscope, accessibility service or background microphone. Motion pauses when the display is off. System UI areas remain outside the roaming rectangle.

## Validation
Unit tests cover vertical movement, both-axis bounds, horizontal-only compatibility, safe-area calculation, and procedural motion values. GitHub Actions runs JVM tests and builds the debug APK.

Physical REDMAGIC 7 testing is still required; CI verifies compilation and unit tests, not actual device-specific overlay positioning.
