#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK directory}"

export PATH="${BUILD_TOOLS:-$ANDROID_HOME/build-tools/35.0.0}:$PATH"
sdk="${ANDROID_JAR:-$ANDROID_HOME/platforms/android-35/android.jar}"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p out "$work/classes" "$work/lib/arm64-v8a"
case "$(uname -s)" in
  Darwin) host=darwin-x86_64 ;;
  Linux) host=linux-x86_64 ;;
  *) echo "Use macOS or Linux"; exit 1 ;;
esac
ndk="${ANDROID_NDK_HOME:-$PWD/.tools/android-ndk-r27d}"
bin="$ndk/toolchains/llvm/prebuilt/$host/bin"
so="$work/lib/arm64-v8a/libhyperveil.so"
"$bin/aarch64-linux-android33-clang++" -std=c++17 -Wall -Wextra -Werror -Os -shared -fPIC \
  -fvisibility=hidden -fno-rtti -fno-exceptions -nostdlib++ -Wl,-z,defs,-z,max-page-size=16384 \
  -Wl,-soname,libhyperveil.so native/entry.cpp -llog -o "$so"
"$bin/llvm-nm" -D --defined-only "$so" | grep -E ' T native_init$'
aar="${LIBXPOSED_AAR:-.tools/api.aar}"
if [[ ! -f "$aar" ]]; then
  aar="$work/api.aar"
  curl -fsSL https://repo.maven.apache.org/maven2/io/github/libxposed/api/101.0.1/api-101.0.1.aar -o "$aar"
fi
echo "31ef4bd9d8e783354c0706ec29e5bd421011e73d20dbb01e08e9cf2658ba6047  $aar" | shasum -a 256 -c -
XPOSED_API="$work/api.jar"
unzip -p "$aar" classes.jar > "$XPOSED_API"
javac --release 11 -d "$work/stubs" stubs/miui/security/SecurityManager.java
javac --release 11 -encoding UTF-8 -cp "$sdk:$XPOSED_API:$work/stubs" -d "$work/classes" src/*.java
jar cf "$work/main.jar" -C "$work/classes" .
d8 --min-api 33 --lib "$sdk" --classpath "$XPOSED_API" --classpath "$work/stubs" --output "$work" "$work/main.jar"
aapt2 compile --dir res -o "$work/res.zip"
aapt2 link -I "$sdk" --manifest AndroidManifest.xml -o "$work/base.apk" "$work/res.zip"
zip -q "$work/base.apk" META-INF/xposed/{java_init.list,native_init.list,module.prop,scope.list}
(cd "$work" && zip -q base.apk classes.dex && zip -0q base.apk lib/arm64-v8a/libhyperveil.so)
zipalign -P 16 -f 4 "$work/base.apk" "$work/aligned.apk"
umask 077
keys="$HOME/.android/hyperveil"
mkdir -p "$keys"
if [[ ! -e "$keys/local.p12" ]]; then
  openssl rand -hex 24 > "$keys/pass"
  keytool -genkeypair -keystore "$keys/local.p12" -alias hyperveil -keyalg RSA -keysize 3072 -validity 10000 -dname CN=HyperVeil -storepass:file "$keys/pass"
fi
apk=out/HyperVeil-0.1.3.apk
apksigner sign --ks "$keys/local.p12" --ks-pass "file:$keys/pass" --out "$apk" "$work/aligned.apk"
apksigner verify --verbose "$apk"
