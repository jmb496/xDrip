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
| `app/src/test/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlertsTest.java` | Its tests, including a canary that fails if upstream changes the glucose ascending formula or the profile condition of "Ascend to medium"; also the `Notifications.calcuatleArmTime` hook (by reflection) |
| `app/src/test/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlertsPlayerTest.java` | The two `AlertPlayer.triggerSoundAndVibration` hooks through the real player: ramp volume played, audio lock kept, vibration-off floor |
| `app/src/test/java/com/eveningoutpost/dexdrip/services/SnoozeOnDismissAscendingTest.java` | Swipe-to-dismiss (falling fast and missed reading) through the real dismiss service |
| `app/src/test/java/com/eveningoutpost/dexdrip/services/OtherAlertSwipeIntentTest.java` | Each other alert's own swipe intent (story 2.6, D14): posts alerts through the real `Notifications` code, fires the swiped notification's own delete intent at the real dismiss service, and checks that only the swiped alert is affected; with both switches off, upstream's shared request code 0 |
| `app/src/test/java/com/eveningoutpost/dexdrip/services/MissedReadingServiceAscendingTest.java` | The `MissedReadingService` hook through the real service: a "no alert due" pass ends the ramp |
| `app/src/test/java/com/eveningoutpost/dexdrip/utilitymodels/XdripNotificationTimeTest.java` | Guard (story 3.1): fails if an upstream sync brings back `setWhen(0)` / `setShowWhen(false)` in `XdripNotification.build`, which hid the reading's age (#4880) |
| `app/src/test/java/com/eveningoutpost/dexdrip/SnoozeActivityIndefiniteConfirmTest.java` | Guard (story 3.1): "Disable alerts → Until you re-enable" disables nothing until confirmed; No leaves alerts on; Yes disables; a finite time applies at once (upstream #4875) |
| `app/src/test/java/com/eveningoutpost/dexdrip/MissedReadingActivityAscendingTest.java` | The missed reading screen's checkbox: load, save, greyed out with the alert |
| `app/src/main/res/values/strings_fork.xml` | English strings for fork settings |
| `CLAUDE.md`, `docs/fork/`, `tools/fork/`, `_bmad/`, `_bmad-output/`, `.claude/skills/`, `skills-lock.json`, `.github/workflows/fork-*.yml` | Docs, tooling, BMAD ticket tree, automation |

## Hooks in upstream files

All are marked `FORK:` in the source. Search: `git grep -n "FORK:" -- app/`

### Feature: ascending volume for other alerts

| File | Hook | Why |
|---|---|---|
| `utilitymodels/Notifications.java`, `OtherAlert(...)` | `AscendingOtherAlerts.onAlertRaised(context, type);` just before `triggerSoundAndVibration` | Records the start of an alert episode so the ramp knows how long the alert has been sounding |
| `utilitymodels/AlertPlayer.java`, `triggerSoundAndVibration(...)` | `volumeFrac = AscendingOtherAlerts.adjustVolume(context, type, volumeFrac, vibrate);` right after the minimum-volume floor (must stay after it) | Replaces the volume with the ramp value when the feature applies; returns the stock value otherwise. `vibrate` lets the ramp skip its vibrate-only minutes when vibration is off for the alert (D12 F2) |
| `utilitymodels/AlertPlayer.java`, same method, `volumeFrac == 0` branch | upstream's `} else {` becomes `} else if (!AscendingOtherAlerts.applies(context, type)) {` | A vibrate-only ramp step must not release the audio lock held by a glucose alarm that is playing. **Accepted exception to the one-line rule:** one modified upstream line rather than an added one; no shorter form exists |
| `utilitymodels/Notifications.java`, `RiseDropAlert(...)`, `on` branch | re-raise seconds go through `AscendingOtherAlerts.fallingReraiseSec(...)` for `bg_fall_alert` | Falling fast normally sounds once per drop; while ascending it re-raises every 60 s |
| `utilitymodels/Notifications.java`, `RiseDropAlert(...)`, `off` branch | `AscendingOtherAlerts.onConditionCleared(type);` | Drop ended. For falling fast the ramp is deliberately kept (D4); the hook exists so the policy lives in the fork class |
| `utilitymodels/Notifications.java`, `OtherAlert(...)`, `setDeleteIntent` | request code `0` of the swipe (delete) PendingIntent becomes `AscendingOtherAlerts.deleteRequestCode(type)`. A single modified upstream line, because the argument sits inside the upstream call; on an upstream sync, re-apply it by replacing the `0` request code | Upstream gives every other alert the same swipe PendingIntent, whose extras are the newest post's; with falling fast re-posting every minute, swiping another alert reached the dismiss service as falling fast and stopped its ramp (D14). With either fork switch on, each alert type gets its own non-zero code, so a swipe acts only on the swiped alert; with both off it returns upstream's 0. Content and full-screen intents are unchanged |
| `utilitymodels/Notifications.java`, `calcuatleArmTime(...)` | `wakeTime = Math.min(wakeTime, AscendingOtherAlerts.nextWakeTime(ctx, now));` | Wakes the alert service in time for the next falling fast replay (same timer the glucose alerts use) |
| `services/MissedReadingService.java`, "no alert due" `else` branch | `AscendingOtherAlerts.onConditionCleared(AscendingOtherAlerts.MISSED);` (+ import) | The missed reading episode ends whenever this branch runs: readings resumed, all alerts snoozed ("snooze all"), outside the alert's time window, or more than 6 hours without a reading. The next missed reading alert starts quiet again |
| `services/SnoozeOnNotificationDismissService.java`, missed/unclear branch | `AscendingOtherAlerts.onDismissed(alertType);` after `snoozeOtherAlert` (+ import) | Swiping away the missed reading alert (with re-raise on) keeps the stock snooze and ends the ramp |
| `services/SnoozeOnNotificationDismissService.java`, last line of `onHandleIntent` | `AscendingOtherAlerts.onSwiped(alertType, time_showing > MINIMUM_CANCEL_DELAY);` | Swiping away a ramping falling fast alert (outside upstream's 2 s guard) stops its repeats until the drop ends (stock behaviour) and ends the ramp. Other types: no effect |
| `MissedReadingActivity.java` | checkbox field, load in `onCreate` (2 lines), save in `onDestroy`, `setEnabled` in `EnableControls` (+ import) | "Ascending volume" switch on the Missed Reading Alert screen, greyed out with the other settings when the alert is off |
| `res/layout/activity_missed_readings.xml` | `CheckBox @+id/fork_ascending_bg_missed_alerts` after the override-silent checkbox | Same switch, layout |
| `res/xml/pref_notifications.xml` | `CheckBoxPreference fork_ascending_bg_fall_alert` under "Falling threshold" | "Ascending volume" switch for falling fast |

| `app/src/test/resources/settings/defaults-golden.txt` | line `fork_ascending_bg_fall_alert=Boolean:false` | Upstream's settings-defaults test lists every preference default; the new switch adds one. On conflict, regenerate with `XDRIP_WRITE_GOLDEN=1` and check that the only fork line is this one |

Preference keys added: `fork_ascending_bg_missed_alerts`, `fork_ascending_bg_fall_alert` (both default off).
PersistentStore keys: `fork-ascending-start-<type>`, `fork-ascending-last-<type>`.

How a ramp episode ends: missed reading by the `MissedReadingService` branch above (four conditions) or a
swipe; falling fast by a swipe, or by 30 minutes with no sounding (the next drop then starts quiet). The
drop ending does not end a falling fast episode (D4). A backward clock jump shifts the episode instead of
ending it (D12 F3).

Known open paths for missed reading (accepted, safe direction: the next alert continues at the
elapsed-time volume, louder, instead of starting quiet): a snooze from a watch or companion app
(`services/broadcastservice/BroadcastService.java` calls `UserNotification.snoozeAlert`, no fork hook);
the missed reading alert switched off, or the sensor stopped while not following (`MissedReadingService`
returns before the `else` hook); the fork switch or re-raise turned off (`applies()` is false, so no
episode change is recorded).
