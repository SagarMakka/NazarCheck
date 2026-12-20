#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
export PATH="${BUILD_TOOLS:-$ANDROID_HOME/build-tools/35.0.0}:$ANDROID_HOME/platform-tools:$PATH"
export ANDROID_JAR="${ANDROID_JAR:-$ANDROID_HOME/platforms/android-36/android.jar}"
export BUILD_TOOLS="${BUILD_TOOLS:-$ANDROID_HOME/build-tools/35.0.0}"
mkdir -p build/qa
cp tests/android/{Smoke.java,AndroidManifest.xml} build/qa/
mkdir -p build/qa/{bin,dex}
aapt2 link -I "$ANDROID_JAR" --manifest build/qa/AndroidManifest.xml -o build/qa/test.apk
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$BUILD_TOOLS/core-lambda-stubs.jar:$ANDROID_JAR" -cp build/classes -d build/qa/bin build/qa/Smoke.java
d8 --min-api 26 --lib "$ANDROID_JAR" --classpath build/classes --output build/qa/dex $(find build/qa/bin -name '*.class')
(cd build/qa/dex; zip -q ../test.apk classes.dex)
zipalign -f 4 build/qa/test.apk build/qa/test-unsigned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --out build/qa/QA.apk build/qa/test-unsigned.apk
