#!/bin/bash
set -eu
cd "$(dirname "$0")"
tmp=$(mktemp -d)
echo "package app.weizhuang.biji; class MainTemplate { static final String VALUE=$(sed -n 's/^ static final String DEFAULT=//p' src/Main.java) }" > "$tmp/MainTemplate.java"
java com.sun.tools.javac.Main -encoding UTF-8 -d "$tmp" src/Notes.java tests/Test.java "$tmp/MainTemplate.java"
java -ea -cp "$tmp" app.weizhuang.biji.Test
python3 tests/sql.py
python3 tests/drawer.py
python3 tests/readonly.py
json=${JSON_JAR:-/tmp/sdk/test-json.jar}
android=${ANDROID_JAR:-/tmp/sdk/android-35/android.jar}
if [ -f "$json" ] && [ -f "$android" ]; then
 java com.sun.tools.javac.Main -encoding UTF-8 -cp "$android:$json:libs/core-3.5.3.jar:libs/snakeyaml-2.3.jar" -d "$tmp" src/*.java tests/VaultTest.java
 java -ea -cp "$tmp:$json:$android" app.weizhuang.biji.VaultTest
fi
