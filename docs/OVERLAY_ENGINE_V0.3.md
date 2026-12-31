# Cyber Cat Android — Overlay Engine v0.3

## Delivered in this stage

- Initial native Android application (Kotlin + Gradle Kotlin DSL).
- Launcher screen in Polish.
- Runtime request for the Android overlay permission.
- Foreground service with a persistent low-importance notification.
- Small transparent `TYPE_APPLICATION_OVERLAY` window.
- Touch drag support; tapping the cat cycles through the emotion catalog.
- Canvas fallback character, including basic expression variants.
- Horizontal autonomous movement with idle, walk and run states.
- 33 ms service update loop; movement pauses while the user is dragging.
- Unit tests for emotion priority/expiry and motion bounds.
- GitHub Actions workflow for debug APK and unit-test build.

## Target configuration

- Package: `pl.cybercat.android`
- Minimum Android: API 26
- Compile SDK: 35
- Target SDK: 33 (initially tuned for REDMAGIC 7 / Android 13)
- Java: 17
- Android Gradle Plugin: 8.7.3
- Kotlin: 2.0.21
- Gradle: 8.9 in CI

Target SDK 33 is an initial device-focused choice, not a Play Store release recommendation. Before supporting Android 14+ as a production target, add and validate the required foreground-service type and declarations for that Android version. Do not blindly reuse the Android 13 manifest on newer target SDKs.

## Permissions

The app requests only:

- `SYSTEM_ALERT_WINDOW` — user-granted special access for the floating window.
- `FOREGROUND_SERVICE` — keeps the user-started overlay service eligible to run while the app is not visible.
- `POST_NOTIFICATIONS` — Android 13 notification permission.

No microphone, contacts, SMS, location, accessibility or internet permission is required in v0.3.

## Run on REDMAGIC 7

1. Build and install the debug APK.
2. Open **Cyber Cat**.
3. Tap **Zezwól na wyświetlanie nad aplikacjami**.
4. In Android settings, allow Cyber Cat to display over other apps.
5. Return to Cyber Cat.
6. Tap **Uruchom Cyber Kotka**.
7. Drag the cat to move it. Tap it to cycle its expression.
8. Use **Zatrzymaj kotka** to remove the overlay and its notification.

If the notification permission is denied, Android may not show the foreground-service notification in the notification drawer; the service is still subject to Android's foreground-service rules and system task controls.

## Emotion graphics

The renderer tries to load:

`app/src/main/assets/cybercat/emotions/<assetFile>`

The vector-style Canvas fallback is always available. The v0.2 downloadable pack contains transparent PNGs for emotions 17-32. Import them with:

```bash
python3 scripts/import_emotion_pack.py /path/to/CyberCat_EmotionPack_v0.2.zip
```

The existing 1-16 source boards are scene illustrations with backgrounds, not cut-out overlay sprites. Therefore, the app does not crop or display those boards as if they were transparent character assets. Those first 16 PNGs still need dedicated transparent exports.

## Known limitations

- The overlay has not yet been tested on the physical REDMAGIC 7.
- The debug APK has not been built in this environment; CI is configured to perform the build.
- The fallback cat is drawn with Canvas and is not the final supplied character artwork.
- The 17-32 PNG pack is not committed as binary files; use the import script.
- Movement is horizontal. Vertical free-roaming, wall/finger avoidance, physics and more varied idle animations are future work.
- The overlay service is user-started; boot autostart is intentionally not included.
- The service loop is removed when the display/app lifecycle stops the service; no animation runs while the screen is off.

## Build locally

Requires JDK 17, Android SDK Platform 35, Build Tools 35.0.0, and Gradle 8.9:

```bash
gradle clean testDebugUnitTest assembleDebug
```

APK output:

`app/build/outputs/apk/debug/app-debug.apk`

## CI artifact

GitHub Actions runs unit tests and assembles the debug APK on pushes and pull requests. The resulting `CyberCatAndroid-debug` artifact is uploaded from the workflow run.
