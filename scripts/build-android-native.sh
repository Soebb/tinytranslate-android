#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
NDK="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}"
if [[ -z "$NDK" || ! -d "$NDK/toolchains/llvm/prebuilt" ]]; then
  echo "Set ANDROID_NDK_HOME to the Android NDK directory (recommended: 27.2.12479018)." >&2
  exit 1
fi
BIN="$(find "$NDK/toolchains/llvm/prebuilt" -mindepth 1 -maxdepth 1 -type d | head -n 1)/bin"
cd "$ROOT"
for entry in "aarch64-linux-android arm64-v8a aarch64-linux-android23-clang" "armv7-linux-androideabi armeabi-v7a armv7a-linux-androideabi23-clang" "x86_64-linux-android x86_64 x86_64-linux-android23-clang"; do
  read -r target abi linker <<< "$entry"
  if [[ ! -x "$BIN/$linker" ]]; then
    echo "Missing NDK linker: $BIN/$linker (use Linux, macOS or WSL)" >&2
    exit 1
  fi
  rustup target add "$target"
  key=$(echo "$target" | tr '[:lower:]-' '[:upper:]_')
  env "CARGO_TARGET_${key}_LINKER=$BIN/$linker" cargo build --release --target "$target" --features c-api
  dest="$ROOT/android/bridge/src/main/cpp/libs/$abi"
  mkdir -p "$dest"
  cp "${CARGO_TARGET_DIR:-$ROOT/target}/$target/release/libtinytranslate.a" "$dest/"
done
