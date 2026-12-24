#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
out=$(mktemp -d)
cp="$out:${JSON_JAR:-/tmp/sdk/test-json.jar}:${ANDROID_JAR:-/tmp/sdk/android-35/android.jar}"
java com.sun.tools.javac.Main -encoding UTF-8 -cp "$cp" -d "$out" src/{Notes,Store,Trails,Vault}.java tests/CompileTheme.java
java -cp "$cp" app.weizhuang.biji.CompileTheme "$1" "$2"
