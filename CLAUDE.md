# Sensorium

Offline toolbox for Android phones: 68 tools that use the built-in sensors, camera, microphone and NFC.

## Commands

```bash
./gradlew --offline testDebugUnitTest       # run before reporting anything as done
./gradlew --offline lintDebug assembleRelease
tools/make-screenshots.sh                   # every screen, EN and DE, to app/build/screenshots/ and fastlane/
node tools/make-social.mjs                  # regenerate docs/social-preview.png
```

## Structure

Package root: `app/src/main/java/de/jamdevlab/sensorium/`

- `core/`: pure logic (signal processing, orientation, sun and moon, units, calculator), no Android imports, tested in `app/src/test/`.
- `device/`: sensors, audio, location and torch as flows or small classes.
- `ui/Tools.kt`: the list of all tools. A new tool is one entry there, one screen in `ui/tools/`, one icon in `ui/Icons.kt` and strings in both languages.
- `ui/theme/`: the only place for design values, with four accents to choose from (blue is the default). A new accent is one entry in `Accent`; the icon stays red. The accent color never means "good": use `LocalGood` and `LocalWarning`. The widget colors in `res/values*/themes.xml` repeat the blue accent.

## Must not break

- Package ID `de.jamdevlab.sensorium`: changing it makes updates impossible.
- `Tool.key`, the names in `Accent` and the SharedPreferences keys: stored on devices (favorites, notes, counters).
- No `INTERNET` permission: the README and the app promise it.

## Domain rules

- Recordings (`ui/Recorder.kt`) only ever append to `files/recordings/<tool>.csv`; deleting needs a confirmation.
- Sensors, microphone, sound output, camera and light run only while their screen is visible.
- A tool whose sensor is missing says so; it never shows an invented value.
- Measurements that are estimates say so on the screen.

## Decisions

- Apache-2.0: standard for an app without a network service.
- The icon and the social preview are red like the toolbox, the app itself is blue by default: a red accent was tiring inside the app and looked like an error.
- On Android 10 to 12 the app uses the system language. Android has its own language setting per app from 13 on, and a picker for older versions would need AppCompat.
- Light and dark follow the system because many tools are used outdoors, where a dark screen is hard to read. Accent colors and Material You are optional.
- The timer uses the clock app instead of its own alarm service, so it rings reliably without extra permissions.
- State is stored in SharedPreferences. Notes are short, a database is not needed.
- Text recognition uses Tesseract, because ML Kit is proprietary and brings network access. It is only on JitPack (`settings.gradle.kts` allows that one group) and adds about 16 MB. Its classes need the keep rules in `app/proguard-rules.pro`.
- Only ARM libraries are packaged, so the app does not run text recognition on x86 emulators.
- The backup file (`ui/Backup.kt`) contains all preferences. A new key that would crash its tool when damaged gets an entry in `CHECKS`, one that only makes sense on one phone goes to `ONE_PHONE` or `NOT_SAVED`.
- minSdk 29: avoids storage permissions and older sensor permission rules.
