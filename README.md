<div align="center">

<img src="docs/icon.svg" width="96" alt="">

# Sensorium

### Phone tools for Android, all offline

**English** · [Deutsch](README.de.md)

[![Release](https://badgen.net/github/tag/JamDevLab/sensorium?label=release)](https://github.com/JamDevLab/sensorium/releases/latest)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-blue)](LICENSE)
[![CI](https://github.com/JamDevLab/sensorium/actions/workflows/ci.yml/badge.svg)](https://github.com/JamDevLab/sensorium/actions/workflows/ci.yml)

</div>

Sensorium puts 68 small tools into one app and uses the sensors, camera, microphone and NFC chip your phone already has. It needs Android 10 or newer. The app has no internet permission, so it cannot go online.

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="Home screen with search, favorites and tool tiles">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200" alt="Compass">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="200" alt="Level">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="200" alt="Sun and moon times">
</p>

> **Note:** Phone sensors are not calibrated instruments. The pulse reading is not a medical measurement. See [Disclaimer](#disclaimer).

## Features

| Group | Tools |
|---|---|
| Measure | Level, ruler, protractor, distance and height, sighting level, speedometer, speed gun, area by GPS |
| Sensors | Compass, location with saved places, barometer, light meter, metal detector, vibration meter, step counter, pulse |
| Sound | Sound level, spectrum, tuner, tone generator, noise, metronome |
| Light and camera | Flashlight, screen light, Morse code, Morse reader, magnifier, mirror, color picker, code scanner, text scanner, code creator (QR and barcodes) |
| Time and sky | Stopwatch, timer, interval timer, world clock, sun and moon, sun finder in the camera picture |
| Workshop | Resistor color code, electronics (Ohm's law, LED resistor, voltage divider), cable, threads, drill bits and plugs, material (paint, tiles, flooring, concrete), reference tables (IP codes, batteries, paper, wrenches, ports) |
| Everyday | Calculator, converter, number systems, IP networks (IPv4 and IPv6), percent and tip, dates, fuel cost, random, password generator, counter, notes, checklists, BMI |
| Device | Battery, all sensors, device info, NFC (read, write, copy, erase, lock), display test, touch test, vibration motor |
| Play | Reaction, hearing range, theremin |

You can search the tools and keep favorites at the top. The first four favorites also appear when you hold the app icon and in a home screen widget. Level, screen light and code scanner have tiles for the quick settings.

Barometer, light meter, metal detector, vibration meter and sound level can record their values and share or save them as CSV. They can also warn when a limit is passed.

The app is available in English and German and follows the light or dark setting of the phone. Under Settings you can choose light or dark yourself and pick one of four accent colors. From Android 12 on, the app can use the colors of your wallpaper.

### Known limitations

- Tools that need a missing sensor say so. Many phones have no barometer.
- Sound level uses the reference sensitivity Android defines and has a manual correction. Without a comparison device it can be several decibels off.
- Distance, height and passing speed are estimates. They depend on the camera height or distance you enter.
- Recording, limit warnings and the interval timer's sound work only while the tool is on the screen.
- Areas measured by GPS are off by a few meters at each corner, so small plots get inaccurate.
- The text scanner reads printed English and German. It makes mistakes, so check numbers and names.
- The cable tool calculates the voltage drop. It does not tell which current a cable may carry.
- The timer is handed to your clock app, so it also rings when Sensorium is closed.
- The flashlight can be dimmed on Android 13 or newer if the phone supports it.

## Privacy

There are no ads, no tracking and no internet permission. Camera, microphone, location and activity access are requested only when you open a tool that needs them, and they stop when you leave it. Notes, checklists, counters, saved places, recordings and settings stay on the phone. They are excluded from cloud backup and move only when you transfer data directly to a new phone. Under Settings you can also save them to a file that you choose, except for the recordings. That file is not encrypted. You save recordings in the tool that made them.

## Quick start

1. Download the APK from the [latest release](https://github.com/JamDevLab/sensorium/releases/latest).
2. Open it on the phone and allow the installation from this source.

To check the download, compare it with `SHA256SUMS.txt` from the same release:

```sh
sha256sum -c SHA256SUMS.txt
```

## Development

Requirements: JDK 17 and the Android SDK with platform 36.

```sh
./gradlew testDebugUnitTest
./gradlew lintDebug assembleDebug
```

The calculations live in `core/` and have no Android imports, so their tests run without a phone. `device/` reads sensors, audio and location, and `ui/tools/` holds the screens.

### Screenshots and graphics

```sh
tools/make-screenshots.sh
node tools/make-social.mjs
```

The first command renders every screen in both languages to `app/build/screenshots/` and copies the ones shown here. The second needs Chrome and writes `docs/social-preview.png` and the store graphics.

### Releasing

Set `versionName` and `versionCode` in `app/build.gradle.kts`, update both changelogs and push a tag such as `v0.1.0`. The release workflow needs the secrets `SIGNING_KEYSTORE_BASE64` and `SIGNING_STORE_PASSWORD`.

## Contributing

Issues and pull requests are welcome, see [CONTRIBUTING.md](CONTRIBUTING.md). Please report security issues privately as described in [SECURITY.md](SECURITY.md).

## AI assistance

This project was developed with the help of AI tools (Claude by Anthropic). The maintainer set the requirements, made the design decisions and tested the app on a phone. The calculations are covered by automated tests (`./gradlew testDebugUnitTest`), but the code has not been independently audited. Review it yourself, or have it reviewed, before you rely on its results. Please report bugs as an issue and security vulnerabilities privately (see [SECURITY.md](SECURITY.md)).

## License

Sensorium is licensed under the [Apache License 2.0](LICENSE) (Apache-2.0). Copyright (C) 2026 JamDevLab. Third-party components: [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

### Disclaimer

Sensorium comes without warranty (Apache-2.0, sections 7 and 8). Do not rely on it where a wrong reading could hurt someone or cause damage. Pulse and BMI do not replace medical advice.
