<div align="center">

<img src="docs/icon.svg" width="96" alt="">

# Sensorium

### Handy-Werkzeuge für Android, alles offline

[English](README.md) · **Deutsch**

[![Release](https://badgen.net/github/tag/JamDevLab/sensorium?label=release)](https://github.com/JamDevLab/sensorium/releases/latest)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-blue)](LICENSE)
[![CI](https://github.com/JamDevLab/sensorium/actions/workflows/ci.yml/badge.svg)](https://github.com/JamDevLab/sensorium/actions/workflows/ci.yml)

</div>

Sensorium vereint 47 kleine Werkzeuge in einer App und nutzt dafür Sensoren, Kamera, Mikrofon und NFC-Chip, die im Handy schon stecken. Die App läuft ab Android 10. Sie hat keine Internet-Berechtigung und kommt deshalb nicht ins Netz.

<p align="center">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/1.png" width="200" alt="Startseite mit Suche, Favoriten und Kacheln">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/2.png" width="200" alt="Kompass">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/3.png" width="200" alt="Wasserwaage">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/4.png" width="200" alt="Zeiten für Sonne und Mond">
</p>

> **Hinweis:** Handysensoren sind keine geeichten Messgeräte. Der Pulswert ist keine medizinische Messung. Siehe [Haftungsausschluss](#haftungsausschluss).

## Funktionen

| Gruppe | Werkzeuge |
|---|---|
| Messen | Wasserwaage, Lineal, Winkelmesser, Entfernung und Höhe, Peilhilfe, Tacho, Tempomesser |
| Sensoren | Kompass, Standort, Barometer, Lichtmesser, Metalldetektor, Schwingungen, Schrittzähler, Puls |
| Ton | Lautstärke, Spektrum, Stimmgerät, Tongenerator, Rauschen, Metronom |
| Licht und Kamera | Taschenlampe, Bildschirmlicht, Morsen, Lupe, Spiegel, Farberkennung, Code-Scanner, QR-Code erstellen |
| Zeit und Himmel | Stoppuhr, Timer, Weltuhr, Sonne und Mond |
| Alltag | Rechner, Umrechner, Zufall, Passwortgenerator, Zähler, Notizen, BMI |
| Gerät | Akku, alle Sensoren, Geräteinfo, NFC-Leser, Displaytest, Touch-Test, Vibrationsmotor |

Die Werkzeuge lassen sich durchsuchen, Favoriten stehen oben. Die App gibt es auf Deutsch und Englisch, und sie folgt der hellen oder dunklen Einstellung des Handys.

### Bekannte Grenzen

- Fehlt ein Sensor, sagt das Werkzeug das. Viele Handys haben kein Barometer.
- Die Lautstärke beruht auf der von Android festgelegten Bezugsempfindlichkeit und lässt sich von Hand korrigieren. Ohne Vergleichsgerät kann sie mehrere Dezibel danebenliegen.
- Entfernung, Höhe und Tempo im Vorbeifahren sind Schätzungen. Sie hängen von der eingegebenen Kamerahöhe oder dem Abstand ab.
- Der Timer läuft in deiner Uhr-App und klingelt deshalb auch, wenn Sensorium geschlossen ist.
- Die Taschenlampe ist ab Android 13 dimmbar, wenn das Handy es unterstützt.

## Datenschutz

Es gibt keine Werbung, kein Tracking und keine Internet-Berechtigung. Kamera, Mikrofon, Standort und Aktivität fragt die App erst ab, wenn du ein Werkzeug öffnest, das sie braucht. Beim Verlassen des Werkzeugs endet der Zugriff. Notizen, Zähler und Einstellungen bleiben auf dem Handy. Sie sind vom Cloud-Backup ausgenommen und ziehen nur um, wenn du Daten direkt auf ein neues Handy überträgst.

## Schnellstart

1. Lade die APK aus dem [neuesten Release](https://github.com/JamDevLab/sensorium/releases/latest) herunter.
2. Öffne sie auf dem Handy und erlaube die Installation aus dieser Quelle.

Zum Prüfen des Downloads dient `SHA256SUMS.txt` aus demselben Release:

```sh
sha256sum -c SHA256SUMS.txt
```

## Entwicklung

Voraussetzungen: JDK 17 und das Android SDK mit Plattform 36.

```sh
./gradlew testDebugUnitTest
./gradlew lintDebug assembleDebug
```

Die Berechnungen liegen in `core/` und kommen ohne Android-Importe aus, ihre Tests laufen daher ohne Handy. `device/` liest Sensoren, Ton und Standort, in `ui/tools/` liegen die Seiten.

### Screenshots und Grafiken

```sh
tools/make-screenshots.sh
node tools/make-social.mjs
```

Der erste Befehl rendert jede Seite in beiden Sprachen nach `app/build/screenshots/` und kopiert die hier gezeigten Bilder. Der zweite braucht Chrome und schreibt `docs/social-preview.png`.

### Veröffentlichen

Setze `versionName` und `versionCode` in `app/build.gradle.kts`, ergänze beide Changelogs und pushe ein Tag wie `v0.1.0`. Der Release-Workflow braucht die Secrets `SIGNING_KEYSTORE_BASE64` und `SIGNING_STORE_PASSWORD`.

## Mitwirken

Issues und Pull Requests sind willkommen, siehe [CONTRIBUTING.md](CONTRIBUTING.md). Sicherheitslücken bitte privat melden, wie in [SECURITY.md](SECURITY.md) beschrieben.

## KI-Unterstützung

Dieses Projekt entstand mit Hilfe von KI-Werkzeugen (Claude von Anthropic). Der Maintainer hat die Anforderungen festgelegt und die Entwurfsentscheidungen getroffen. Die Berechnungen sind durch automatische Tests abgedeckt, der Code wurde aber nicht unabhängig geprüft.

## Lizenz

Sensorium steht unter der [Apache License 2.0](LICENSE) (Apache-2.0). Copyright (C) 2026 JamDevLab. Fremde Komponenten: [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

### Haftungsausschluss

Sensorium kommt ohne Gewährleistung (Apache-2.0, Abschnitte 7 und 8). Verlass dich nicht darauf, wenn ein falscher Wert jemanden verletzen oder Schaden anrichten könnte. Puls und BMI ersetzen keinen ärztlichen Rat.
