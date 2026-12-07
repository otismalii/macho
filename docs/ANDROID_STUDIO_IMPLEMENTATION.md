# Android Studio implementation

## Product configuration

- App: Macho+
- Native Android: Kotlin + Jetpack Compose
- Camera: CameraX live preview and still capture
- Image source: camera and Android photo picker
- Vision: Mirage through Cactus 4 native runtime and JNI
- Model distribution: verified model embedded in the APK
- Initial ABI: arm64-v8a
- Minimum Android API: 26
- First customer: Kenyan dukas, kiosks and mini-markets
- Main workflow: human-confirmed stock receiving
- Persistence: device-local SQLite and app-private files
- Backend: none

## Toolchain

- Android Gradle Plugin 8.13.2
- Gradle wrapper 8.13
- Kotlin 2.2.21
- Compose BOM 2026.04.01 (Compose 1.11 line)
- CameraX 1.7.0
- Lifecycle Runtime Compose 2.9.4
- JDK 17
- compileSdk / targetSdk 36
- Android NDK 27.0.12077973
- CMake 3.22.1

Compose BOM 2026.09.00 resolves Compose 1.12 components that require API 37 and a newer AGP. This project remains on the April 2026 BOM so it can use the existing AGP 8.13.2 / SDK 36 toolchain. Revalidate compatibility before upgrading.

## Open and build

1. Clone the repo and check out `feat/macho-plus-android-foundation`.
2. Open the repository root in Android Studio.
3. Install Android SDK 36, NDK 27.0.12077973 and CMake 3.22.1 through SDK Manager.
4. Set the Gradle JDK to 17.
5. Run `bash scripts/fetch_mirage_assets.sh` from the repo root.
6. Sync Gradle and run on an ARM64 Android device.

Build and tests:

    ./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug -PmachoWithCactus=true

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. It is debug-signed with the development key and intended for testing; it is not a Play Store release.

## Runtime assets

The C API header is tracked under `app/src/main/cpp/vendor/cactus-android-arm64/cactus.h`. The pinned `libcactus.a` and Mirage `.cact` file are downloaded by the bootstrap script with SHA-256 verification. Do not use mismatched header/library versions or floating upstream branches.

## Implemented screens

- Stock overview and local inventory balances
- Receive stock with camera or gallery image
- Mirage analysis and editable object suggestions
- Explicit per-line confirmation
- Receipt history

## Data integrity

No Mirage response is automatically written into inventory. Staff must verify the item name, quantity, unit, unit cost and supplier before the app commits the receipt. The receipt, lines and corresponding inventory balance updates are committed in one SQLite transaction.

## Deferred scope

No backend, account system, cloud sync, M-Pesa, KRA eTIMS, POS integration, online catalogue, analytics or release deployment. Continuous preview inference and visual detection overlays are also deferred.
