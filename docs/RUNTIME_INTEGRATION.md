# Mirage / Cactus native integration

## Pinned runtime

Macho+ uses the Cactus 4.0.0 Android ARM64 native static library:

- Upstream repository: https://huggingface.co/Cactus-Compute/cactus
- Immutable revision: `1a028f5a3972b67dd8d8752f882113d475e7ec4c`
- Release folder: `releases/4.0.0/android-arm64`
- Archive: `libcactus.a`
- Archive SHA-256: `4f75e975f6a859979a2715a89fdbc0fc32742cde001f8674598cf89017d39fdf`
- ABI: `arm64-v8a`
- License: Apache-2.0

The matching C API header is checked in at `app/src/main/cpp/vendor/cactus-android-arm64/cactus.h`. The static archive is fetched by `scripts/fetch_mirage_assets.sh`, verified and linked into `libmacho_jni.so`.

## C API used by JNI

The Cactus 4 header declares:

- `cactus_load(const unsigned char*, unsigned long long)`
- `cactus_models()`
- `cactus_last_error()`
- `cactus_describe(const unsigned char*, int, int, const char*, const char*, const char*, char*, int)`

Macho+ loads the Mirage archive, checks the `CACTUS_VISION` capability bit (4), then calls `cactus_describe`. The return value is a status code; JSON is read from the null-terminated output buffer. A negative status is surfaced as an inference error. Do not treat the return code as the number of bytes written.

## Pinned Mirage model

- Repository: https://huggingface.co/Cactus-Compute/mirage
- Immutable revision: `76c1e9e53381aca8fc3843c636216c96ff220122`
- Asset: `mirage.cact`
- SHA-256: `4249a0f7515272ff76b9414bec17d7e7daf84b15b66c7fb4f17fce1e66f9f237`
- APK asset path: `app/src/main/assets/models/mirage.cact`
- License declared by upstream model repository: Apache-2.0

The app copies the embedded asset to app-private model storage on first inference and checks its SHA-256 before native loading. The runtime and model are not downloaded by the installed app.

## RGB image contract

- Packed RGB24 bytes in R, G, B order.
- Exact byte count: `width * height * 3`.
- Imported photos are stored in app-private files.
- EXIF rotation is applied before inference.
- Preview decode is bounded to 1,600 pixels; inference input is scaled to a maximum 1,024-pixel edge.
- Inference runs off the UI thread and is serialized by Kotlin and native mutexes.
- Output buffer: 16 MiB.

## Mirage options and business handling

The request asks for the `objects` and `text` sections with `bbox`, `score` and `description`. Object labels become suggestions only. OCR is retained in raw output but is not treated as a product line. A line starts with no trusted quantity or cost. Product name, quantity, unit and unit cost must all be entered/reviewed and explicitly confirmed.

Mirage supports object detection and text reading, but output quality is image/device/model dependent. The text reader is Latin-script only. No detected item is an inventory transaction until the local SQLite receipt transaction commits after human confirmation.

## Runtime bootstrap

Run:

    bash scripts/fetch_mirage_assets.sh

The script downloads the pinned native archive and model, verifies both checksums, then checks the committed header for the vision capability and describe entry point. CMake fails closed if the runtime files are absent while `machoWithCactus=true`.

## Known limitations

- Only arm64-v8a is packaged.
- No live continuous camera inference or bounding-box overlay in this MVP.
- Model latency, memory use, thermal behavior and accuracy require physical-device testing on representative low-cost Android phones.
- No online sync, sign-in, eTIMS, M-Pesa, payment, POS or cloud service is included.
