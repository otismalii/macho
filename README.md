# Macho+

Macho+ is an offline-first Android visual business assistant for Kenyan micro and small retailers. Its first workflow is human-confirmed stock receiving: staff capture delivery or shelf images, review Mirage observations, enter verified quantities and prices, then save a receiving record.

## Product configuration

- Android app: Kotlin + Jetpack Compose
- Capture: CameraX preview and still capture, plus Android Photo Picker
- Vision: Cactus Compute Mirage through a native C/C++ JNI boundary
- Model distribution: embedded in the APK
- Initial ABI: arm64-v8a
- Initial market: Kenyan dukas, kiosks and mini-markets
- Backend: none in the offline MVP

## Safety and data integrity

Mirage outputs are observations, not inventory facts. Staff must confirm product names and manually enter quantities, units, purchase costs and supplier references. AI output must never post stock balances automatically.

## Build status

Initial repository bootstrap. Android Studio source, implementation documentation, pinned model acquisition script, and native runtime integration scaffold are being added on the feature branch. The model and Cactus runtime binaries must be independently pinned, checksum-verified and licensed before a runtime-enabled APK can be built.

## Development

Open the Android project root in Android Studio. See `docs/ANDROID_STUDIO_IMPLEMENTATION.md` for toolchain and build instructions, and `docs/RUNTIME_INTEGRATION.md` for the verified Mirage C API contract and remaining native integration work.

No deployment is configured or performed by this repository bootstrap.
