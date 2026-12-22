#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK directory}"
: "${XPOSED_API:?Set XPOSED_API to api-82.jar}"
export PATH="${BUILD_TOOLS:-$ANDROID_HOME/build-tools/35.0.0}:$PATH"
sdk="${ANDROID_JAR:-$ANDROID_HOME/platforms/android-35/android.jar}"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p out "$work/classes"
javac --release 11 -d "$work/stubs" stubs/miui/security/SecurityManager.java
javac --release 11 -encoding UTF-8 -cp "$sdk:$XPOSED_API:$work/stubs" -d "$work/classes" src/*.java
jar cf "$work/main.jar" -C "$work/classes" .
d8 --min-api 33 --lib "$sdk" --classpath "$XPOSED_API" --classpath "$work/stubs" --output "$work" "$work/main.jar"
aapt2 compile --dir res -o "$work/res.zip"
aapt2 link -I "$sdk" --manifest AndroidManifest.xml -A assets -o "$work/base.apk" "$work/res.zip"
(cd "$work" && zip -q base.apk classes.dex)
zipalign -f 4 "$work/base.apk" "$work/aligned.apk"
umask 077
keys="$HOME/.android/hyperveil"
mkdir -p "$keys"
if [[ ! -e "$keys/local.p12" ]]; then
  openssl rand -hex 24 > "$keys/pass"
  keytool -genkeypair -keystore "$keys/local.p12" -alias hyperveil -keyalg RSA -keysize 3072 -validity 10000 -dname CN=HyperVeil -storepass:file "$keys/pass"
fi
apk=out/HyperVeil-0.1.1.apk
apksigner sign --ks "$keys/local.p12" --ks-pass "file:$keys/pass" --out "$apk" "$work/aligned.apk"
apksigner verify --verbose "$apk"
