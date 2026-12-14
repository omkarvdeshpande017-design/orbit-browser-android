#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sdk=${ANDROID_HOME:-}
tools=${BUILD_TOOLS:-$sdk/build-tools/36.0.0}
platform=${ANDROID_JAR:-$sdk/platforms/android-36/android.jar}
if [[ ! -x "$tools/aapt2" || ! -f "$platform" ]]; then
    echo "Install Android SDK Platform 36 and Build Tools 36.0.0 and set ANDROID_HOME." >&2
    exit 1
fi
src=app/src/main
pkg=io/github/omkarvdeshpande017/orbit
mkdir -p build
tmp=$(mktemp -d "$PWD/build/stage.XXXXXXXX")
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp"/{gen,classes,dex,tests}
javac --release 8 -encoding UTF-8 -d "$tmp/tests" "$src/java/$pkg/Navigation.java" tests/NavigationTest.java
java -cp "$tmp/tests" io.github.omkarvdeshpande017.orbit.NavigationTest
"$tools/aapt2" compile --dir "$src/res" -o "$tmp/res.zip"
"$tools/aapt2" link -I "$platform" --manifest "$src/AndroidManifest.xml" --java "$tmp/gen" -o "$tmp/app.apk" "$tmp/res.zip"
javac --release 8 -encoding UTF-8 -classpath "$platform" -d "$tmp/classes" "$src/java/$pkg/"*.java "$tmp/gen/$pkg/R.java"
jar cf "$tmp/classes.jar" -C "$tmp/classes" .
"$tools/d8" --release --min-api 28 --lib "$platform" --output "$tmp/dex" "$tmp/classes.jar"
(cd "$tmp/dex" && zip -q -0 ../app.apk classes.dex)
"$tools/zipalign" -f 4 "$tmp/app.apk" build/Orbit-unsigned.apk
"$tools/zipalign" -c 4 build/Orbit-unsigned.apk
echo 'Built build/Orbit-unsigned.apk'
