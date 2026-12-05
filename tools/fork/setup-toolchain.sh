#!/usr/bin/env bash
# Installs the build toolchain without sudo: JDK 17 (Temurin) and the Android SDK pieces that
# upstream's app/build.gradle needs. Safe to re-run. Edit the versions below if upstream raises them.
set -euo pipefail
JDK_MAJOR=17
SDK_PACKAGES=("platform-tools" "platforms;android-36" "build-tools;36.0.0")
CMDLINE_TOOLS_ZIP="commandlinetools-linux-13114758_latest.zip"

mkdir -p "$HOME/.local/toolchains" "$HOME/Android/Sdk/cmdline-tools"
if ! ls -d "$HOME"/.local/toolchains/jdk-${JDK_MAJOR}* >/dev/null 2>&1; then
  echo "Installing JDK ${JDK_MAJOR}"
  curl -sSL -o /tmp/jdk.tar.gz "https://api.adoptium.net/v3/binary/latest/${JDK_MAJOR}/ga/linux/x64/jdk/hotspot/normal/eclipse"
  tar xzf /tmp/jdk.tar.gz -C "$HOME/.local/toolchains" && rm /tmp/jdk.tar.gz
fi
if [ ! -x "$HOME/Android/Sdk/cmdline-tools/latest/bin/sdkmanager" ]; then
  echo "Installing Android command-line tools"
  curl -sSL -o /tmp/clt.zip "https://dl.google.com/android/repository/${CMDLINE_TOOLS_ZIP}"
  python3 -c "import zipfile,sys;zipfile.ZipFile('/tmp/clt.zip').extractall(sys.argv[1])" "$HOME/Android/Sdk/cmdline-tools"
  mv "$HOME/Android/Sdk/cmdline-tools/cmdline-tools" "$HOME/Android/Sdk/cmdline-tools/latest"
  chmod +x "$HOME/Android/Sdk/cmdline-tools/latest/bin/"*
  rm /tmp/clt.zip
fi
source "$(dirname "$0")/env.sh"
yes | sdkmanager --sdk_root="$ANDROID_HOME" --licenses >/dev/null || true
sdkmanager --sdk_root="$ANDROID_HOME" "${SDK_PACKAGES[@]}" >/dev/null
REPO="$(cd "$(dirname "$0")/../.." && pwd)"
echo "sdk.dir=$ANDROID_HOME" > "$REPO/local.properties"
java -version 2>&1 | head -1
echo "Toolchain ready."
