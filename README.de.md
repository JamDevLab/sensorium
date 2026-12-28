<div align="center">

<img src="docs/icon.svg" width="96" alt="">

# Sensorium

### Handy-Werkzeuge für Android, alles offline

[English](README.md) · **Deutsch**

[![Release](https://badgen.net/github/tag/JamDevLab/sensorium?label=release)](https://github.com/JamDevLab/sensorium/releases/latest)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-blue)](LICENSE)
[![CI](https://github.com/JamDevLab/sensorium/actions/workflows/ci.yml/badge.svg)](https://github.com/JamDevLab/sensorium/actions/workflows/ci.yml)

</div>

Sensorium vereint 68 kleine Werkzeuge in einer App und nutzt dafür Sensoren, Kamera, Mikrofon und NFC-Chip, die im Handy schon stecken. Die App läuft ab Android 10. Sie hat keine Internet-Berechtigung und kommt deshalb nicht ins Netz.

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
| Messen | Wasserwaage, Lineal, Winkelmesser, Entfernung und Höhe, Peilhilfe, Tacho, Tempomesser, Fläche per GPS |
| Sensoren | Kompass, Standort mit gespeicherten Orten, Barometer, Lichtmesser, Metalldetektor, Schwingungen, Schrittzähler, Puls |
| Ton | Lautstärke, Spektrum, Stimmgerät, Tongenerator, Rauschen, Metronom |
| Licht und Kamera | Taschenlampe, Bildschirmlicht, Morsen, Morse lesen, Lupe, Spiegel, Farberkennung, Code-Scanner, Text-Scanner, Codes erstellen (QR und Barcodes) |
| Zeit und Himmel | Stoppuhr, Timer, Intervalle, Weltuhr, Sonne und Mond, Sonnenbahn im Kamerabild |
| Werkstatt | Widerstands-Farbcode, Elektronik (ohmsches Gesetz, LED-Vorwiderstand, Spannungsteiler), Kabel, Gewinde, Bohrer und Dübel, Material (Farbe, Fliesen, Bodenbelag, Beton), Tabellen (IP-Schutzarten, Batterien, Papier, Schlüssel, Ports) |
| Alltag | Rechner, Umrechner, Zahlensysteme, IP-Netze (IPv4 und IPv6), Prozent und Trinkgeld, Datum, Spritkosten, Zufall, Passwörter, Zähler, Notizen, Checklisten, BMI |
| Gerät | Akku, Sensorliste, Geräteinfo, NFC (lesen, schreiben, kopieren, leeren, sperren), Displaytest, Touch-Test, Vibration |
| Spielereien | Reaktion, Hörbereich, Theremin |

Die Werkzeuge lassen sich durchsuchen, Favoriten stehen oben. Die ersten vier erscheinen auch, wenn du das App-Symbol gedrückt hältst, und in einem Widget für den Startbildschirm. Wasserwaage, Bildschirmlicht und Code-Scanner gibt es als Kacheln für die Schnelleinstellungen.

Barometer, Lichtmesser, Metalldetektor, Schwingungen und Lautstärke können ihre Werte aufzeichnen und als CSV teilen oder speichern. Auf Wunsch warnen sie beim Überschreiten eines Grenzwerts.

Die App gibt es auf Deutsch und Englisch, und sie folgt der hellen oder dunklen Einstellung des Handys. In den Einstellungen kannst du Hell oder Dunkel selbst festlegen und eine von vier Akzentfarben wählen. Ab Android 12 kann die App auch die Farben deines Hintergrundbilds nutzen.

### Bekannte Grenzen

- Fehlt ein Sensor, sagt das Werkzeug das. Viele Handys haben kein Barometer.
- Die Lautstärke beruht auf der von Android festgelegten Bezugsempfindlichkeit und lässt sich von Hand korrigieren. Ohne Vergleichsgerät kann sie mehrere Dezibel danebenliegen.
- Entfernung, Höhe und Tempo im Vorbeifahren sind Schätzungen. Sie hängen von der eingegebenen Kamerahöhe oder dem Abstand ab.
- Aufzeichnung, Grenzwertwarnung und der Ton der Intervalle laufen nur, solange das Werkzeug auf dem Bildschirm ist.
- Bei Flächen per GPS liegt jede Ecke einige Meter daneben, kleine Flächen werden deshalb ungenau.
- Der Text-Scanner liest gedrucktes Deutsch und Englisch. Er macht Fehler, prüfe also Zahlen und Namen.
- Das Kabel-Werkzeug berechnet den Spannungsfall. Es sagt nicht, welchen Strom ein Kabel tragen darf.
- Der Timer läuft in deiner Uhr-App und klingelt deshalb auch, wenn Sensorium geschlossen ist.
- Die Taschenlampe ist ab Android 13 dimmbar, wenn das Handy es unterstützt.

## Datenschutz

Es gibt keine Werbung, kein Tracking und keine Internet-Berechtigung. Kamera, Mikrofon, Standort und Aktivität fragt die App erst ab, wenn du ein Werkzeug öffnest, das sie braucht. Beim Verlassen des Werkzeugs endet der Zugriff. Notizen, Checklisten, Zähler, gespeicherte Orte, Aufzeichnungen und Einstellungen bleiben auf dem Handy. Sie sind vom Cloud-Backup ausgenommen und ziehen nur um, wenn du Daten direkt auf ein neues Handy überträgst. In den Einstellungen kannst du sie, bis auf die Aufzeichnungen, auch in eine Datei deiner Wahl sichern. Diese Datei ist nicht verschlüsselt. Aufzeichnungen speicherst du im jeweiligen Werkzeug.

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

Der erste Befehl rendert jede Seite in beiden Sprachen nach `app/build/screenshots/` und kopiert die hier gezeigten Bilder. Der zweite braucht Chrome und schreibt `docs/social-preview.png` und die Store-Grafiken.

### Veröffentlichen

Setze `versionName` und `versionCode` in `app/build.gradle.kts`, ergänze beide Changelogs und pushe ein Tag wie `v0.1.0`. Der Release-Workflow braucht die Secrets `SIGNING_KEYSTORE_BASE64` und `SIGNING_STORE_PASSWORD`.

## Mitwirken

Issues und Pull Requests sind willkommen, siehe [CONTRIBUTING.md](CONTRIBUTING.md). Sicherheitslücken bitte privat melden, wie in [SECURITY.md](SECURITY.md) beschrieben.

## KI-Unterstützung

Dieses Projekt entstand mit Hilfe von KI-Werkzeugen (Claude von Anthropic). Der Maintainer hat die Anforderungen festgelegt, die Entwurfsentscheidungen getroffen und die App auf einem Handy getestet. Die Berechnungen sind durch automatische Tests abgedeckt (`./gradlew testDebugUnitTest`), der Code wurde aber nicht unabhängig geprüft. Prüfe ihn selbst oder lass ihn prüfen, bevor du dich auf die Ergebnisse verlässt. Fehler bitte als Issue melden, Sicherheitslücken privat (siehe [SECURITY.md](SECURITY.md)).

## Lizenz

Sensorium steht unter der [Apache License 2.0](LICENSE) (Apache-2.0). Copyright (C) 2026 JamDevLab. Fremde Komponenten: [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

### Haftungsausschluss

Sensorium kommt ohne Gewährleistung (Apache-2.0, Abschnitte 7 und 8). Verlass dich nicht darauf, wenn ein falscher Wert jemanden verletzen oder Schaden anrichten könnte. Puls und BMI ersetzen keinen ärztlichen Rat.
