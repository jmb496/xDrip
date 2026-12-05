#!/usr/bin/env bash
# Clean release build + full unit tests + sign with the fork key. See docs/fork/MAINTENANCE.md, Task 2.
# Usage: tools/fork/build-release.sh <fork-tag>      e.g. fork-2026.11.30-2
# Create and push the annotated fork tag FIRST: the app's version name comes from `git describe`, so the
# installed app then shows e.g. "fork-2026.11.30-2-2026.12.05", which lets Obtainium match it to the release.
set -euo pipefail
source "$(dirname "$0")/env.sh"
cd "$XDRIP_SRC"
FORK_TAG="${1:?Usage: build-release.sh <fork-tag> (tag the release commit first)}"
[ "$(git cat-file -t "$FORK_TAG" 2>/dev/null)" = "tag" ] || { echo "Refusing: $FORK_TAG is not an annotated tag."; exit 1; }
[ "$(git describe --exact-match "$FORK_TAG^{commit}" 2>/dev/null)" = "$FORK_TAG" ] || { echo "Refusing: another tag on that commit would change the version name."; exit 1; }
[ -z "$(git status --porcelain --untracked-files=no)" ] || { echo "Refusing: working tree not clean."; exit 1; }
KEYDIR="$HOME/.xdrip-signing"
[ -f "$KEYDIR/keystore.properties" ] || { echo "Missing $KEYDIR/keystore.properties"; exit 1; }
# shellcheck disable=SC1091
source "$KEYDIR/keystore.properties"   # defines KEYSTORE, KEY_ALIAS, STORE_PASS
export STORE_PASS
BT="$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)"
COMMIT="$(git rev-parse "$FORK_TAG^{commit}")"
UP_TAG="$(git describe --tags --abbrev=0 --match '20[0-9][0-9].[0-9][0-9].[0-9][0-9]' "$COMMIT")"
SHA="$(git rev-parse --short=9 "$COMMIT")"
# APKs go to D:\CodeProjects\xdrip\releases (ignored by git via .git/info/exclude) and to GitHub releases.
OUT_DIR="$XDRIP_SRC/releases"; mkdir -p "$OUT_DIR" "$HOME/xdrip-logs"
LOG="$HOME/xdrip-logs/release-$UP_TAG-$SHA.log"
echo "Building $FORK_TAG ($UP_TAG + fork @ $SHA) (log: $LOG)"
# Build the exact commit in the Linux-side mirror: clean checkout, no uncommitted edits.
"$XDRIP_SRC/tools/fork/mirror.sh" --at "$COMMIT"
cd "$XDRIP_BUILD"
./gradlew --no-daemon clean assembleProdRelease testProdReleaseUnitTest >"$LOG" 2>&1 || { tail -40 "$LOG"; echo "BUILD OR TESTS FAILED"; exit 1; }
python3 - "$PWD/app/build/test-results/testProdReleaseUnitTest" <<'PY'
import sys,glob,re
t=f=e=0
for p in glob.glob(sys.argv[1]+'/*.xml'):
    m=re.search(r'tests="(\d+)" skipped="\d+" failures="(\d+)" errors="(\d+)"',open(p).read())
    t+=int(m[1]);f+=int(m[2]);e+=int(m[3])
print(f"Unit tests: {t} run, {f} failures, {e} errors")
sys.exit(1 if f or e or t==0 else 0)
PY
UNSIGNED="$XDRIP_BUILD/app/build/outputs/apk/prod/release/app-prod-release-unsigned.apk"
OUT="$OUT_DIR/xdrip-fork-$UP_TAG-$SHA.apk"
"$BT/zipalign" -f -p 4 "$UNSIGNED" "$OUT.aligned"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" --ks-pass env:STORE_PASS --out "$OUT" "$OUT.aligned"
rm -f "$OUT.aligned" "$OUT.idsig"
"$BT/apksigner" verify --print-certs "$OUT" | grep -m1 "SHA-256"
(cd "$OUT_DIR" && sha256sum "$(basename "$OUT")" > "$(basename "$OUT").sha256")
VN="$("$BT/aapt2" dump badging "$OUT" | sed -n "s/.*versionName='\([^']*\)'.*/\1/p")"
echo "App version name: $VN"
case "$VN" in "$FORK_TAG"-20*) ;; *) echo "WARNING: version name does not start with $FORK_TAG (Obtainium may not match it)";; esac
echo "Release APK: $OUT"
