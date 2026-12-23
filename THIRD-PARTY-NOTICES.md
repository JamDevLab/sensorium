# Third-party notices / Fremde Komponenten

**English:** Sensorium includes the following third-party components in the APK. Unless noted otherwise, they are licensed under the [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).

**Deutsch:** Sensorium enthält in der APK die folgenden fremden Komponenten. Wenn nicht anders angegeben, stehen sie unter der [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).

| Component / Komponente | Version | Copyright |
|---|---|---|
| [AndroidX](https://developer.android.com/jetpack/androidx) (Activity, Core, Lifecycle and their dependencies) | see `app/build.gradle.kts` | The Android Open Source Project |
| [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material 3 | BOM 2025.09.00 | The Android Open Source Project |
| [CameraX](https://developer.android.com/jetpack/androidx/releases/camera) | 1.6.2 | The Android Open Source Project |
| [Media3](https://github.com/androidx/media) (through CameraX) | see Gradle | The Android Open Source Project |
| [ZXing core](https://github.com/zxing/zxing) | 3.6.0 | ZXing authors |
| [Kotlin standard library](https://github.com/JetBrains/kotlin) and [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) | see Gradle | JetBrains s.r.o. and contributors |
| [Guava](https://github.com/google/guava) (`listenablefuture`), [Dagger](https://github.com/google/dagger), [JSpecify](https://github.com/jspecify/jspecify) (through CameraX) | see Gradle | Google and the respective authors |
| [Tesseract4Android](https://github.com/adaptech-cz/Tesseract4Android) | 4.9.0 | Adaptech s.r.o., Robert Theis, Google |
| [Tesseract OCR](https://github.com/tesseract-ocr/tesseract) and the language data [tessdata_fast](https://github.com/tesseract-ocr/tessdata_fast) (`eng`, `deu`) | through Tesseract4Android | Google and contributors |
| [Leptonica](https://github.com/DanBloomberg/leptonica) (through Tesseract4Android), BSD 2-Clause, see below | see there | Leptonica |
| [libjpeg](https://ijg.org) (through Tesseract4Android), IJG license | see there | Thomas G. Lane, Guido Vollbeding |
| [libpng](http://www.libpng.org/pub/png/libpng.html) (through Tesseract4Android), PNG Reference Library License | see there | The PNG Reference Library Authors |

This software is based in part on the work of the Independent JPEG Group.

## Leptonica

```
Copyright (C) 2001 Leptonica.  All rights reserved.

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions
are met:
1. Redistributions of source code must retain the above copyright
   notice, this list of conditions and the following disclaimer.
2. Redistributions in binary form must reproduce the above
   copyright notice, this list of conditions and the following
   disclaimer in the documentation and/or other materials
   provided with the distribution.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
``AS IS'' AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT
LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR
A PARTICULAR PURPOSE ARE DISCLAIMED.  IN NO EVENT SHALL ANY
CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL,
EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO,
PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY
OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING
NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
```
