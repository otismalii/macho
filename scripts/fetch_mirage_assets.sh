#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
CACTUS_DIR="$ROOT/app/src/main/cpp/vendor/cactus-android-arm64"
MODEL_DIR="$ROOT/app/src/main/assets/models"

CACTUS_REV="1a028f5a3972b67dd8d8752f882113d475e7ec4c"
MIRAGE_REV="76c1e9e53381aca8fc3843c636216c96ff220122"
CACTUS_BASE="https://huggingface.co/Cactus-Compute/cactus/resolve/$CACTUS_REV/releases/4.0.0/android-arm64"
MIRAGE_URL="https://huggingface.co/Cactus-Compute/mirage/resolve/$MIRAGE_REV/mirage.cact"
EXPECTED_LIB_SHA256="4f75e975f6a859979a2715a89fdbc0fc32742cde001f8674598cf89017d39fdf"
EXPECTED_MODEL_SHA256="4249a0f7515272ff76b9414bec17d7e7daf84b15b66c7fb4f17fce1e66f9f237"

mkdir -p "$CACTUS_DIR" "$MODEL_DIR"

download() {
  local url="$1"
  local destination="$2"
  local temporary="$destination.part"
  curl --fail --location --retry 3 --connect-timeout 20 "$url" -o "$temporary"
  mv "$temporary" "$destination"
}

download "$CACTUS_BASE/libcactus.a" "$CACTUS_DIR/libcactus.a"
download "$MIRAGE_URL" "$MODEL_DIR/mirage.cact"

actual_lib="$(sha256sum "$CACTUS_DIR/libcactus.a" | awk '{print $1}')"
actual_model="$(sha256sum "$MODEL_DIR/mirage.cact" | awk '{print $1}')"

if [[ "$actual_lib" != "$EXPECTED_LIB_SHA256" ]]; then
  rm -f "$CACTUS_DIR/libcactus.a"
  echo "Cactus runtime SHA-256 mismatch: expected $EXPECTED_LIB_SHA256, received $actual_lib" >&2
  exit 1
fi

if [[ "$actual_model" != "$EXPECTED_MODEL_SHA256" ]]; then
  rm -f "$MODEL_DIR/mirage.cact"
  echo "Mirage model SHA-256 mismatch: expected $EXPECTED_MODEL_SHA256, received $actual_model" >&2
  exit 1
fi

grep -q '#define CACTUS_VISION 4' "$CACTUS_DIR/cactus.h"
grep -q 'cactus_describe' "$CACTUS_DIR/cactus.h"
echo "Verified Cactus 4.0.0 Android ARM64 runtime and embedded Mirage model."
