#!/bin/bash
# Fork modification notice: Android NDK build for the AGPL Panchang component; upstream build script portions retain Apache-2.0 terms.
# Builds and signs build/tvos-home.apk with plain SDK tools (no Gradle).
set -euo pipefail
cd "$(dirname "$0")"

# JDK 17+ and the Android SDK (build-tools 34.0.0, platform android-34). Override with the usual
# variables: JAVA_HOME, ANDROID_HOME (or ANDROID_SDK_ROOT).
if [ -z "${JAVA_HOME:-}" ] && [ -d "$HOME/.local/jdk-17.0.20.1+1/Contents/Home" ]; then
    JAVA_HOME="$HOME/.local/jdk-17.0.20.1+1/Contents/Home"
fi
if [ -n "${JAVA_HOME:-}" ]; then export JAVA_HOME; export PATH="$JAVA_HOME/bin:$PATH"; fi
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
[ -d "$SDK" ] || SDK="$HOME/Android/Sdk"  # Linux default
BT="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-34/android.jar"
for f in "$BT/aapt2" "$BT/d8" "$JAR"; do
    [ -e "$f" ] || { echo "Missing $f — install build-tools 34.0.0 and platform android-34 (sdkmanager), or set ANDROID_HOME." >&2; exit 1; }
done
command -v javac >/dev/null || { echo "javac not found — install JDK 17+ or set JAVA_HOME." >&2; exit 1; }

rm -rf build && mkdir -p build/gen build/classes build/dex

# Pin the upstream Panchang source to a reviewed commit for reproducible builds.
PANCHANG_COMMIT="9566403f663ab04a8fba67c946fe59ae9b1bb7d3"
curl --retry 3 --fail -L "https://github.com/vibzart/panchang/archive/${PANCHANG_COMMIT}.zip" -o build/panchang.zip
unzip -q build/panchang.zip -d build
mv "build/panchang-${PANCHANG_COMMIT}" build/panchang-src
# Rust's C char is unsigned on Android ARM; make Swiss Ephemeris error buffers target-portable.
for rust_file in build/panchang-src/crates/panchang-core/src/ephemeris.rs build/panchang-src/crates/panchang-core/src/sun.rs; do
    sed -i 's/\[0i8; ffi::SE_ERR_LEN\]/[0 as std::os::raw::c_char; ffi::SE_ERR_LEN]/g' "$rust_file"
done
# This engine selects Swiss Ephemeris' Moshier model; the optional JPL-file reader is never used.
# Android bionic hides fseeko/ftello declarations, so keep that dormant reader on stdio seek calls.
sed -i 's/#define FSEEK fseeko/#define FSEEK fseek/; s/#define FTELL ftello/#define FTELL ftell/' build/panchang-src/vendor/swisseph/swejpl.c
mkdir -p native/panchang-android/assets
cp build/panchang-src/python/panchang/data/festivals.yaml native/panchang-android/assets/festivals.yaml

# Build the Panchang engine for common Android TV ABIs.
command -v cargo >/dev/null || { echo "Rust toolchain is required to build the Panchang engine." >&2; exit 1; }
rustup target add aarch64-linux-android armv7-linux-androideabi
(cd native/panchang-android && cargo ndk -t arm64-v8a -t armeabi-v7a -o ../../build/native build --release)
mkdir -p build/native-apk/lib
for abi in arm64-v8a armeabi-v7a; do
    mkdir -p "build/native-apk/lib/${abi}"
    cp "build/native/${abi}/libpanchang_android.so" "build/native-apk/lib/${abi}/"
done

"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/linked.apk -I "$JAR" --manifest AndroidManifest.xml \
    -A assets --java build/gen --min-sdk-version 23 --target-sdk-version 34 \
    --version-code "${VERSION_CODE:-19}" --version-name "${VERSION_NAME:-2.5.0}" build/res.zip

find res -type f -name 'provider_*' | while read -r f; do
    base="$(basename "$f")"
    echo "drawable/${base%.*}#no_collapse"
done > build/aapt2_keep.cfg

"$BT/aapt2" optimize -o build/unsigned.apk \
    --collapse-resource-names --shorten-resource-paths \
    --resources-config-path build/aapt2_keep.cfg build/linked.apk

javac -encoding UTF-8 --release 11 -classpath "$JAR" \
    -d build/classes $(find src build/gen -name '*.java')
"$BT/d8" --release --min-api 23 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q ../unsigned.apk classes.dex)
(cd build/native-apk && zip -qr ../unsigned.apk lib)

"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk

# Signing. Release builds: RELEASE_KEYSTORE + RELEASE_KEYSTORE_PASS (the private key lives in the
# separate, private tvOS-Launcher-signing repo). Development builds: a local debug key, created on
# first use and never committed (it's in .gitignore).
if [ -n "${RELEASE_KEYSTORE:-}" ]; then
    [ -n "${RELEASE_KEYSTORE_PASS:-}" ] || { echo "Set RELEASE_KEYSTORE_PASS for $RELEASE_KEYSTORE" >&2; exit 1; }
    "$BT/apksigner" sign --ks "$RELEASE_KEYSTORE" --ks-pass env:RELEASE_KEYSTORE_PASS \
        --ks-key-alias "${RELEASE_KEY_ALIAS:-tvos-release}" --out build/tvos-home.apk build/aligned.apk
    echo "Signed with the release key"
else
    KS=debug.keystore
    if [ ! -f "$KS" ]; then
        keytool -genkeypair -keystore "$KS" -storepass android -keypass android -alias debug \
            -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=tvOS Launcher debug" >/dev/null
    fi
    "$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
        --out build/tvos-home.apk build/aligned.apk
    echo "Signed with the local debug key (development build)"
fi

echo "Built build/tvos-home.apk"
