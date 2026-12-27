#!/bin/bash
# Builds the vtracer 1.1.0 JNI library (libvtracer_jni.so) for Android and copies it into
# app/src/main/jniLibs/<abi>/. Needs: Rust (rustup target add aarch64-linux-android
# x86_64-linux-android) and the Android NDK (ANDROID_HOME/ndk/<ver>, or ANDROID_NDK_HOME).
#
# Usage: scripts/build-vtracer-android.sh [abi ...]   (default: arm64-v8a x86_64)
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
APP="$HERE/.."
CRATE="$APP/rust/vtracer_jni"
export CARGO_HOME="${CARGO_HOME:-$HOME/.cargo}"
export RUSTUP_HOME="${RUSTUP_HOME:-$HOME/.rustup}"
export PATH="$CARGO_HOME/bin:$PATH"

if [ -n "${ANDROID_NDK_HOME:-}" ]; then
  NDK="$ANDROID_NDK_HOME"
else
  AH="${ANDROID_HOME:-$HOME/android-tools/sdk}"
  NDK="$(ls -d "$AH"/ndk/* 2>/dev/null | sort -V | tail -1 || true)"
fi
[ -d "$NDK/toolchains/llvm/prebuilt" ] || { echo "NDK not found (ANDROID_NDK_HOME or ANDROID_HOME/ndk/<ver>)" >&2; exit 1; }
PREBUILT="$(ls -d "$NDK"/toolchains/llvm/prebuilt/* | head -1)"
BIN="$PREBUILT/bin"
API=26

ABIS=("$@")
[ ${#ABIS[@]} -eq 0 ] && ABIS=(arm64-v8a x86_64)

for ABI in "${ABIS[@]}"; do
  case "$ABI" in
    arm64-v8a) RUST_TARGET=aarch64-linux-android; CC_PREFIX=aarch64-linux-android ;;
    x86_64)    RUST_TARGET=x86_64-linux-android;  CC_PREFIX=x86_64-linux-android ;;
    *) echo "unsupported ABI $ABI" >&2; exit 1 ;;
  esac
  env_key="$(echo "$RUST_TARGET" | tr '-' '_' | tr '[:lower:]' '[:upper:]')_LINKER"
  LINKER="$BIN/${CC_PREFIX}${API}-clang"
  [ -x "$LINKER" ] || { echo "missing linker $LINKER" >&2; exit 1; }
  echo "== $ABI ($RUST_TARGET) -> $LINKER"
  ( cd "$CRATE" && env "CARGO_TARGET_${env_key}=$LINKER" "CC_${RUST_TARGET//-/_}=$LINKER" \
      cargo build --release --target "$RUST_TARGET" )
  OUT="$APP/app/src/main/jniLibs/$ABI"
  mkdir -p "$OUT"
  cp "$CRATE/target/$RUST_TARGET/release/libvtracer_jni.so" "$OUT/libvtracer_jni.so"
  echo "   -> $OUT/libvtracer_jni.so ($(du -h "$OUT/libvtracer_jni.so" | cut -f1))"
done
