#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK folder}"
bt="${BUILD_TOOLS:-$ANDROID_HOME/build-tools/35.0.0}"
api="${ANDROID_JAR:-$ANDROID_HOME/platforms/android-36/android.jar}"
out=build
rm -rf "$out"
mkdir -p "$out"/{gen,classes,dex}
"$bt/aapt2" compile --dir res -o "$out/res.zip"
"$bt/aapt2" link -I "$api" --manifest AndroidManifest.xml -A assets --java "$out/gen" -o "$out/base.apk" "$out/res.zip"
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -source 8 -target 8 -bootclasspath "$bt/core-lambda-stubs.jar:$api" -d "$out/classes" $(find src "$out/gen" -name '*.java')
"$bt/d8" --release --min-api 26 --lib "$api" --output "$out/dex" $(find "$out/classes" -name '*.class')
(cd "$out/dex" && zip -q ../base.apk classes*.dex)
"$bt/zipalign" -f 4 "$out/base.apk" "$out/aligned.apk"
: "${KEYSTORE:?Set KEYSTORE to your .p12 keystore and KS_PASS to its password}"
"$bt/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --out "$out/NazarCheck-2.0.apk" "$out/aligned.apk"
"$bt/apksigner" verify --verbose --print-certs "$out/NazarCheck-2.0.apk"
