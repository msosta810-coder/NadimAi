#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

tools_dir=$(mktemp -d)
trap 'rm -rf -- "$tools_dir"' EXIT

# The checkout specifies Gradle 9.3.1 but does not include its wrapper launcher or JAR.
curl --fail --silent --show-error --location --retry 3 \
  https://downloads.gradle.org/distributions/gradle-9.3.1-bin.zip \
  --output "$tools_dir/gradle.zip"
sha256sum --check <<< "b266d5ff6b90eada6dc3b20cb090e3731302e553a27c5d3e4df1f0d76beaff06  $tools_dir/gradle.zip"
unzip -q "$tools_dir/gradle.zip" -d "$tools_dir"

export ANDROID_HOME="$tools_dir/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
curl --fail --silent --show-error --location --retry 3 \
  https://dl.google.com/android/repository/commandlinetools-linux-14742923_latest.zip \
  --output "$tools_dir/android-tools.zip"
sha1sum --check <<< "48833c34b761c10cb20bcd16582129395d121b27  $tools_dir/android-tools.zip"
unzip -q "$tools_dir/android-tools.zip" -d "$tools_dir"
mkdir -p "$ANDROID_HOME/cmdline-tools"
mv "$tools_dir/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"

sdkmanager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
build_tools_version=36.0.0
(
  # sdkmanager closes its input once it has finished reading the license answers.
  set +o pipefail
  yes | "$sdkmanager" --sdk_root="$ANDROID_HOME" --licenses
)
"$sdkmanager" --sdk_root="$ANDROID_HOME" \
  "platform-tools" "platforms;android-37.0" "build-tools;$build_tools_version"

"$tools_dir/gradle-9.3.1/bin/gradle" --no-daemon -PnetlifyDownload=true :app:assembleDebug

apk=app/build/outputs/apk/debug/app-debug.apk
"$ANDROID_HOME/build-tools/$build_tools_version/apksigner" verify "$apk"

install -Dm644 site/index.html dist/index.html
install -Dm644 app/src/main/res/mipmap-xxxhdpi/ic_launcher.png dist/icon.png
install -Dm644 app/src/main/res/font/ibm_plex_sans_arabic.ttf dist/ibm-plex-sans-arabic.ttf
install -Dm644 "$apk" dist/nadeem-debug.apk
