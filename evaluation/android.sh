#!/usr/bin/env bash
# Android API 34 simulation, including the production ONNX runtime.
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
sdk="${ANDROID_HOME:?Android SDK required}"
deps=${TEST_DEPS:-"$work/deps"}
ort=${TEST_ORT:-"$work/ort.jar"}
platform=${TEST_PLATFORM:-"$sdk/platforms/android-35/android.jar"}
fetch_jar(){
  local path=$1 target=$2 digest=$3 host
  for host in https://maven-central.storage-download.googleapis.com/maven2 https://repo.maven.apache.org/maven2;do
    if curl -fsSL --max-time 120 --retry 2 --retry-max-time 30 "$host/$path" -o "$target" &&
       echo "$digest  $target" | sha256sum -c -;then return 0;fi
  done
  return 1
}
android_jar(){
  local version=$1 file="android-all-instrumented-$1.jar"
  fetch_jar "org/robolectric/android-all-instrumented/$version/$file" "$deps/$file" "$2"
}
if [[ -z "${TEST_DEPS:-}" ]]; then
  mvn -B -q -f evaluation/pom.xml dependency:copy-dependencies -DoutputDirectory="$deps"
  android_jar 14-robolectric-10818077-i7 3fdac2d463f431c6b8d83b9d0ca739e795de75fffedee648c6761bd4bd864701
  android_jar 15-robolectric-12650502-i7 33c2d7cc4186d4605269d5d411fa1818972c5b30a9f70bfbbd3d430b076af52f
fi
if [[ ! -f "$ort" ]]; then
  fetch_jar com/microsoft/onnxruntime/onnxruntime/1.21.0/onnxruntime-1.21.0.jar "$ort" 5b57b8c6303303f8d8cbed7f787f31611718b746ab2fa45c888c9df153f1b3c2
fi
echo "5b57b8c6303303f8d8cbed7f787f31611718b746ab2fa45c888c9df153f1b3c2  $ort" | sha256sum -c -
if [[ ! -f assets/dino.onnx ]];then
  curl --retry 3 -fsSL https://huggingface.co/Xenova/dinov2-small/resolve/main/onnx/model.onnx -o "$work/model"
  echo "$(cut -d' ' -f1 model.sha256)  $work/model" | sha256sum -c -
  cp "$work/model" assets/dino.onnx
fi
sha256sum -c model.sha256
mkdir -p "$work/classes/com/android/tools" "$work/aar"
for f in "$deps"/*.aar;do unzip -p "$f" classes.jar > "$work/aar/$(basename "$f").jar";done
cat > "$work/classes/com/android/tools/test_config.properties" <<CFG
android_merged_manifest=$PWD/AndroidManifest.xml
android_merged_assets=$PWD/assets
android_resource_apk=$work/base.apk
android_merged_resources=$PWD/res
android_custom_package=app.stratalens.offline
CFG
export PATH="$sdk/build-tools/35.0.0:$PATH"
aapt2 compile --dir res -o "$work/res.zip"
aapt2 link -I "$platform" --manifest AndroidManifest.xml -o "$work/base.apk" "$work/res.zip" -A assets -0 onnx -0 bin
cp="$work/classes:$deps/*:$work/aar/*:$ort"
javac -encoding UTF-8 -cp "$platform:$cp" -d "$work/classes" src/*.java test/*.java
args=()
if [[ -n "${FIELD_FIXTURES:-}" ]];then
  args+=("-Dfield.samples=$FIELD_FIXTURES/fieldtest" "-Dtest.teeth=$FIELD_FIXTURES/toothtest"
    "-Dfield.crystals=$FIELD_FIXTURES/geo15/photos" "-Dshore=$FIELD_FIXTURES/df13imgs" "-Dtest.samples=$FIELD_FIXTURES/held.txt")
fi
if [[ -n "${SMOKY_FIXTURES:-}" ]];then args+=("-Dfield.smoky=$SMOKY_FIXTURES");fi
java "${args[@]}" -Drobolectric.dependency.dir="$deps" -cp "$cp" org.junit.runner.JUnitCore \
  app.stratalens.offline.PatchTest app.stratalens.offline.ZoomTest app.stratalens.offline.UpdatesTest app.stratalens.offline.CameraTest
