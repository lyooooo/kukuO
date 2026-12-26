#!/bin/bash
# Linux JNI smoke test with disposable inputs only. Does not emulate Android SAF.
set -eu
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
cp "$ANDROID_NDK_HOME"/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/include/jni.h "$tmp/"
gcc -I"$tmp" -Wall -Werror tests/birth_flags.c -o "$tmp/flags"
"$tmp/flags"
gcc -I"$tmp" -Wall -Werror -fPIC -shared native/filebirth.c -o "$tmp/host.so"
cat > "$tmp/FileBirth.java" <<'JAVA'
package app.weizhuang.biji;
public class FileBirth {
 static native long probe(int fd);
 public static void main(String[] args) {
  System.load(args[0]);
  long born=probe(3);
  if(born<=0||probe(4)!=-4100||probe(-1)!=-9)throw new AssertionError();
  System.out.println(born);
 }
}
JAVA
java com.sun.tools.javac.Main -d "$tmp" "$tmp/FileBirth.java"
echo first > "$tmp/sample.md"
run_birth_probe(){
 java -cp "$tmp" app.weizhuang.biji.FileBirth "$tmp/host.so" 3<"$tmp/sample.md" 4</dev/null
}
first=$(run_birth_probe)
sleep 1
echo second >> "$tmp/sample.md"
second=$(run_birth_probe)
test "$first" = "$second"
test "$((first/1000))" = "$(stat -c %W "$tmp/sample.md")"
test "$((first/1000))" -lt "$(stat -c %Y "$tmp/sample.md")"
echo 'PASS: read-only JNI statx metadata, edit, invalid and non-regular descriptors'
