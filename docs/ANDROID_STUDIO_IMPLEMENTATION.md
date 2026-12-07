# Android Studio implementation specification

## Locked configuration
- App name: Macho+
- Native Android: Kotlin + Jetpack Compose
- Camera: CameraX live preview + user-triggered still capture
- Image source: camera and Android gallery picker
- Vision: Mirage via Cactus native runtime and JNI
- Model: embedded verified mirage.cact asset
- First ABI: arm64-v8a
- Minimum API: 26
- First customer: Kenyan dukas, kiosks and mini-markets
- Workflow: human-confirmed stock receiving from photos
- Backend: none in the offline MVP

## Toolchain baseline
- Android Gradle Plugin 8.13.2; Gradle 8.13
- Kotlin 2.2.21
- Compose BOM 2026.09.00
- CameraX 1.7.0
- Lifecycle Runtime Compose 2.11.0
- JDK 17; compileSdk/targetSdk 36
- CMake 3.22.1 and Android NDK

Compose BOM 2026.11.01 introduced a newer Compose line that requires compileSdk 37 and AGP 9. This project deliberately uses the September stable BOM to stay aligned with AGP 8.13 / SDK 36. Recheck compatibility before upgrading.

## Project layout
- app/src/main/java/.../ui: Compose home and CameraX capture
- core/vision: RGB conversion, model verification, JNI contract and serialized inference
- core/business: draft stock-intake data structures
- app/src/main/cpp: JNI bridge and runtime-disabled CMake stub
- app/src/main/assets/models: embedded model destination
- docs: implementation, market, runtime and acceptance documents

## Open and run
1. Clone the repository and check out feat/macho-plus-android-foundation.
2. Open the repository root in Android Studio.
3. Install Android SDK 36, NDK and CMake 3.22.1 through SDK Manager.
4. Set Gradle JDK to 17.
5. Run scripts/fetch_mirage_model.sh from the repository root.
6. Sync Gradle and run the app on an ARM64 Android device.

The environment used for the repository change did not have Android SDK/NDK/Gradle installed, so no Android compile or physical-device test is claimed.

## Native runtime gate
machoWithCactus defaults to false. Do not enable it until cactus.h and libcactus.a from the same pinned Cactus Android ARM64 release are placed in app/src/main/cpp/vendor/cactus-android-arm64/ and documented with SHA-256 and licence.

After adding the matching artifacts, build with:

    ./gradlew :app:assembleDebug -PmachoWithCactus=true

## Camera scope
This release implements preview, still capture and gallery import. It does not run continuous inference on every preview frame. One-shot inference, device memory, latency, battery and thermal tests are the gate for a later live-detection mode.

## Data integrity
Mirage output is a draft. Staff must confirm product identity, quantity, unit, unit cost and supplier reference. AI detections and OCR must never directly increase inventory balances.
