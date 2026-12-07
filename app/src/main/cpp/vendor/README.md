# Cactus Android ARM64 vendor artifacts

Native inference remains disabled until the matching runtime files are added:
- app/src/main/cpp/vendor/cactus-android-arm64/cactus.h
- app/src/main/cpp/vendor/cactus-android-arm64/libcactus.a

Both must come from one exact runtime build. Record source revision, SHA-256, ABI and licence in docs/RUNTIME_INTEGRATION.md before enabling -PmachoWithCactus=true.
