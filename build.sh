#!/usr/bin/env bash
# Reproducible local build, with no Gradle dependencies.
set -euo pipefail
cd "$(dirname "$0")"
ROOT="$PWD"
: "${ANDROID_SDK_ROOT:?Set ANDROID_SDK_ROOT to Android SDK directory}"
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to NDK r27c directory}"
PLATFORM="${ANDROID_JAR:-$ANDROID_SDK_ROOT/platforms/android-35/android.jar}"
BT="${ANDROID_BUILD_TOOLS:-$ANDROID_SDK_ROOT/build-tools/35.0.0}"
NDK_HOST="${NDK_HOST_TAG:-linux-x86_64}"
CLANG="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/$NDK_HOST/bin/aarch64-linux-android26-clang"
STRIP="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/$NDK_HOST/bin/llvm-strip"
BUILD="$ROOT/build"
rm -rf "$BUILD/classes" "$BUILD/gen" "$BUILD/dex" "$BUILD/package"
rm -f "$BUILD/classes.jar" "$BUILD/resources.zip"
mkdir -p "$BUILD/classes" "$BUILD/gen" "$BUILD/dex" "$BUILD/package/lib/arm64-v8a" "$BUILD/out"
rm -f "$BUILD/out/"*.apk "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
cargo build --manifest-path vendor/tinyasr/Cargo.toml --release --features c-api --target aarch64-linux-android --target-dir "$BUILD/rust"
"$CLANG" -std=c11 -O2 -fPIC -shared -Wl,--no-undefined -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384 \
  -I vendor/tinyasr/include app/src/main/cpp/native_asr.c \
  "$BUILD/rust/aarch64-linux-android/release/libtinyasr.a" -ldl -llog -lm -landroid \
  -o "$BUILD/package/lib/arm64-v8a/libparsvoice.so"
"$STRIP" --strip-unneeded "$BUILD/package/lib/arm64-v8a/libparsvoice.so"
"$BT/aapt2" compile --dir app/src/main/res -o "$BUILD/resources.zip"
"$BT/aapt2" link -o "$BUILD/unsigned.apk" --manifest app/src/main/AndroidManifest.xml -I "$PLATFORM" \
  --java "$BUILD/gen" -A app/src/main/assets "$BUILD/resources.zip" -0 gz
find app/src/main/java "$BUILD/gen" -name '*.java' > "$BUILD/sources.txt"
if command -v javac >/dev/null; then
  javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$PLATFORM:$BT/core-lambda-stubs.jar" -d "$BUILD/classes" @"$BUILD/sources.txt"
else
  : "${ECJ_JAR:?Install a JDK with javac or specify ECJ_JAR}"
  java -jar "$ECJ_JAR" -encoding UTF-8 -source 8 -target 8 -bootclasspath "$PLATFORM:$BT/core-lambda-stubs.jar" -proc:none -d "$BUILD/classes" @"$BUILD/sources.txt"
fi
if command -v jar >/dev/null; then
 (cd "$BUILD/classes"; jar cf "$BUILD/classes.jar" .)
else
 (cd "$BUILD/classes"; zip -qr "$BUILD/classes.jar" .)
fi
"$BT/d8" --release --min-api 26 --lib "$PLATFORM" --output "$BUILD/dex" "$BUILD/classes.jar"
cp "$BUILD/dex/classes.dex" "$BUILD/package/classes.dex"
(cd "$BUILD/package"; zip -q -0 "$BUILD/unsigned.apk" classes.dex lib/arm64-v8a/libparsvoice.so)
"$BT/zipalign" -P 16 -f 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
KEYSTORE="${PARSVOICE_KEYSTORE:?Set PARSVOICE_KEYSTORE to your private signing keystore}"
: "${FABOARD_STORE_PASS:?Set FABOARD_STORE_PASS privately}"
: "${FABOARD_KEY_PASS:?Set FABOARD_KEY_PASS privately}"
KEY_ALIAS="${FABOARD_KEY_ALIAS:-parsvoice}"
APK_VERSION="$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' app/src/main/AndroidManifest.xml | head -n 1)"
APK="$BUILD/out/FaBoard-v$APK_VERSION-arm64.apk"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" --ks-pass env:FABOARD_STORE_PASS --key-pass env:FABOARD_KEY_PASS --out "$APK" "$BUILD/aligned.apk"
"$BT/apksigner" verify --verbose "$APK"
echo "APK: $APK"
