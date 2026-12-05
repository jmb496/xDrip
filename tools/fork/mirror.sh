#!/usr/bin/env bash
# Bring the Linux-side build mirror (~/xdrip-build) up to date with the project on D:.
#   tools/fork/mirror.sh            copy the current working tree (uncommitted edits included), for dev builds
#   tools/fork/mirror.sh --at <sha> check out exactly that commit, clean, for release builds (no edits)
# Never edit files in the mirror; it is overwritten. It cannot push (push URL disabled).
set -euo pipefail
source "$(dirname "$0")/env.sh"
if [ ! -d "$XDRIP_BUILD/.git" ]; then
  git clone -q "$XDRIP_SRC" "$XDRIP_BUILD"
  git -C "$XDRIP_BUILD" remote set-url --push origin DISABLED-build-mirror-do-not-push
  echo "sdk.dir=$ANDROID_HOME" > "$XDRIP_BUILD/local.properties"
fi
# Files on D: all look executable (0777); don't copy modes, and don't let git in the mirror report them.
git -C "$XDRIP_BUILD" config core.fileMode false
if [ "${1:-}" = "--at" ]; then
  git -C "$XDRIP_BUILD" fetch -q --tags origin
  # On a branch named master: upstream's version name appends the branch name unless it is master.
  git -C "$XDRIP_BUILD" checkout -q -f -B master "$2"
  git -C "$XDRIP_BUILD" clean -q -fdx -e local.properties
else
  rsync -rlt --delete \
    --exclude=/.git/ --exclude=build/ --exclude=.gradle/ --exclude=.kotlin/ --exclude=/local.properties \
    --exclude=/releases/ --exclude=/.vscode/ --exclude=/.idea/ --exclude=/_bmad/render/ \
    "$XDRIP_SRC/" "$XDRIP_BUILD/"
  chmod +x "$XDRIP_BUILD/gradlew" "$XDRIP_BUILD"/tools/fork/*.sh
fi
