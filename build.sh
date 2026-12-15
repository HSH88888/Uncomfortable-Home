#!/bin/sh
# 불편한 홈 화면 v1.0.0 빌드 — Rust 엔진(arm64) + 얇은 Java 껍데기 + 릴리스 서명.
#
#   sh build.sh             # 전체 빌드 → dist/InconvenientHome-v1.0.0.apk
#   sh build.sh --no-rust   # Rust 는 그대로 두고 앱만 다시 빌드
#
# Gradle 없이 aapt2 → javac → d8 → zipalign → apksigner 순서로 만든다.
set -eu

cd "$(dirname "$0")"
ROOT=$(pwd)

SDK=${ANDROID_SDK_ROOT:-/workspace/toolchain/android-sdk}
BT="$SDK/build-tools/34.0.0"
PLATFORM="$SDK/platforms/android-34/android.jar"
JDK=${JAVA_HOME:-/workspace/toolchain/jdk17}
CARGO_BIN=${CARGO_HOME:-/workspace/.cargo}/bin
NDK_CLANG="$SDK/ndk/aarch64-linux-android26-clang.sh"
HOST_LINKER=/workspace/toolchain/cc-gnu.sh

VERSION=1.0.0
VCODE=1
KS=app/inconvenienthome.jks
KS_PASS=ihome2026

export PATH="$CARGO_BIN:$JDK/bin:$PATH"
export CARGO_HOME=${CARGO_HOME:-/workspace/.cargo}
export RUSTUP_HOME=${RUSTUP_HOME:-/workspace/.rustup}
export JAVA_HOME="$JDK"

BUILD=build
DIST=dist

echo "==> 1/6 Rust 엔진 (ih-core + JNI, arm64-v8a, opt-level=z · lto)"
if [ "${1:-}" != "--no-rust" ]; then
    ( cd rust && \
      CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$NDK_CLANG" \
      CARGO_TARGET_X86_64_UNKNOWN_LINUX_GNU_LINKER="$HOST_LINKER" \
      cargo build -p ih-jni --release --target aarch64-linux-android --offline )
fi
SO=rust/target/aarch64-linux-android/release/libihcore.so
[ -f "$SO" ] || { echo "!! $SO 가 없습니다. Rust 빌드가 실패했습니다."; exit 1; }

echo "==> 2/6 리소스 컴파일 (aapt2)"
rm -rf "$BUILD"
mkdir -p "$BUILD/res" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex" "$DIST"
"$BT/aapt2" compile --dir app/res -o "$BUILD/res/resources.zip"

echo "==> 3/6 리소스 링크 + Manifest + assets(글꼴)"
"$BT/aapt2" link \
    -o "$BUILD/base.apk" \
    -I "$PLATFORM" \
    --manifest app/AndroidManifest.xml \
    -A app/assets \
    -R "$BUILD/res/resources.zip" \
    --java "$BUILD/gen" \
    --min-sdk-version 30 \
    --target-sdk-version 34 \
    --auto-add-overlay

echo "==> 4/6 Java 컴파일 (순수 Java, AndroidX 없음)"
find app/src "$BUILD/gen" -name '*.java' > "$BUILD/sources.txt"
if ! "$JDK/bin/javac" -nowarn -source 8 -target 8 \
    -bootclasspath "$PLATFORM" -classpath "$PLATFORM:$BT/core-lambda-stubs.jar" \
    -d "$BUILD/classes" @"$BUILD/sources.txt" > "$BUILD/javac.log" 2>&1; then
    echo "!! Java 컴파일 실패:"
    grep -v "^Note:" "$BUILD/javac.log" | head -40
    exit 1
fi

echo "==> 5/6 dex (d8)"
find "$BUILD/classes" -name '*.class' > "$BUILD/classes.txt"
"$BT/d8" --release --min-api 30 --lib "$PLATFORM" --output "$BUILD/dex" @"$BUILD/classes.txt"

echo "==> 6/6 APK 묶기 + 정렬 + 서명"
python3 tools/pack_apk.py "$BUILD/base.apk" "$BUILD/dex/classes.dex" "$SO" "$BUILD/packed.apk"
"$BT/zipalign" -f 4 "$BUILD/packed.apk" "$BUILD/aligned.apk"

if [ ! -f "$KS" ]; then
    echo "==> 새 키스토어를 만듭니다: $KS"
    "$JDK/bin/keytool" -genkeypair -v -keystore "$KS" -alias ihome \
        -keyalg RSA -keysize 2048 -validity 10950 \
        -storetype PKCS12 -storepass "$KS_PASS" -keypass "$KS_PASS" \
        -dname "CN=HSH88888, OU=Inconvenient Home, O=HSH88888, L=Seoul, C=KR"
fi

"$BT/apksigner" sign \
    --ks "$KS" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
    --ks-key-alias ihome \
    --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true \
    --min-sdk-version 24 \
    --out "$DIST/InconvenientHome-v$VERSION.apk" "$BUILD/aligned.apk"
"$BT/apksigner" verify --verbose --print-certs "$DIST/InconvenientHome-v$VERSION.apk" | head -10

SZ=$(wc -c < "$DIST/InconvenientHome-v$VERSION.apk")
echo
echo "==> 완료: $DIST/InconvenientHome-v$VERSION.apk  (${SZ} bytes = $(awk "BEGIN{printf \"%.2f\", $SZ/1024}") KB)"
