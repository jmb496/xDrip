# Toolchain for building the xDrip fork. Usage: source tools/fork/env.sh
# Versions are installed by tools/fork/setup-toolchain.sh.
export JAVA_HOME="${XDRIP_JAVA_HOME:-$(ls -d "$HOME"/.local/toolchains/jdk-17* 2>/dev/null | sort | tail -1)}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
