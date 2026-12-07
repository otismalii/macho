# Macho+

Macho+ is an offline-first visual stock receiving app for Kenyan dukas, kiosks and mini-markets.

## MVP capabilities

- Captures a delivery photo with CameraX or imports an image through the Android photo picker.
- Runs Cactus Compute Mirage locally on arm64-v8a Android devices.
- Displays Mirage object detections as editable suggestions.
- Requires a person to confirm product name, quantity, unit and purchase cost for every line.
- Requires supplier details and a source photo before saving.
- Stores confirmed receipts, receipt lines and inventory balances in a private SQLite database.
- Provides a stock overview and the latest 100 receipts.
- Retains original receipt photos and raw Mirage output locally for audit/review.

No photo or stock record is uploaded. The app has no sign-in, backend, cloud sync, M-Pesa, KRA eTIMS or POS integration in this MVP. It does not need network access at runtime after installation.

## Stack and targets

- Kotlin + Jetpack Compose + CameraX
- Cactus Compute runtime 4.0.0 through C++ JNI
- Mirage model embedded in the APK
- SQLite + app-private photo/model storage
- arm64-v8a only; minSdk 26; compile/target SDK 36
- JDK 17; Gradle 8.13; AGP 8.13.2; Kotlin 2.2.21; CMake 3.22.1; NDK 27.0.12077973

## Build a debug APK

Run the asset bootstrap first. It downloads immutable upstream revisions and verifies SHA-256 before Gradle links or packages the files:

    bash scripts/fetch_mirage_assets.sh
    ./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug -PmachoWithCactus=true

The resulting debug-signed APK (development key, not a Play Store release) is:

    app/build/outputs/apk/debug/app-debug.apk

Open the repository root in Android Studio after running the asset script. Install Android SDK 36, NDK 27.0.12077973 and CMake 3.22.1. Set the Gradle JDK to 17.

## Pinned native assets

- Cactus engine 4.0.0 Android ARM64: revision `1a028f5a3972b67dd8d8752f882113d475e7ec4c`
- Cactus `libcactus.a` SHA-256: `4f75e975f6a859979a2715a89fdbc0fc32742cde001f8674598cf89017d39fdf`
- Mirage model revision: `76c1e9e53381aca8fc3843c636216c96ff220122`
- Mirage model SHA-256: `4249a0f7515272ff76b9414bec17d7e7daf84b15b66c7fb4f17fce1e66f9f237`

The native archive and model are not committed as binary Git objects. CI/build setup downloads and verifies them; the resulting APK embeds the model and links the native runtime. The C API header is versioned in the repository.

## Data integrity rule

Mirage output is a provisional observation, not an inventory fact. Detections never set quantities, units or costs. A receipt is written and inventory balances change only after a person confirms every line and supplies the supplier name.

## Scope boundary

The workflow produces a debug APK artifact only. No deployment, Play Store release, production signing, backend, analytics or cloud service is configured.
