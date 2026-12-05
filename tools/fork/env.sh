# Toolchain for building the xDrip fork. Usage: source tools/fork/env.sh
# Versions are installed by tools/fork/setup-toolchain.sh.
# The project lives on D: (XDRIP_SRC) so the owner can see and back it up; Gradle runs in a Linux-side
# mirror (XDRIP_BUILD) because builds on /mnt/d are several times slower. See tools/fork/mirror.sh.
export XDRIP_SRC="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
export XDRIP_BUILD="${XDRIP_BUILD:-$HOME/xdrip-build}"
export JAVA_HOME="${XDRIP_JAVA_HOME:-$(ls -d "$HOME"/.local/toolchains/jdk-17* 2>/dev/null | sort | tail -1)}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
