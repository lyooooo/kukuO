#!/bin/bash
set -eu
ndk=${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}
if [ -z "$ndk" ]; then
  for candidate in "${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/tmp/sdk}}"/ndk/*; do
    if [ -d "$candidate/toolchains/llvm" ]; then ndk="$candidate"; fi
  done
fi
if [ -z "$ndk" ]; then echo "Set ANDROID_NDK_HOME to an Android NDK r27+ installation." >&2; exit 1; fi
toolchain=("$ndk"/toolchains/llvm/prebuilt/*/bin)
compile() {
  mkdir -p "$out/lib/$1"
  "${toolchain[0]}/${2}30-clang" -shared -Oz -Wall -Werror -fvisibility=hidden -Wl,-z,max-page-size=16384,-z,relro,-z,now,-soname,libfilebirth.so -s native/filebirth.c -o "$out/lib/$1/libfilebirth.so"
}
out=$1
compile arm64-v8a aarch64-linux-android
compile armeabi-v7a armv7a-linux-androideabi
compile x86 i686-linux-android
compile x86_64 x86_64-linux-android
