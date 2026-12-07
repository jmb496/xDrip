# Fork changes inventory

Every difference between this fork and upstream is listed here. When a sync conflicts, this file explains
what each hook is for so it can be re-applied to the new upstream code. **Update this file in the same
commit as any change to the list.**

Check that the list is complete: `git diff <upstream-tag>..master --stat -- app/ README.md` must show only
the files below.

## Fork-only files (never conflict)

| File | Purpose |
|---|---|
| `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java` | All logic for ascending volume on the missed reading and falling fast alerts. Includes the rule that a quiet ramp step never replaces another alert's sound (D19): an audible step below stock volume plays at stock volume while another alert holds `AlertPlayer.activeTag` (stock volume here is upstream's for that moment: the stream as the sounding alarm set it, raised to the alert's minimum; so it can exceed the 70 % of "Ascend to medium") |
| `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingShortDelay.java` | The "Delay only 1 minute" rule (D19): one place that says when the switch is in force and what volume it gives. Used by the glucose alert hook and by `AscendingOtherAlerts` |
| `app/src/test/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingShortDelayTest.java` | The rule, the switch on the settings screen (place, default, greyed-out dependency), and a canary that fails if the glucose hook is no longer between upstream's formula and its limits |
| `app/src/test/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingShortDelayPlayerTest.java` | The `AlertPlayer.VibrateNotifyMakeNoise` hook through upstream's own glucose alert code: what is played at each minute, every profile, and a table proving the switch never makes a low/high alert quieter. Fails if the hook is removed or moved below upstream's limits. Also the alert's own clock (`startAlert` → `ClockTick` with a saved alert: the steps, a snooze starting over, a late wake-up), vibration at minute 0, the legacy `LOW_ALERT_55` alert, and upstream's audio priority lock: against a ramping falling fast replay, and official falling fast right after the low alarm's minute 1 while its tone is still loading (switch on and off) |
| `app/src/test/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlertsTest.java` | Its tests, including a canary that fails if upstream changes the glucose ascending formula or the profile condition of "Ascend to medium"; also the `Notifications.calcuatleArmTime` hook (by reflection); and the two ramps under "Delay only 1 minute" (D19): the short steps, under any glucose profile, vibration off, "Ascend to medium", delay off, never quieter than without the switch; and the quiet-step rule (D19): stock volume while another alert's sound is active, the ramp otherwise |
| `app/src/test/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlertsPlayerTest.java` | The two `AlertPlayer.triggerSoundAndVibration` hooks through the real player: ramp volume played, audio lock kept, vibration-off floor; the same with "Delay only 1 minute" on (D19): 33 % at minute 1, vibrate only at minute 0, 33 % at minute 0 with vibration off, and stock volume (not 33 %) at minute 1 when the sounding replaces a low alarm's sound |
| `app/src/test/java/com/eveningoutpost/dexdrip/services/SnoozeOnDismissAscendingTest.java` | Swipe-to-dismiss (falling fast and missed reading) through the real dismiss service |
| `app/src/test/java/com/eveningoutpost/dexdrip/services/OtherAlertSwipeIntentTest.java` | Each other alert's own swipe intent (story 2.6, D14): posts alerts through the real `Notifications` code, fires the swiped notification's own delete intent at the real dismiss service, and checks that only the swiped alert is affected; with both switches off, upstream's shared request code 0 |
| `app/src/test/java/com/eveningoutpost/dexdrip/services/MissedReadingServiceAscendingTest.java` | The `MissedReadingService` hook through the real service: a "no alert due" pass ends the ramp |
| `app/src/test/java/com/eveningoutpost/dexdrip/utilitymodels/XdripNotificationTimeTest.java` | Guard (story 3.1): fails if an upstream sync brings back `setWhen(0)` / `setShowWhen(false)` in `XdripNotification.build`, which hid the reading's age (#4880) |
| `app/src/test/java/com/eveningoutpost/dexdrip/SnoozeActivityIndefiniteConfirmTest.java` | Guard (story 3.1): "Disable alerts → Until you re-enable" disables nothing until confirmed; No leaves alerts on; Yes disables; a finite time applies at once (upstream #4875) |
| `app/src/test/java/com/eveningoutpost/dexdrip/MissedReadingActivityAscendingTest.java` | The missed reading screen's checkbox: load, save, greyed out with the alert |
| `app/src/main/res/values/strings_fork.xml` | English strings for fork settings |
| `CLAUDE.md`, `docs/fork/`, `tools/fork/`, `_bmad/`, `_bmad-output/`, `.claude/skills/`, `skills-lock.json`, `.github/workflows/fork-*.yml` | Docs, tooling, BMAD ticket tree, automation |

## Hooks in upstream files

All are marked `FORK:` in the source. Search: `git grep -n "FORK:" -- app/ README.md`

### The GitHub front page (D20)

| File | Hook | Why |
|---|---|---|
| `README.md` (repository root), very top | One `<!-- FORK: -->` comment line and an 8-line quoted note, then a blank line (10 lines), all above upstream's `# Nightscout xDrip` heading | Tells a visitor this is a personal fork, lists the fork's switches and links to `docs/fork/README.md` and the Releases page. **Accepted exception to the one-line rule:** a note people can read needs several lines; it only adds lines above upstream's first line, so it conflicts only if upstream changes that heading or adds lines above it. On conflict, keep upstream's text and put the note back on top, as the first lines of the file (`tools/fork/sync-upstream.sh` runs `tools/fork/check-public-pages.sh`, which reports whether line 1 still carries it). **Update the note whenever a fork feature is added, removed, renamed or changed in what it does or its default; show the owner any new wording first.** |

Not in a file: the repository's "About" line and link on GitHub are set to the fork's own (D20). To set them again: `gh repo edit jmb496/xDrip --description "Personal fork of xDrip+ with extra ascending-volume alert options" --homepage "https://github.com/jmb496/xDrip/blob/master/docs/fork/README.md"`.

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

| `app/src/test/resources/settings/defaults-golden.txt` | line `fork_ascending_bg_fall_alert=Boolean:false` | Upstream's settings-defaults test lists every preference default; the new switch adds one. On conflict, regenerate with `XDRIP_WRITE_GOLDEN=1` and check that the only fork lines are this one and `fork_delay_ascending_1min` (next section) |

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

### Feature: "Delay only 1 minute" for the Ascending profile (D19)

| File | Hook | Why |
|---|---|---|
| `utilitymodels/AlertPlayer.java`, `VibrateNotifyMakeNoise(...)` | `volumeFrac = AscendingShortDelay.adjustVolume(volumeFrac, minsFromStartPlaying);` right after the no-delay `if (!Pref.getBoolean("delay_ascending_3min", true)) {…}` block and **before** the `Math.max(volumeFrac, 0)` / `Math.min(volumeFrac, 1)` lines | The only fork change to the Low/High alarm volume. With the new switch and "Delay Ascending Volume" both on, the volume is the larger of upstream's value and `minute / 3`, so sound starts at minute 1 (33 %, 67 %, 100 % at minutes 1, 2, 3). It must stay before upstream's limits: they then cap the result exactly as they cap upstream's own value (0..1, "Ascend to medium" at 70 %, the Medium profile's flat 70 %). Placed after them, the Medium profile would play at full volume. For a profile other than Ascending upstream sets the minute to 5, where `minute / 3` is above 1, so the hook changes nothing. **One exception, upstream's own:** for the alert whose uuid is `AlertType.LOW_ALERT_55` (the old built-in low alert; only on old installs and imported databases) upstream turns the Vibrate only profile into Ascending just above the hook, so with the switch on that alert sounds from minute 1 under Vibrate only too (louder and sooner; the switch follows the profile upstream applies). With the switch off the method returns its argument untouched. When it does raise the ramp value it writes one debug log line (tag `AscendingShortDelay`: minute, upstream's ramp value, the raised one). That is the value asked for at the hook, before upstream's "Ascend to medium", silent-mode and phone-call rules. To see it in the app: Settings → Less common settings → Extra Logging Settings → Extra tags for logging → add `AscendingShortDelay:d`; the lines appear in the event log |
| `res/xml/pref_notifications.xml`, `ascending_volume_settings` screen | `CheckBoxPreference fork_delay_ascending_1min` directly under `delay_ascending_3min`, with `android:dependency="delay_ascending_3min"` | The "Delay only 1 minute" switch, greyed out while "Delay Ascending Volume" is off |
| `app/src/test/resources/settings/defaults-golden.txt` | line `fork_delay_ascending_1min=Boolean:false` | Same reason as the `fork_ascending_bg_fall_alert` line in the section above. On conflict, regenerate with `XDRIP_WRITE_GOLDEN=1` and check that the only fork lines are these two |

No upstream hook was needed for the other alerts: `AscendingOtherAlerts.adjustVolume` (fork-only) reads the same
switch, once per sounding, so the missed reading and falling fast ramps follow it whatever the glucose volume
profile is, and with "Vibrate on alert" off they start at the short ramp's first audible step (33 %).

Upstream's audio priority rule is unchanged and not coupled to this switch: a low/high alarm holds the audio lock
while it makes sound. In that moment a lower-ranked sound is dropped (not retried) once the alarm's tone is
playing, or takes over while the tone is still loading (either can happen in the same pass: the pass and the
tone's start run on different threads); a higher-ranked one takes over at the stream volume the alarm set. With the switch on the alarm makes sound from minute 1 instead of 3, so all of that can happen two
minutes sooner (D19 has each case, including official falling fast in the same pass). The fork's own ramps in that
moment: falling fast is fully quiet under a higher-ranked sound (D8), and otherwise a quiet step plays at stock
volume rather than replace another alert's sound (`AscendingOtherAlerts.adjustVolume`, D19).

Not changed: the **watch app** (`wear/` module) has its own copy of the glucose ramp
(`wear/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AlertPlayer.java`, about lines 505-507). It has no
hook, so alerts played by the watch app itself keep the 3-minute delay.

Preference key added: `fork_delay_ascending_1min` (default off). It adds no timer, no wake-up and no stored state:
the minute count is upstream's own (`ActiveBgAlert.getAndUpdateAlertingMinutes`), so a glucose alert that comes
back after a snooze starts the short ramp again from minute 0, as upstream's ramp does.

Not changed (upstream text, left alone): the "Delay Ascending Volume" summary still says "delay the start of the
alert sound by 3 minutes". With the new switch on that is no longer right at any minute; the new switch's own
summary, directly below it on the screen, gives the 1 minute. **Test alert** still shows upstream's "…delayed
ascending means it will start silent" message, which stays true: Test alert plays only minute 0.
