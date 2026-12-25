#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
jars=${ROBO_JARS:-/tmp/robo}
out=$(mktemp -d)
trap 'rm -rf -- "$out"' EXIT
mkdir -p "$out/com/android/tools"
printf "android_resource_apk=%s/build/kukuO.apk\nandroid_merged_manifest=%s/AndroidManifest.xml\nandroid_custom_package=app.weizhuang.biji\n" "$PWD" "$PWD" > "$out/com/android/tools/test_config.properties"
java com.sun.tools.javac.Main -encoding UTF-8 -source 8 -target 8 -cp "libs/core-3.5.3.jar:libs/snakeyaml-2.3.jar:${ANDROID_JAR:-/tmp/sdk/android-35/android.jar}:$(printf "%s:" "$jars"/*.jar)" -d "$out" src/*.java tests/AndroidTest.java
java --add-opens java.base/java.io=ALL-UNNAMED -Drobolectric.offline=true -Drobolectric.dependency.dir="$jars" -cp "libs/core-3.5.3.jar:libs/snakeyaml-2.3.jar:$out:$jars/*" org.junit.runner.JUnitCore app.weizhuang.biji.AndroidTest
