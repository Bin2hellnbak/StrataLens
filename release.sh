#!/usr/bin/env bash
set -euo pipefail
: "${CODE:?Set CODE to the next integer version}"
T=$(mktemp -d)
trap 'rm -rf "$T"' EXIT
mkdir -p out
if [[ -n "${SIGNING:-}" ]]; then
    printf '%s' "${SIGNING#*:}" | base64 -d > "$T/key.p12"
    export PASS="${SIGNING%%:*}" KEY="$T/key.p12"
    unset SIGNING
fi
: "${KEY:?Set STRATALENS_SIGNING in GitHub Actions secrets}"
: "${PASS:?Signing password is missing}"
A=${PLATFORM:-$ANDROID_HOME/platforms/android-35}/android.jar
BT=${BUILD_TOOLS:-$ANDROID_HOME/build-tools/35.0.0}
export PATH="$BT:$PATH"
if [[ ! -e assets/dino.onnx ]];then
    curl -fsSL --retry 3 https://huggingface.co/Xenova/dinov2-small/resolve/main/onnx/model.onnx -o assets/dino.onnx
fi
sha256sum -c model.sha256
if [[ -n "${ORT:-}" ]]; then cp "$ORT" "$T/ort.zip"; else
    curl -fsSL --retry 3 https://repo.maven.apache.org/maven2/com/microsoft/onnxruntime/onnxruntime-android/1.21.0/onnxruntime-android-1.21.0.aar -o "$T/ort.zip"
fi
echo "8b675e9680b8cc02dca706a5e3b4e35cc8506de5bdf206fdae68081cbd804414  $T/ort.zip" | sha256sum -c -
unzip -q "$T/ort.zip" -d "$T/ort"
mkdir -p "$T/classes" "$T/lib"
for abi in arm64-v8a armeabi-v7a x86_64;do cp -r "$T/ort/jni/$abi" "$T/lib/";done
javac -source 8 -target 8 -bootclasspath "$BT/core-lambda-stubs.jar:$A" -cp "$T/ort/classes.jar" -d "$T/classes" src/*.java
d8 --release --lib "$A" --min-api 24 --output "$T" "$T"/classes/app/stratalens/offline/*.class "$T/ort/classes.jar"
aapt2 compile --dir res -o "$T/res.zip"
sed "s/versionCode=\"[0-9]*\"/versionCode=\"$CODE\"/;s/versionName=\"[^\"]*\"/versionName=\"0.$CODE\"/" AndroidManifest.xml > "$T/AndroidManifest.xml"
aapt2 link -I "$A" --manifest "$T/AndroidManifest.xml" -o "$T/base.apk" "$T/res.zip" -A assets -0 onnx -0 bin
(cd "$T";zip -0qr base.apk classes.dex lib)
zipalign -f -P 16 4 "$T/base.apk" "$T/ready.apk"
apksigner sign --ks "$KEY" --ks-pass env:PASS --out out/StrataLens.apk "$T/ready.apk"
apksigner verify --print-certs out/StrataLens.apk | grep -F 'certificate SHA-256 digest: cc943c894d3fa4074773cd7ee4ef57ff27e753d4a878aa37d2a739321b5b7b16'
aapt dump badging out/StrataLens.apk > "$T/badging"
grep "app.stratalens.offline' versionCode='$CODE'" "$T/badging"
python3 package.py "$CODE"
