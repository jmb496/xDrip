# Fork changes inventory

Every difference between this fork and upstream is listed here. When a sync conflicts, this file explains
what each hook is for so it can be re-applied to the new upstream code. **Update this file in the same
commit as any change to the list.**

Check that the list is complete: `git diff <upstream-tag>..master --stat -- app/` must show only the
files below.

## Fork-only files (never conflict)

| File | Purpose |
|---|---|
| `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java` | All logic for ascending volume on the missed reading and falling fast alerts |
| `app/src/test/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlertsTest.java` | Its tests, including a canary that fails if upstream changes the glucose ascending formula |
| `app/src/test/java/com/eveningoutpost/dexdrip/services/SnoozeOnDismissAscendingTest.java` | Swipe-to-dismiss through the real dismiss service |
| `app/src/main/res/values/strings_fork.xml` | English strings for fork settings |
| `CLAUDE.md`, `docs/fork/`, `tools/fork/`, `_bmad/`, `_bmad-output/`, `.claude/skills/`, `skills-lock.json`, `.github/workflows/fork-*.yml` | Docs, tooling, BMAD ticket tree, automation |

## Hooks in upstream files

All are marked `FORK:` in the source. Search: `git grep -n "FORK:" -- app/`

### Feature: ascending volume for other alerts

| File | Hook | Why |
|---|---|---|
| `utilitymodels/Notifications.java`, `OtherAlert(...)` | `AscendingOtherAlerts.onAlertRaised(context, type);` just before `triggerSoundAndVibration` | Records the start of an alert episode so the ramp knows how long the alert has been sounding |
| `utilitymodels/AlertPlayer.java`, `triggerSoundAndVibration(...)` | `volumeFrac = AscendingOtherAlerts.adjustVolume(context, type, volumeFrac);` right after the minimum-volume floor | Replaces the volume with the ramp value when the feature applies; returns the stock value otherwise |
| `utilitymodels/AlertPlayer.java`, same method, `volumeFrac == 0` branch | `activeTag = ""` now runs only `if (!AscendingOtherAlerts.applies(context, type))` | A vibrate-only ramp step must not release the audio lock held by a glucose alarm that is playing |
| `utilitymodels/Notifications.java`, `RiseDropAlert(...)`, `on` branch | re-raise seconds go through `AscendingOtherAlerts.fallingReraiseSec(...)` for `bg_fall_alert` | Falling fast normally sounds once per drop; while ascending it re-raises every 60 s |
| `utilitymodels/Notifications.java`, `RiseDropAlert(...)`, `off` branch | `AscendingOtherAlerts.onConditionCleared(type);` | Drop ended. For falling fast the ramp is deliberately kept (D4); the hook exists so the policy lives in the fork class |
| `utilitymodels/Notifications.java`, `calcuatleArmTime(...)` | `wakeTime = Math.min(wakeTime, AscendingOtherAlerts.nextWakeTime(ctx, now));` | Wakes the alert service in time for the next falling fast replay (same timer the glucose alerts use) |
| `services/MissedReadingService.java`, "readings OK" `else` branch | `AscendingOtherAlerts.onConditionCleared(AscendingOtherAlerts.MISSED);` (+ import) | Readings resumed, so the next missed reading alert starts quiet again |
| `services/SnoozeOnNotificationDismissService.java` | `AscendingOtherAlerts.onDismissed(alertType);` after `snoozeOtherAlert`, and a new `bg_fall_alert` branch (+ import) | Swiping away the alert ends the ramp; for falling fast it also stops the repeats until the drop ends (stock behaviour) |
| `MissedReadingActivity.java` | checkbox field, load in `onCreate`, save in `onDestroy` (+ import) | "Ascending volume" switch on the Missed Reading Alert screen |
| `res/layout/activity_missed_readings.xml` | `CheckBox @+id/fork_ascending_bg_missed_alerts` after the override-silent checkbox | Same switch, layout |
| `res/xml/pref_notifications.xml` | `CheckBoxPreference fork_ascending_bg_fall_alert` under "Falling threshold" | "Ascending volume" switch for falling fast |

| `app/src/test/resources/settings/defaults-golden.txt` | line `fork_ascending_bg_fall_alert=Boolean:false` | Upstream's settings-defaults test lists every preference default; the new switch adds one. On conflict, regenerate with `XDRIP_WRITE_GOLDEN=1` and check that the only fork line is this one |

Preference keys added: `fork_ascending_bg_missed_alerts`, `fork_ascending_bg_fall_alert` (both default off).
PersistentStore keys: `fork-ascending-start-<type>`, `fork-ascending-last-<type>`.
