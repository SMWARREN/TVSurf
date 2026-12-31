#!/usr/bin/env bash
# Uses the SDK directly. All third-party binaries are checked before use.
set -euo pipefail
cd "$(dirname "$0")"
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
bt="${BUILD_TOOLS:-$sdk/build-tools/35.0.0}"
android="${ANDROID_JAR:-$sdk/platforms/android-35/android.jar}"
[[ -x "$bt/aapt2" && -f "$android" ]] || { echo 'Install SDK Platform 35 and Build Tools 35.0.0, or set BUILD_TOOLS and ANDROID_JAR.' >&2; exit 1; }
app=TVSurf
package=app.tvsurf.browser
path="${package//.//}"
mkdir -p build/deps out
fetch() {
    local url=$1 file=build/deps/$2 hash=$3
    if [[ ! -f "$file" ]]; then curl --fail --retry 3 --location --silent --show-error "$url" -o "$file"; fi
    echo "$hash  $file" | shasum -a 256 -c -
}
fetch https://repo.maven.apache.org/maven2/org/jsoup/jsoup/1.18.3/jsoup-1.18.3.jar jsoup.jar 5be1ccd3228ae5fd6eed1bd6d827bac2bc65b91c20e9957d16ea65f739f15302
fetch https://dl.google.com/dl/android/maven2/androidx/webkit/webkit/1.12.1/webkit-1.12.1.aar webkit.aar 18a0a51ad129e0c8563f031d46c8a7e61169f56ae84e562a0d75686941262111
fetch https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar json.jar 3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed
unzip -p build/deps/webkit.aar classes.jar > build/deps/webkit.jar
rm -rf build/classes build/test build/dex build/generated
mkdir -p build/{classes,test,dex,generated}
for script in assets/*.js; do node --check "$script"; done
sources=(src/Release.java src/Directory.java src/SiteInfo.java)
if [[ -f src/Site.java ]]; then sources+=(src/Site.java); fi
javac --release 8 -cp 'build/deps/*' -d build/test "${sources[@]}" tests/*.java
for test in tests/*.java; do
    class=$(basename "$test" .java)
    java -ea -cp 'build/test:build/deps/*' "$package.$class"
    echo "$class passed"
done
"$bt/aapt2" compile --dir res -o build/res.zip
"$bt/aapt2" link --java build/generated -A assets -o build/app.apk --manifest AndroidManifest.xml -I "$android" build/res.zip
javac --release 8 -cp "$android:build/deps/jsoup.jar:build/deps/webkit.jar" -d build/classes src/*.java "build/generated/$path/R.java"
"$bt/d8" --lib "$android" --min-api 22 --output build/dex "build/classes/$path/"*.class build/deps/jsoup.jar build/deps/webkit.jar
zip -qj build/app.apk build/dex/classes.dex
"$bt/zipalign" -f 4 build/app.apk build/unsigned.apk
if [[ "${1:-}" == "--unsigned" ]]; then exit 0; fi
key=build/debug.jks
if [[ ! -f "$key" ]]; then
    (umask 077; keytool -genkeypair -keystore "$key" -alias debug -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Local debug")
fi
"$bt/apksigner" sign --ks "$key" --ks-pass pass:android --out "out/$app-debug.apk" build/unsigned.apk
"$bt/apksigner" verify --verbose "out/$app-debug.apk"
