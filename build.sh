#!/bin/bash
set -eu
cd "$(dirname "$0")"
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/tmp/sdk}}
bt=${BUILD_TOOLS:-$sdk/build-tools/35.0.0}
[ -d "$bt" ] || bt=$sdk/android-15
jar=$sdk/platforms/android-35/android.jar
[ -f "$jar" ] || jar=$sdk/android-35/android.jar
out=$(mktemp -d)
trap 'rm -rf -- "$out"' EXIT
bash native/build.sh "$out"
mkdir -p "$out/license"
cp LICENSE "$out/license/kukuO-LICENSE.txt"
mkdir "$out/classes"
java com.sun.tools.javac.Main -encoding UTF-8 -source 8 -target 8 -classpath "$jar:libs/core-3.5.3.jar:libs/snakeyaml-2.3.jar" -d "$out/classes" src/*.java
(cd "$out/classes"; zip -qr ../app.jar .)
java -cp "$bt/lib/d8.jar" com.android.tools.r8.R8 --release --pg-conf shrink.pro --min-api 26 --lib "$jar" --output "$out" "$out/app.jar" libs/core-3.5.3.jar libs/snakeyaml-2.3.jar
"$bt/aapt" package --ignore-assets "Medium.ttf" -f -M AndroidManifest.xml -S res -A assets -A "$out/license" -I "$jar" -F "$out/base.apk"
(cd "$out"; zip -9q base.apk classes.dex lib/*/libfilebirth.so)
"$bt/zipalign" -f 4 "$out/base.apk" "$out/aligned.apk"
mkdir -p build
cp "$out/aligned.apk" build/kukuO-unsigned.apk
if [[ -n ${KEYSTORE:-} ]]; then
  : "${KS_PASS:?Set KS_PASS to the keystore password}"
  export KS_PASS
  args=(--ks "$KEYSTORE" --ks-pass env:KS_PASS)
  if [[ -n ${KEY_ALIAS:-} ]]; then args+=(--ks-key-alias "$KEY_ALIAS"); fi
  if [[ -n ${KEY_PASS:-} ]]; then export KEY_PASS; args+=(--key-pass env:KEY_PASS); fi
else
  echo 'Local test only. Using a disposable key. To upgrade an install, set KEYSTORE and KS_PASS.' >&2
  keytool -genkeypair -keystore "$out/test.p12" -storepass android -alias debug -keyalg RSA -keysize 2048 -validity 365 -dname 'CN=kukuO disposable debug'
  args=(--ks "$out/test.p12" --ks-pass pass:android)
fi
"$bt/apksigner" sign "${args[@]}" --out build/kukuO.apk "$out/aligned.apk"
"$bt/apksigner" verify --verbose build/kukuO.apk
