#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEST="$ROOT/app/src/main/assets/models/mirage.cact"
URL="https://huggingface.co/Cactus-Compute/mirage/resolve/76c1e9e53381aca8fc3843c636216c96ff220122/mirage.cact"
EXPECTED="4249a0f7515272ff76b9414bec17d7e7daf84b15b66c7fb4f17fce1e66f9f237"
mkdir -p "$(dirname "$DEST")"
curl -fL --retry 3 "$URL" -o "$DEST.tmp"
ACTUAL="$(sha256sum "$DEST.tmp" | awk '{print $1}')"
if [[ "$ACTUAL" != "$EXPECTED" ]]; then
  rm -f "$DEST.tmp"
  echo "SHA-256 mismatch. Expected $EXPECTED, got $ACTUAL" >&2
  exit 1
fi
mv "$DEST.tmp" "$DEST"
echo "Verified Mirage model: $DEST"
