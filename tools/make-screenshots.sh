#!/bin/sh
# Renders all screens in English and German and copies the ones used in the README and the stores.
set -eu
cd "$(dirname "$0")/.."
./gradlew testDebugUnitTest -Pscreenshots -Proborazzi.test.record=true --tests '*screenshots*'
for pair in en:en-US de:de-DE; do
  out="fastlane/metadata/android/${pair#*:}/images/phoneScreenshots"
  mkdir -p "$out"
  n=1
  for shot in home compass level sun; do
    cp "app/build/screenshots/${pair%%:*}/$shot.png" "$out/$n.png"
    n=$((n + 1))
  done
done
