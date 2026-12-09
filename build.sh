#!/bin/zsh
# Builds and signs build/stem-remap.apk without Gradle (aapt2 + javac + d8 + apksigner).
set -euo pipefail
cd "${0:A:h}"
SDK=${ANDROID_HOME:-$HOME/Library/Android/sdk}
BT=$SDK/build-tools/36.0.0
JAR=$SDK/platforms/android-36/android.jar
JDK=/opt/homebrew/opt/openjdk@17/bin
KS=${KEYSTORE:-$HOME/.android/debug.keystore}

rm -rf build && mkdir -p build/res build/classes build/dex

if [[ ! -f $KS ]]; then
  mkdir -p "${KS:h}"
  $JDK/keytool -genkeypair -keystore "$KS" -storepass android -keypass android \
    -alias androiddebugkey -dname "CN=Android Debug,O=Android,C=US" \
    -keyalg RSA -keysize 2048 -validity 10000
fi

$BT/aapt2 compile --dir res -o build/res/res.zip
$BT/aapt2 link -I "$JAR" --manifest AndroidManifest.xml -o build/unsigned.apk build/res/res.zip
$JDK/javac -source 8 -target 8 -bootclasspath "$JAR" -Xlint:-options \
  -d build/classes $(find src -name '*.java')
$BT/d8 --release --min-api 30 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q ../unsigned.apk classes.dex)
$BT/zipalign -f -p 4 build/unsigned.apk build/aligned.apk
$BT/apksigner sign --ks "$KS" --ks-pass pass:android --out build/stem-remap.apk build/aligned.apk
$BT/apksigner verify build/stem-remap.apk
echo "ok: build/stem-remap.apk"
