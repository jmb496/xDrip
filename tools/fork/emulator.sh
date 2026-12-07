#!/usr/bin/env bash
# Fork-only (story 1.10, D22). A virtual Android phone for Claude's own alarm checks: docs/fork/EMULATOR.md.
# It never replaces the owner's phone checklist: it has no real speaker, no Dexcom and not the owner's settings.
#
#   tools/fork/emulator.sh setup              one time per PC: download the emulator, create the virtual phone
#   tools/fork/emulator.sh start              boot it (no window, no sound on this PC), about 30 seconds
#   tools/fork/emulator.sh install [apk]      fresh install of a fork APK (default: newest xdrip-fork-*.apk in releases/)
#   tools/fork/emulator.sh prefs k:type:v ..  change app settings, e.g. falling_alert:boolean:true
#   tools/fork/emulator.sh falling            feed four made-up readings that drop fast enough to alert (after "install")
#   tools/fork/emulator.sh bg <mg/dl>         feed one made-up reading, timed now
#   tools/fork/emulator.sh watch [seconds]    print Android's alarm volume each time it changes (default 300 s)
#   tools/fork/emulator.sh log                the app's alarm lines since "falling" last cleared the log
#   tools/fork/emulator.sh stop               shut the virtual phone down
set -euo pipefail
SELF="$(readlink -f "$0")"
cd "$(git -C "$(dirname "$SELF")" rev-parse --show-toplevel)"
source tools/fork/env.sh
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
export ANDROID_SDK_ROOT="$SDK" PATH="$SDK/platform-tools:$PATH"
AVD=xdrip-fork
IMAGE='system-images;android-34;google_apis;x86_64'   # google_apis (not Play) so "adb root" works
PKG=com.eveningoutpost.dexdrip
PREFS="/data/data/$PKG/shared_prefs/${PKG}_preferences.xml"
LOG="$HOME/xdrip-logs/emulator.log"
SERIAL=emulator-5554                 # fixed by "-port 5554" below
START_VOLUME="${START_VOLUME:-6}"    # alarm volume (of 7) set by "install", so every run starts from a known place

usage() { sed -n '2,13p' "$SELF"; exit 2; }
fail() { echo "FAIL: $*"; exit 1; }
# Every adb call goes to the virtual phone by name. A real phone plugged into this PC is never touched:
# "install" uninstalls the app first, which on the owner's phone would wipe its settings and history.
adb() { command adb -s "$SERIAL" "$@"; }
need_emulator() {
  [ "$(adb get-state 2>/dev/null)" = device ] || fail "the virtual phone is not running (tools/fork/emulator.sh start)"
  [ "$(adb emu avd name 2>/dev/null | head -n 1 | tr -d '\r')" = "$AVD" ] || fail "$SERIAL is not the '$AVD' virtual phone; nothing done"
}
booted() { [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; }
now_ms() { echo $(( $(adb shell date +%s | tr -d '\r') * 1000 )); }
alarm_volume() { adb shell dumpsys audio | tr -d '\r' | awk '/^- STREAM_ALARM:/{f=1} f==1 && /streamVolume:/{sub(/.*streamVolume:/,""); print; f=2}'; }  # no "exit": that would break the pipe
launch() { adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || fail "could not start the app"; }
send_bg() {  # $1 = mg/dl, $2 = time in ms. The app must be running: it listens for readings only while alive.
  adb shell pidof "$PKG" >/dev/null || fail "the app is not running on the virtual phone"
  adb shell "am broadcast -a $PKG.NS_EMULATOR --es collection entries --es data '[{\"type\":\"sgv\",\"date\":$2,\"sgv\":$1,\"direction\":\"SingleDown\"}]'" >/dev/null
  sleep 1
  if adb logcat -d | grep -q "Ignoring duplicate bgr record due to timestamp: {\"timestamp\":$2,"; then
    fail "$1 mg/dl was dropped: the app already has a reading within 4 minutes of that time (run 'install' for a clean start)"
  fi
  if adb logcat -d | grep -q "we are not a follower or emulator receiver"; then
    fail "$1 mg/dl was refused: the data source is not NSEmulator (prefs dex_collection_method:string:NSEmulator)"
  fi
  echo "sent $1 mg/dl, timed $(( ($(now_ms) - $2) / 60000 )) min ago"
}

case "${1:-}" in
setup)
  set +o pipefail   # "yes" ends with a broken pipe once sdkmanager stops reading
  yes | "$SDK/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK" emulator "$IMAGE" >/dev/null
  set -o pipefail
  echo no | "$SDK/cmdline-tools/latest/bin/avdmanager" create avd -n "$AVD" -k "$IMAGE" -d pixel_5 --force >/dev/null
  echo "Virtual phone '$AVD' created."
  ;;
start)
  if [ -z "$(adb get-state 2>/dev/null)" ]; then
    mkdir -p "$(dirname "$LOG")"
    # -no-audio: alarms must not play on the owner's PC speakers. The app still plays them inside the phone.
    CMD="$SDK/emulator/emulator -avd $AVD -port 5554 -no-window -no-audio -no-snapshot -no-boot-anim -gpu swiftshader_indirect -memory 3072 -cores 4"
    if [ -w /dev/kvm ]; then setsid nohup $CMD >"$LOG" 2>&1 &
    else setsid nohup sg kvm -c "$CMD" >"$LOG" 2>&1 &   # kvm group not active in this shell yet
    fi
  else
    echo "NOTE: a virtual phone was already running; if this script did not start it, it may have sound on."
  fi
  timeout 120 adb wait-for-device || fail "the virtual phone did not appear; see $LOG"
  for _ in $(seq 60); do booted && break; sleep 2; done
  booted || fail "the virtual phone did not boot; see $LOG"
  need_emulator
  adb root >/dev/null; sleep 2
  timeout 60 adb wait-for-device && [ "$(adb shell id -u | tr -d '\r')" = 0 ] || fail "no admin access on the virtual phone"
  echo "Virtual phone is up (Android $(adb shell getprop ro.build.version.release | tr -d '\r'))."
  ;;
install)
  need_emulator
  APK="${2:-$(ls -t releases/xdrip-fork-*.apk | head -n 1)}"   # not the REPLACED-do-not-install files
  [ -f "$APK" ] || fail "no such APK: $APK"
  if [ -f "$APK.sha256" ]; then (cd "$(dirname "$APK")" && sha256sum -c --quiet "$(basename "$APK").sha256")
  else echo "NOTE: no checksum file beside $APK, so it was not verified"; fi
  adb uninstall "$PKG" >/dev/null 2>&1 || true
  adb install "$APK" >/dev/null
  adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS
  adb shell cmd media_session volume --stream 4 --set "$START_VOLUME" >/dev/null
  launch
  for _ in $(seq 30); do adb shell "test -f $PREFS" && break; sleep 1; done
  adb shell "test -f $PREFS" || fail "the app did not create its settings file"
  echo "Installed $(adb shell dumpsys package $PKG | grep -m1 -o 'versionName=.*' | tr -d '\r') from $APK; alarm volume $(alarm_volume) of 7"
  ;;
prefs)
  need_emulator
  shift; [ $# -gt 0 ] || usage
  for spec in "$@"; do
    [[ "$spec" =~ ^[A-Za-z0-9_]+:(string:.+|boolean:(true|false)|(int|long):-?[0-9]+|float:-?[0-9.]+)$ ]] \
      || fail "'$spec' is not key:type:value (type boolean, string, int, long or float)"
  done
  TMP="$(mktemp)"; trap 'rm -f "$TMP"' EXIT
  adb shell am force-stop "$PKG"
  adb shell "rm -f $PREFS.bak"   # a half-written backup would be restored over the file pushed below
  adb pull -q "$PREFS" "$TMP" || { launch; fail "could not read the app's settings file"; }
  python3 - "$TMP" "$@" <<'EOF'
import sys, xml.etree.ElementTree as ET
tree = ET.parse(sys.argv[1]); root = tree.getroot()
for spec in sys.argv[2:]:
    key, typ, val = spec.split(':', 2)
    for el in [e for e in root if e.get('name') == key]: root.remove(el)
    el = ET.SubElement(root, typ, {'name': key})
    if typ == 'string': el.text = val
    else: el.set('value', val)
tree.write(sys.argv[1], encoding='utf-8', xml_declaration=True)
EOF
  adb push -q "$TMP" "$PREFS"
  adb shell "chown \$(stat -c %u:%g /data/data/$PKG) $PREFS && chmod 660 $PREFS && restorecon $PREFS" >/dev/null \
    || fail "the settings file was not handed back to the app"
  launch; sleep 5
  for spec in "$@"; do  # read each value back from the phone: the app rewrites this file as it runs
    key="${spec%%:*}"; val="${spec#*:*:}"
    adb shell "grep -F 'name=\"$key\"' $PREFS" | grep -qF "$val" || fail "$key is not $val on the virtual phone"
  done
  echo "Settings changed and read back: $*"
  ;;
falling)
  # xDrip's rules this allows for: the alert needs four readings, the oldest under 26 minutes old, that drop
  # faster than "falling_bg_val" (default 3 mg/dl a minute); a reading within 4 minutes of one it already
  # has is dropped (so run "install" first); alerts are checked at most once every 10 seconds.
  need_emulator
  adb logcat -G 16M; adb logcat -c; T=$(now_ms)
  send_bg 220 $((T - 900000)); send_bg 190 $((T - 600000)); send_bg 160 $((T - 300000))
  sleep 12; send_bg 130 "$(now_ms)"; sleep 5
  adb logcat -d | grep -q "OtherAlert called bg_fall_alert" \
    || fail "falling fast did not fire (is falling_alert on? send one more lower reading in 5 minutes with 'bg')"
  echo "Falling fast fired. With the fork's ramp on it replays every minute: tools/fork/emulator.sh watch"
  ;;
bg)
  need_emulator
  [[ "${2:-}" =~ ^[0-9]+$ ]] || usage
  send_bg "$2" "$(now_ms)"
  ;;
watch)
  # Android's own alarm volume, read from the phone, not from the app's log.
  need_emulator
  [[ "${2:-300}" =~ ^[0-9]+$ ]] || usage
  END=$(( $(date +%s) + ${2:-300} )); LAST=""
  while [ "$(date +%s)" -lt "$END" ]; do
    V="$(alarm_volume)"
    [ "$V" = "$LAST" ] || { echo "$(adb shell date +%H:%M:%S | tr -d '\r') alarm volume $V of 7"; LAST="$V"; }
    sleep 0.3
  done
  ;;
log)
  need_emulator
  adb logcat -d | grep -E "AscendingOtherAlerts|AscendingShortDelay|Adjusted volume|before playing volume|playFile: |OtherAlert called|checkForDropRiseAllert (returning|we don|for latest)" | cut -c1-200 \
    || echo "(no alarm lines in the log yet)"
  ;;
stop)
  if [ -n "$(adb get-state 2>/dev/null)" ]; then
    need_emulator; adb emu kill >/dev/null 2>&1 || true
    for _ in $(seq 30); do [ -z "$(adb get-state 2>/dev/null)" ] && break; sleep 1; done
    [ -z "$(adb get-state 2>/dev/null)" ] || fail "the virtual phone is still running"
    echo "Virtual phone stopped."
  else echo "The virtual phone was not running."; fi
  ;;
*)
  usage
  ;;
esac
