#!/bin/bash
set -e
SDK=$HOME/sdk
export JAVA_HOME=$(echo $HOME/sdk/jdk-*)
export PATH=$JAVA_HOME/bin:$PATH
BT=$SDK/android-14
PLAT=$SDK/android-34/android.jar
APP=$HOME/nihongo/app
OUT=$HOME/nihongo/build
KS=$HOME/nihongo/keystore/zaid-nihongo.jks
PASS=$(cat $HOME/nihongo/keystore/password.txt)

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "== aapt2 compile =="
"$BT/aapt2" compile --dir "$APP/res" -o "$OUT/res.zip"

echo "== aapt2 link =="
"$BT/aapt2" link -o "$OUT/base.apk" -I "$PLAT" \
  --manifest "$APP/AndroidManifest.xml" \
  -R "$OUT/res.zip" -A "$APP/assets" \
  --java "$OUT/gen" \
  --min-sdk-version 24 --target-sdk-version 34 \
  --version-code 13 --version-name 1.4.4 \
  --no-version-vectors --auto-add-overlay

echo "== javac =="
find "$APP/src" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -nowarn -classpath "$PLAT" -d "$OUT/classes" @"$OUT/sources.txt" 2>&1 | grep -v "^warning:" | grep -v "bootstrap class path" || true
if [ ! -f "$OUT/classes/com/zaid/nihongo/MainActivity.class" ]; then echo "COMPILE FAILED"; exit 1; fi

echo "== d8 =="
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --lib "$PLAT" --min-api 24 --output "$OUT/dex" @"$OUT/classes.txt"

echo "== package dex =="
cd "$OUT/dex" && zip -q -X "$OUT/base.apk" classes.dex && cd "$OUT"

echo "== zipalign =="
"$BT/zipalign" -p -f 4 "$OUT/base.apk" "$OUT/aligned.apk"

echo "== sign =="
"$BT/apksigner" sign --ks "$KS" --ks-key-alias nihongo --ks-pass "pass:$PASS" \
  --min-sdk-version 21 --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out "$OUT/JapaneseKana-1.4.4.apk" "$OUT/aligned.apk"

echo "== verify =="
"$BT/apksigner" verify --min-sdk-version 24 --verbose --print-certs "$OUT/JapaneseKana-1.4.4.apk"
ls -l "$OUT/JapaneseKana-1.4.4.apk"
