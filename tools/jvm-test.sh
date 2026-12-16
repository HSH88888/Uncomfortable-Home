#!/bin/sh
# JVM 단위 테스트 — 기기 없이 PC JVM 에서 Rust 엔진을 부른다.
#
#   sh tools/jvm-test.sh
#
# 1) ih-jni 를 x86_64-linux 로 빌드해 libihcore.so 로 둔다
# 2) Core.java · Updates.java · 테스트를 javac 로 컴파일한다 (Android 불필요)
# 3) java -Djava.library.path 로 실행한다
set -eu

cd "$(dirname "$0")/.."
ROOT=$(pwd)
JDK=${JAVA_HOME:-/workspace/toolchain/jdk17}
export PATH="${CARGO_HOME:-/workspace/.cargo}/bin:$JDK/bin:$PATH"
export CARGO_HOME=${CARGO_HOME:-/workspace/.cargo}
export RUSTUP_HOME=${RUSTUP_HOME:-/workspace/.rustup}

OUT=build/jvm
rm -rf "$OUT"
mkdir -p "$OUT/classes"

echo "==> 1/3 Rust 코어 테스트 (cargo test --offline)"
( cd rust && \
  CARGO_TARGET_X86_64_UNKNOWN_LINUX_GNU_LINKER=/workspace/toolchain/cc-gnu.sh \
  cargo test --offline -p ih-core 2>&1 | tail -5 )

echo "==> 2/3 x86_64 JNI 라이브러리"
( cd rust && \
  CARGO_TARGET_X86_64_UNKNOWN_LINUX_GNU_LINKER=/workspace/toolchain/cc-gnu.sh \
  cargo build --offline -p ih-jni --release --target x86_64-unknown-linux-gnu )
cp rust/target/x86_64-unknown-linux-gnu/release/libihcore.so "$OUT/libihcore.so"

echo "==> 3/3 JVM 테스트"
"$JDK/bin/javac" -nowarn -d "$OUT/classes" \
    app/src/com/hsh/inconvenienthome/Core.java \
    app/src/com/hsh/inconvenienthome/Updates.java \
    app/src/com/hsh/inconvenienthome/Cover.java \
    tools/jvm/TestCore.java
"$JDK/bin/java" -Djava.library.path="$OUT" -cp "$OUT/classes" com.hsh.inconvenienthome.TestCore
