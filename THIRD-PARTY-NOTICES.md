# Third-party notices / Fremde Komponenten

**English:** Sensorium includes the following third-party components in the APK. All licenses are compatible with Apache-2.0. Text of the [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).

**Deutsch:** Sensorium enthält in der APK die folgenden fremden Komponenten. Alle Lizenzen sind mit Apache-2.0 vereinbar. Text der [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).

| Component / Komponente | Version | License / Lizenz | Copyright |
|---|---|---|---|
| [AndroidX](https://developer.android.com/jetpack/androidx) (Activity, Core, Lifecycle and their dependencies) | Activity 1.11.0, Core 1.17.0, Lifecycle 2.9.4 | Apache-2.0 | The Android Open Source Project |
| [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material 3 | BOM 2025.09.00 | Apache-2.0 | The Android Open Source Project |
| [CameraX](https://developer.android.com/jetpack/androidx/releases/camera) | 1.6.2 | Apache-2.0 | The Android Open Source Project |
| [Media3](https://github.com/androidx/media) (through CameraX) | 1.9.0 | Apache-2.0 | The Android Open Source Project |
| [ZXing core](https://github.com/zxing/zxing) | 3.6.0 | Apache-2.0 | ZXing authors |
| [Kotlin standard library](https://github.com/JetBrains/kotlin) | 2.5.0 | Apache-2.0 | JetBrains s.r.o. and contributors |
| [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines), [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization), [atomicfu](https://github.com/Kotlin/kotlinx-atomicfu) | 1.9.0, 1.7.3, 0.28.0 | Apache-2.0 | JetBrains s.r.o. and contributors |
| [Guava](https://github.com/google/guava), [Dagger](https://github.com/google/dagger), [JSpecify](https://github.com/jspecify/jspecify) (through CameraX) | 33.3.1, 2.59, 1.0.0 | Apache-2.0 | Google and the respective authors |
| [Tesseract4Android](https://github.com/adaptech-cz/Tesseract4Android) | 4.9.0 | Apache-2.0 | Adaptech s.r.o., Robert Theis, Google |
| [Tesseract OCR](https://github.com/tesseract-ocr/tesseract) (through Tesseract4Android) | 5.5.1 | Apache-2.0 | Google and contributors |
| [tessdata_fast](https://github.com/tesseract-ocr/tessdata_fast) (language data `eng` and `deu`) | - | Apache-2.0 | Google and contributors |
| [Leptonica](https://github.com/DanBloomberg/leptonica) (through Tesseract4Android) | as bundled in 4.9.0 | BSD-2-Clause, see below | Leptonica |
| [libjpeg](https://ijg.org) (through Tesseract4Android) | 9f | IJG, see below | Thomas G. Lane, Guido Vollbeding |
| [libpng](http://www.libpng.org/pub/png/libpng.html) (through Tesseract4Android) | 1.6.48 | libpng-2.0, see below | The PNG Reference Library Authors |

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

## libjpeg

```
The authors make NO WARRANTY or representation, either express or implied,
with respect to this software, its quality, accuracy, merchantability, or
fitness for a particular purpose.  This software is provided "AS IS", and you,
its user, assume the entire risk as to its quality and accuracy.

This software is copyright (C) 1991-2024, Thomas G. Lane, Guido Vollbeding.
All Rights Reserved except as specified below.

Permission is hereby granted to use, copy, modify, and distribute this
software (or portions thereof) for any purpose, without fee, subject to these
conditions:
(1) If any part of the source code for this software is distributed, then this
README file must be included, with this copyright and no-warranty notice
unaltered; and any additions, deletions, or changes to the original files
must be clearly indicated in accompanying documentation.
(2) If only executable code is distributed, then the accompanying
documentation must state that "this software is based in part on the work of
the Independent JPEG Group".
(3) Permission for use of this software is granted only if the user accepts
full responsibility for any undesirable consequences; the authors accept
NO LIABILITY for damages of any kind.

These conditions apply to any software derived from or based on the IJG code,
not just to the unmodified library.  If you use our work, you ought to
acknowledge us.

Permission is NOT granted for the use of any IJG author's name or company name
in advertising or publicity relating to this software or products derived from
it.  This software may be referred to only as "the Independent JPEG Group's
software".

We specifically permit and encourage the use of this software as the basis of
commercial products, provided that all warranty or liability claims are
assumed by the product vendor.
```

## libpng

```
PNG Reference Library License version 2
---------------------------------------

 * Copyright (c) 1995-2025 The PNG Reference Library Authors.
 * Copyright (c) 2018-2025 Cosmin Truta.
 * Copyright (c) 2000-2002, 2004, 2006-2018 Glenn Randers-Pehrson.
 * Copyright (c) 1996-1997 Andreas Dilger.
 * Copyright (c) 1995-1996 Guy Eric Schalnat, Group 42, Inc.

The software is supplied "as is", without warranty of any kind,
express or implied, including, without limitation, the warranties
of merchantability, fitness for a particular purpose, title, and
non-infringement.  In no event shall the Copyright owners, or
anyone distributing the software, be liable for any damages or
other liability, whether in contract, tort or otherwise, arising
from, out of, or in connection with the software, or the use or
other dealings in the software, even if advised of the possibility
of such damage.

Permission is hereby granted to use, copy, modify, and distribute
this software, or portions hereof, for any purpose, without fee,
subject to the following restrictions:

 1. The origin of this software must not be misrepresented; you
    must not claim that you wrote the original software.  If you
    use this software in a product, an acknowledgment in the product
    documentation would be appreciated, but is not required.

 2. Altered source versions must be plainly marked as such, and must
    not be misrepresented as being the original software.

 3. This Copyright notice may not be removed or altered from any
    source or altered source distribution.
```
