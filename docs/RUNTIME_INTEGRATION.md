# Mirage / Cactus native integration

## Verified model contract
Cactus' Mirage deployment guide describes native inference through cactus_load(weights_bytes, weights_size), cactus_models() with the Mirage capability bit (4), cactus_describe(packed_rgb, width, height, options_json, language, keywords, output_buffer, output_capacity), and cactus_last_error(). The upstream Python binding validates dimensions and supplies packed uint8 RGB bytes. This JNI scaffold follows that call shape; the exact cactus.h from the selected Android runtime build remains the compile-time authority.

References:
- Mirage guide: https://cactuscompute.com/blog/mirage
- Runtime source: https://github.com/cactus-compute/cactus
- Kotlin bindings: https://docs.cactuscompute.com/latest/kotlin/
- Android build guide: https://docs.cactuscompute.com/latest/android/
- Model repository: https://huggingface.co/Cactus-Compute/mirage

## Pinned model asset
- Repository: Cactus-Compute/mirage
- Revision: 76c1e9e53381aca8fc3843c636216c96ff220122
- File: mirage.cact
- SHA-256: 4249a0f7515272ff76b9414bec17d7e7daf84b15b66c7fb4f17fce1e66f9f237
- APK asset path: app/src/main/assets/models/mirage.cact

Run scripts/fetch_mirage_model.sh. The binary is intentionally not checked into this branch before download/checksum validation.

## Native runtime artifacts required
Add these files from one exact Android ARM64 Cactus build:
- app/src/main/cpp/vendor/cactus-android-arm64/cactus.h
- app/src/main/cpp/vendor/cactus-android-arm64/libcactus.a

Record runtime version, source commit, artifact SHA-256, ABI and applicable licence before enabling -PmachoWithCactus=true. The default CMake stub is not a working inference engine.

## Image contract
- Packed RGB24 channel order R, G, B.
- Byte count must equal width * height * 3.
- Bitmap ARGB pixels are converted to RGB24 in Kotlin.
- Inference is dispatched off the main thread and serialized by a Kotlin Mutex plus native mutex.
- Initial response buffer: 16 MiB.

## Initial options
    {"sections":["objects","text"],"fields":["bbox","score"],"max_objects":80,"max_text_lines":80}

Validate option names and ranges against the pinned runtime. UI initially shows raw JSON; parsing overlays, masks, relations and forms comes later.

## Limitations
- Runtime/model versions must be compatible.
- Mirage may mislabel objects and OCR; never auto-post inventory.
- Published text reader is Latin-script only.
- Validate native output and finite numeric values before business logic consumes it.
- Performance claims are device-specific, not Macho+ guarantees.
