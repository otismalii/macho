# Macho+

Macho+ is an offline-first visual business assistant for Kenyan micro and small retailers. The first workflow is human-confirmed stock receiving from camera or gallery images.

## Product configuration
- Native Android: Kotlin + Jetpack Compose
- Camera: CameraX live preview and still capture
- Import: Android image picker
- Vision: Cactus Compute Mirage through a C++ JNI boundary
- Model distribution: embedded asset in the APK (pinned download script provided)
- Initial native ABI: arm64-v8a
- First customer segment: dukas, kiosks and mini-markets
- Backend: none in the offline MVP

## Branch contents
- Android Studio Gradle project
- Compose home screen with camera and gallery workflows
- CameraX preview/capture screen
- Bitmap-to-packed-RGB24 conversion
- Local model asset installer with SHA-256 verification
- Isolated Mirage JNI boundary and runtime-disabled C++ stub
- Pinned model download/checksum script
- Product, Kenya market, native integration and acceptance documentation

## Current status
This is an implementation foundation, not a finished application or signed APK. Native build defaults to machoWithCactus=false; the app reports that inference is unavailable until the correct Cactus Android ARM64 runtime is added. The model binary is not checked in yet. Run the pinned download script before building the APK so the verified model becomes an embedded asset.

## Quick start
1. Clone the repository and check out feat/macho-plus-android-foundation.
2. Open the repository root in Android Studio.
3. Install Android SDK 36, NDK and CMake 3.22.1.
4. Run scripts/fetch_mirage_model.sh from the repository root.
5. Sync Gradle and run the app configuration on an ARM64 Android device.

Read docs/ANDROID_STUDIO_IMPLEMENTATION.md, docs/KENYA_MARKET.md, docs/RUNTIME_INTEGRATION.md and docs/ACCEPTANCE_TESTS.md for setup, market scope, native integration and acceptance gates.

## Business-data rule
Mirage output is an observation draft, not an inventory fact. Product identity, quantity, unit, cost and supplier reference require human confirmation. Macho+ must never automatically add stock based on AI detections.

## Build limitation
The Android shell/camera can be built with the native stub after SDK/NDK/Gradle are installed. A runtime-enabled build requires a matching, pinned cactus.h and libcactus.a, followed by physical ARM64 inference testing. No deployment is configured or performed.
