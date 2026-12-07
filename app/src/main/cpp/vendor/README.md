# Cactus Android ARM64 runtime

The matching Cactus 4.0.0 C API header is tracked at:

- `cactus-android-arm64/cactus.h`

The binary `cactus-android-arm64/libcactus.a` is fetched by `scripts/fetch_mirage_assets.sh` from immutable upstream revision `1a028f5a3972b67dd8d8752f882113d475e7ec4c`.

The archive SHA-256 is recorded in `docs/RUNTIME_INTEGRATION.md`. The build fails closed when the native archive is not available. Do not pair this header with an archive from a different runtime release.
