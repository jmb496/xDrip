# BMAD code review: ascending volume for missed reading and falling fast (commit 1a4fc2dbe)

- **Date:** 2026-12-05
- **Story:** `story-missed-reading-and-falling-fast-alerts-can-ramp-up.md` (E02-REQ-01..10, INV-1..4). Plan: the `-plan.md` beside it.
- **Reviewed change:** `1a4fc2dbe8d81101648ae78efc554bafc73a7e73` against its parent `edeb37cae775c74e5f006294949f05044f542e31`. 16 files, +715/-21; the diff is 998 lines (58.5 kB).
- **Mode:** `review_mode = full`, thorough, non-interactive, fixes = handoff. Nothing was built or run, and no source was changed.
- **Already-known items:** Not re-reported: the D9 fixes, plus the two upstream behaviours D9 leaves alone (the 2 s swipe guard, and the shared dismiss intent). D9's shared-intent note was re-checked under the fork's 60 s re-posting and is not worse in the unsafe direction (see R41).

## How the review was run

Render command, run exactly once from `/mnt/d/CodeProjects/xdrip`:

```
uv run --no-cache /mnt/d/CodeProjects/xdrip/_bmad/scripts/render_skill.py --project-root /mnt/d/CodeProjects/xdrip --skill /mnt/d/CodeProjects/xdrip/.claude/skills/bmad-code-review --require-version 2 --set workflow.review=thorough --set workflow.interactive=false --set workflow.fixes=handoff
```

The command rendered to `_bmad/render/bmad-code-review/76d2753cae79/4f8be92ccefaf06f59df/`. The workflow ran steps 01 to 05:

1. **Gather context.** The diff was written to a temporary file outside the repo. A claims file was staged from `git log edeb37cae..1a4fc2dbe`. The context docs were loaded: CLAUDE.md, DECISIONS.md and FORK-CHANGES.md.
2. **Review.** Four lenses ran in parallel as context-free subagents. None was skipped and none failed (`failed_layers` is empty).
   - **Blind Hunter (`blind-hunter`).** Diff only. Finding floor N = 8.
   - **Edge Case Hunter (`edge-case-hunter`).** Path tracing, then a deletion check, then a claims check against the commit message.
   - **Verification Gap Reviewer (`verification-gap`).** Given the story's traced intent.
   - **Intent Alignment Auditor (`intent-alignment`).** Given the story's traced intent. Its report is descriptive; divergences were taken from it as findings.
3. **Triage.** Each raw finding was checked against the code at 1a4fc2dbe, including callers and upstream guards (see Verification notes). As the workflow requires, gap findings from the verification-gap lens are taken as real without re-verification and graded medium.
4. **Route.** Each kept finding was sent to `patch` or `decision_needed`. No finding was deferred.
5. **Present.** Per the task instruction, **this file is the only output.** Step 5 also asks to append findings to the plan's `## Code Review` section and to `deferred-work.md`. Neither was written (there were no deferred findings anyway). The plan's `status` was not touched.

Note: `/home/jared/xdrip/CLAUDE.md`, named in the old pointer, no longer exists. The repo's own `CLAUDE.md` at `/mnt/d/CodeProjects/xdrip` was used.

## Summary

**Code review complete.** 4 `decision-needed`, 14 `patch`, 0 `defer`, 14 raw findings rejected. Of the 42 raw findings, 28 were kept and grouped into 18 findings by root cause.

| Verdict | Count (deduplicated) |
|---|---|
| Real, medium | 10 (F1 to F10; F4 to F10 are test gaps) |
| Real, low | 8 (F11 to F18) |
| False positive (rejected) | 7 raw (R1, R11, R13, R20, R33, R42, and the minute-rounding part of R7) |
| Uncertain, maybe-false (rejected as low-impact if true) | 2 raw (R4, R23) |
| Real but low and not worth fixing, or already tracked (rejected) | 6 raw (R6, R10, R12, R14, R15, R41) |

No finding reaches **high**. No finding shows an alarm going silent with every fork switch off, so INV-1 holds by inspection.

---

## Decision-needed findings (owner or technical choice; nothing decided)

### F1: Falling fast stays vibrate-only for the whole drop whenever any glucose alert is active and unsnoozed, even when nothing is sounding (medium)

- **Location:** `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java:126-134` (`glucoseAlarmIsSounding`, specifically line 129); used at `:110-114`.
- **Sources:** blind-hunter + edge-case-hunter + intent-alignment (R5, R18, R35).
- **Scenario:**
  - Setup: the glucose profile is High (not Ascending). A High alert has `minutes_between` = 10 and is active and unacknowledged. BG starts falling fast, and the falling switch is on.
  - `ActiveBgAlert.currentlyAlerting()` (`ActiveBgAlert.java:51-54`) is simply "an alert row exists and `is_snoozed` is false". It is true for the whole 10 minutes between that alert's soundings.
  - So every falling fast sounding, including the first, returns volume 0 (vibrate-only) for the whole drop.
  - Stock xDrip plays the one-shot falling fast alert at phone volume, because `activeTag` is empty between glucose plays.
  - Result: quieter than upstream, through a decision (D8) made by Claude, not the owner (CLAUDE.md safety rule 2).
- **Verification:**
  - Real. The `activeTag` priority check on line 127 already covers the D9 case of a glucose sound that is still loading. `playFile` sets `activeTag = tag` synchronously, before `createMediaPlayer` and `prepareAsync` (`AlertPlayer.java:356`).
  - Glucose and falling fast run one after the other on the same Notifications thread (`notificationSetter`: `FileBasedNotifications`, then `checkForDropAllert`). `playFile` and `triggerSoundAndVibration` are synchronized on the same player.
  - So line 129 adds only the "between plays" suppression.
- **Options:**
  - (a) Drop the `currentlyAlerting()` branch and keep the `activeTag` priority check. Falling fast then sounds only when no higher-priority sound is playing or loading, and a glucose replay still preempts it (higher priority, `playFile` case 2).
  - (b) Keep suppressing, but only while the glucose alert is in its own vibrate-only ascending minutes.
  - (c) Keep the current behaviour and record it as an owner decision in DECISIONS.md D8.
- **Recommended:** (a). It removes the quieter-than-stock window without bringing back the D9 "cut off a loading alarm" bug. Ask the owner whether two alarms taking turns is acceptable, since that is a UX choice.

### F2: With "Vibrate on alert" off, the ramp's vibrate-only minutes are completely silent (medium)

- **Location:**
  - `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AlertPlayer.java:788-806`: the vibration gate at 788, the ramp at 799, and the no-play branch at 801-806.
  - `AscendingOtherAlerts.java:118-123`.
- **Sources:** edge-case-hunter + intent-alignment (R17, R38).
- **Scenario:**
  - Setup: Settings → Other Alerts → "Vibrate on alert" off (`other_alerts_vibrate_on_alert = false`; `OtherAlert` reads it at `Notifications.java:1011`). The missed reading switch is on, re-raise is 60 s, and "Delay Ascending Volume" is on (the default).
  - Minutes 0, 1 and 2: `vibrate` is false, so no `vibrateInternal`. `adjustVolume` returns 0, so no `playFile`.
  - The phone makes no sound and no vibration for about 3 minutes. Only the notification is posted (mirrored watches still vibrate through `setVibrate`).
  - Stock plays at volume of at least 0.6 at minute 0.
  - This is the case INV-2 names: "a feature cannot work as designed → fall back to stock, never to silence". Falling fast behaves the same way, and a one-reading drop then gets only 2 audible soundings.
- **Verification:** Real. The path was traced end to end. The glucose alerts' Ascending profile has the same property, so this is parity, but the fork's invariant is stricter.
- **Options:**
  - (a) When vibration is off for that alert, skip the vibrate-only steps and start at the first audible step (33%).
  - (b) When vibration is off, fall back to stock volume (no ramp).
  - (c) Keep parity with the glucose alerts and document it in the setting text and the checklist.
- **Recommended:** (a). It keeps the ramp the owner chose and never produces silence.

### F11: The fork's ramp ignores the glucose volume profile, so "Ascend to medium" caps it even under High, and Medium ramps to 100% (low)

- **Location:** `AscendingOtherAlerts.java:119-121` and `:141-152`. The Javadoc at `:136-140` claims the formula is "kept identical".
- **Sources:** blind-hunter + edge-case-hunter (R7, R19).
- **Scenario:**
  - Upstream applies `ascending_volume_to_medium` only `&& profile == ALERT_PROFILE_ASCENDING`, and Medium uses a flat 0.7 (`AlertPlayer.java:650-655`). The fork applies the cap whatever the profile.
  - Case 1: the owner once ticked "Ascend to medium", then switched the glucose profile to High, and the phone volume is 100%. The fork ramp tops out at 70%, while stock other alerts play at 100%. That is quieter than stock, from a setting the owner may think is inactive.
  - Case 2: under Medium, the fork goes to 100%. That is louder, which is the safe direction.
- **Verification:**
  - Real for the cap and Medium sub-claims.
  - The canary test pins the formula text but not the `profile ==` condition.
  - The third sub-claim, that the fork's minute rounding differs, is **false**. Upstream uses `Math.round(sec/60.0)` (`ActiveBgAlert.java:180-181`), and the fork's `(elapsed + 30 s) / 60 s` floor is the same rounding.
- **Options:**
  - (a) Apply "Ascend to medium" only when the glucose profile is Ascending (mirror upstream).
  - (b) Keep the fork independent of the glucose profile (D1: separate switch) and fix the Javadoc and README wording.
- **Recommended:** (a). It makes "like the glucose alerts' Ascending profile" literally true, and it removes the stale-setting cap.

### F12: The 30-minute idle reset makes a long-delayed missed reading sounding start quiet again, which conflicts with E02-REQ-09 (low)

- **Location:** `AscendingOtherAlerts.java:96-99`.
- **Sources:** intent-alignment (R39).
- **Scenario:**
  - During a data outage with the missed reading ramp at full volume, the phone reboots or is held in deep Doze for more than 30 minutes. After a reboot, `MissedReadingService` also ignores the first 15 minutes of uptime.
  - The next sounding finds `now - last > 30 min` and starts a new episode, so 3 more minutes are vibrate-only.
  - E02-REQ-09 says a delayed repeat uses "the volume for the time elapsed, never a quieter one". D4 and plan EDGE-2 deliberately reset after 30 idle minutes.
  - Missed reading already has explicit end hooks: readings resume, swipe, snooze-all. So for it, the idle reset only fires in this delayed-wake case.
- **Verification:** Real path. It conflicts with REQ-09 but is permitted by D4 and EDGE-2: an intent conflict, not a coding slip.
- **Options:**
  - (a) Apply the idle reset to falling fast only, since missed reading has real end events.
  - (b) Keep it and reword REQ-09 to "within 30 minutes".
- **Recommended:** (a). It is a one-condition change that removes the conflict in the safe direction.

---

## Patch findings (fixable without owner input)

### F3: After a backward wall-clock jump, a renewed falling fast drop stays vibrate-only until the clock catches up (medium)

- **Location:** `AscendingOtherAlerts.java:94-100` (`onAlertRaised`) and `:118` (`adjustVolume`).
- **Sources:** edge-case-hunter (R16).
- **Scenario:**
  - A falling fast episode starts at T, and the drop ends at T+4 min. The episode is kept (D4) and the record is deleted.
  - The phone clock is corrected backwards by 1 hour, for example after network time fixes a wrong RTC.
  - A new drop starts. `OtherAlert` raises it because there is no record. In `onAlertRaised`, `now - last` is negative, so it is not greater than 30 min, and `start` stays in the "future".
  - `adjustVolume` then gives `minutes = max(0, negative) = 0` → volume 0 (delay on). Every replay for about an hour is vibrate-only. Stock plays this alert once at phone volume.
- **Verification:**
  - Real for falling fast across drops.
  - For missed reading and for replays *within* one falling episode it is **not** reachable. `OtherAlert` re-raises only once `now >= UserNotification.timestamp`, which is at least the last sounding, which is later than the start. By then the elapsed time is positive and correct.
  - Upstream glucose alerts have the same weakness (`alert_started_at`).
- **Fix (outcome):** If `now` is earlier than the stored last sounding (the clock moved back), the next sounding must not be quieter than it would be with a monotonic clock. For example, treat a negative gap as a clock change and shift `start` and `last` back by the jump. Do not start a new quiet episode.
- **Check:** Add a unit test. Episode started 9 min ago with `last` = now; set `STORE_START`/`STORE_LAST` 1 h ahead of `now`; call `onAlertRaised` then `adjustVolume`. The result should be the elapsed-time volume (1.0), not 0.

### F4: Nothing tests the two AlertPlayer hooks (ramp volume actually played, audio lock kept), though D9 says the lock fix is covered (medium, test gap)

- **Location:** `AlertPlayer.java:799` and `:804`. The tests are in `app/src/test/.../utilitymodels/AscendingOtherAlertsTest.java`.
- **Sources:** verification-gap + blind-hunter + intent-alignment (R25, R3, R32, R40).
- **Scenario:**
  - An upstream merge moves line 799 above the minimum-volume floor (796-798). With override-silent on, vibrate-only steps then play at 0.6.
  - Or line 804 reverts to `else { activeTag = ""; }`, so a vibrate-only ramp step releases a playing low alarm's lock. That is the D9 bug coming back.
  - Every current test still passes. All of them call `volumeFrac` or `adjustVolume` directly; none asserts on `triggerSoundAndVibration` output or on `activeTag`.
- **Fix (outcome):** A test that drives `triggerSoundAndVibration(..., "bg_missed_alerts", ...)` with the switch on and a fresh episode. It asserts that no sound is requested and that a preset `activeTag = "low_glucose_level"` survives. It also asserts that a sound is requested when the episode is 9 minutes old. Reuse the `AlertPlayerSystemSoundTest` harness (`ShadowMediaPlayer.setMediaInfoProvider`). Then correct D9's "all covered by tests" wording if anything stays untested.
- **Check:** Revert line 804 locally; the new test must fail.

### F5: The `ActiveBgAlert.currentlyAlerting()` branch of E02-REQ-10 is never executed by a test (medium, test gap)

- **Location:** `AscendingOtherAlerts.java:129`. The test is `fallingFastNeverInterruptsAGlucoseAlarm` (`AscendingOtherAlertsTest.java:309-323`).
- **Sources:** verification-gap (R26).
- **Scenario:** Delete line 129 and no test fails. The existing test only sets `activeTag`.
- **Fix (outcome):**
  - If F1 keeps the branch: add a test with an unsnoozed `ActiveBgAlert` row and an empty `activeTag`. It should expect 0, then snooze the row and expect the ramp volume. Clear the row in `reset()`.
  - If F1 removes the branch: test that falling fast sounds between glucose plays instead.
- **Check:** Delete or alter line 129; the test must fail.

### F6: The replay wake-up hook in `Notifications.calcuatleArmTime` is untested (medium, test gap)

- **Location:** `Notifications.java:476`.
- **Sources:** verification-gap (R27).
- **Scenario:**
  - A merge drops line 476. The service then wakes only on readings or on the 6-minute cap, so falling fast replays come about every 5 minutes, not every 60 s (E02-REQ-04).
  - The ramp would jump from vibrate-only to full and skip the intermediate steps.
  - The tests call `nextWakeTime` directly.
- **Fix (outcome):** A Robolectric test calls the private `calcuatleArmTime` by reflection. With the falling switch on and an active drop record, it should return at most now + 61 s. With the switch off, it should return the stock value.
- **Check:** Remove line 476; the test must fail.

### F7: Ending an episode at the real hooks is untested (missed reading swipe, readings resume, falling swipe restarts the ramp) (medium, test gap)

- **Location:** `SnoozeOnNotificationDismissService.java:62` and `:66-69`, `MissedReadingService.java:150`, and `SnoozeOnDismissAscendingTest.java:50-64`.
- **Sources:** verification-gap (R28).
- **Scenario:**
  - A merge drops line 62. After a missed-reading swipe with a snooze under 30 min, the next sounding continues the old episode at full volume instead of starting quiet (E02-REQ-07).
  - Nothing tests a `bg_missed_alerts` swipe through the service.
  - `swipeStopsReplaysAndRestartsTheRamp` never checks that the ramp restarted.
- **Fix (outcome):**
  - A missed-reading swipe test (re-raise on, episode 8 min old) asserting that the stock snooze is set and `STORE_START == 0`.
  - In the falling swipe test, after the renewed `DropAlert(true)`, assert that `adjustVolume(FALLING)` returns 0 (delay on).
  - A test that `MissedReadingService`'s readings-OK path ends the episode, or a documented reason why it cannot be unit-tested.
- **Check:** Remove each hook; the matching test must fail.

### F8: The 120 s boundary of E02-REQ-08 is not pinned (medium, test gap)

- **Location:** `AscendingOtherAlerts.java:80`.
- **Sources:** verification-gap (R29).
- **Scenario:** If `<=` becomes `<`, an owner who sets re-raise to 120 (the value the label invites) silently gets stock volume. The tests use only 60 and 121.
- **Fix (outcome):** A test with re-raise "120", a fresh episode and the delay on, expecting `adjustVolume` to return 0 (the ramp applies).
- **Check:** Change `<=` to `<`; the test must fail.

### F9: The missed reading screen's new checkbox is not round-trip tested (medium, test gap)

- **Location:** `MissedReadingActivity.java:120-121` (load) and `:156` (save in `onDestroy`).
- **Sources:** verification-gap (R30).
- **Scenario:**
  - A merge drops line 121. The checkbox then opens unticked, and line 156 writes `false` on close.
  - The feature turns itself off every time the owner opens the screen, with no signal. That is safe (stock), but wrong.
  - `MissedReadingActivityTest` covers every upstream checkbox but not this one.
- **Fix (outcome):** Add the fork checkbox to the existing load and save tests: `setFlagsTickTheirCheckboxes`, `closingStoresCheckboxState` and `closingClearsUntickedCheckboxState`. Alternatively, write a parallel fork test with the same helpers.
- **Check:** Remove line 121; the test must fail.

### F10: E02-REQ-05's "ramp continues on a renewed drop" is asserted only as "the start time is non-zero" (medium, test gap)

- **Location:** `AscendingOtherAlertsTest.java:246-258` (`fallingFastStopsRepeatingWhenDropEnds`).
- **Sources:** blind-hunter + intent-alignment (R9, R34).
- **Scenario:**
  - The ramp is time-based (D4), so a drop that comes back 10 to 29 min after the last sounding starts straight at full volume (louder, which is acceptable).
  - A regression that restarted it quietly (for example, `onConditionCleared` calling `endEpisode` for falling fast) would still pass. `STORE_START` is checked only before the renewed drop.
  - The 30-minute cut-off between "continue" and "new quiet ramp" is untested.
- **Fix (outcome):** Tests that a renewed drop 10 min after the last sounding plays at the elapsed-time volume, and that one more than 30 min later starts at 0 (delay on).
- **Check:** Make `onConditionCleared` end falling episodes; the first test must fail.

### F13: The phone checklist, section C, describes the wrong falling fast behaviour (low)

- **Location:** `docs/fork/PHONE-TEST-CHECKLIST.md`, section C. It is unchanged since 1a4fc2dbe.
- **Sources:** blind-hunter (R2).
- **Scenario:** The checklist tells the owner to expect "vibrate → quiet → full by minute 5". The owner will see different, correct behaviour in two cases:
  - A renewed drop within 30 min starts loud (D4).
  - While a glucose alarm is active, falling fast only vibrates (D8, possibly changed by F1).

  The owner may then report a false failure, or miss a real one.
- **Fix (outcome):** Section C states both exceptions in plain language. Revisit it after F1 and F2 are decided.
- **Check:** Read-through against D4 and D8.

### F14: The docs describe the MissedReadingService hook as "readings OK" only, but it also ends the episode on snooze-all, outside the time window, and after 6 h (low)

- **Location:** `MissedReadingService.java:150` (`else` branch at `:146-154`). Docs: `docs/fork/FORK-CHANGES.md` ("readings OK `else` branch") and DECISIONS D4.
- **Sources:** blind-hunter + intent-alignment (R8, R36).
- **Scenario:** A maintainer reading the docs expects that a snooze-all keeps the ramp position. In fact the next sounding after the snooze starts quiet. The behaviour is acceptable (it matches E02-REQ-07); the docs are wrong.
- **Fix (outcome):** FORK-CHANGES and D4 list all four conditions that end a missed-reading episode.
- **Check:** Docs match `MissedReadingService.java:138-154`.

### F15: While readings are "unclear", an overdue falling fast record wakes the phone every 60 s with no limit (low)

- **Location:** `AscendingOtherAlerts.java:198-202`.
- **Sources:** edge-case-hunter (R21).
- **Scenario:**
  - A drop is raised (record due in 60 s), then readings turn unclear for hours. `notificationSetter` skips `checkForDropAllert`, so the record is neither re-raised nor deleted.
  - `nextWakeTime` returns now + 60 s on every run, and Notifications does a full pass every minute for hours with no possible replay. That wastes battery.
  - The next reading triggers Notifications anyway, so the wake adds nothing.
- **Fix (outcome):** Bound the overdue re-check. For example, stop adding wake-ups once the record is overdue by more than a reading interval, or return `Long.MAX_VALUE` when overdue. The next reading and the stock 6-minute cap then drive the re-check. Keep the D9 "no spin" guarantee.
- **Check:** `overdueReplayDoesNotSpin` is extended with an "overdue by 2 h" case expecting `Long.MAX_VALUE` (or the chosen bound).

### F16: The fork checkbox stays enabled when the missed reading alert is switched off (low)

- **Location:** `MissedReadingActivity.java:167-180` (`EnableControls`).
- **Sources:** edge-case-hunter (R22).
- **Scenario:** Untick "Missed reading alert". Every other control greys out, but "Ascending volume" stays tappable. This is cosmetic and misleading.
- **Fix (outcome):** The fork checkbox follows `EnableControls(enabled)`. This adds one `// FORK:` line, which must also be added to FORK-CHANGES.md.
- **Check:** Visual check, or a check in `MissedReadingActivityTest`.

### F17: Some upstream hooks are not one-line, contrary to INV-3 (low)

- **Location:** `SnoozeOnNotificationDismissService.java:66-69` (a new 4-line `if` block) and `AlertPlayer.java:804` (an upstream `else` turned into `else if`).
- **Sources:** edge-case-hunter + intent-alignment (R24, R37).
- **Scenario:**
  - An upstream change to the dismiss service's tail conflicts with a 4-line block rather than a single line. This raises the risk of a wrong re-apply during `sync-upstream` (FORK-CHANGES does list it).
  - INV-3 is a binding invariant of this story.
- **Fix (outcome):** The dismiss-service hook becomes a single line that delegates the type and time-showing check to `AscendingOtherAlerts`, for example `if (AscendingOtherAlerts.handleDismiss(alertType, time_showing)) return;`. Behaviour stays the same. Alternatively, record in FORK-CHANGES that the AlertPlayer `else if` is an accepted exception.
- **Check:** `SnoozeOnDismissAscendingTest` still passes, and `git diff` of the file shows one added logic line.

### F18: The fork tests leave `AlertPlayer.activeTag` set for later test classes (low)

- **Location:** `AscendingOtherAlertsTest.java:44-56` (`reset`) and `SnoozeOnDismissAscendingTest.java:28-33`.
- **Sources:** verification-gap, other findings (R31).
- **Scenario:**
  - `Notifications.DropAlert(..., true)` with the switch off runs `playFile`, which sets `activeTag = "bg_fall_alert"`. Under Robolectric the completion callback never fires, so the tag stays set.
  - In the same JVM, lower-priority sounds or vibrations in a later class can then be blocked. That makes results depend on test order.
  - The upstream tests clear it for exactly this reason (`AlertPlayerSystemSoundTest.java:63,69`, `NotificationsOtherAlertTest.java:60`).
- **Fix (outcome):** Both fork test classes clear `AlertPlayer.activeTag` in their cleanup.
- **Check:** Inspection; the full suite stays green.

---

## Rejected (appendix)

| Raw | Source | Claim | Verdict and reason |
|---|---|---|---|
| R1 | blind-hunter | The plan still says "> 300 s" in Boundaries | **False at the current tree.** The moved plan (`story-...-plan.md`, Boundaries) now reads "re-raise off or > 120 s". The fix landed in commit 135dfdae6. |
| R4 | blind-hunter | The lock branch also keeps `activeTag` on a muted stream, unlike stock | **Maybe-false, low if true.** The behaviour differs from stock only with the switch on, so INV-1 is not affected. Keeping a lock that something legitimately holds is harmless. Harm needs a stale tag, and no stale-tag path was found: `onCompletion`, `onError`, `stopAlert` and the failure paths all clear it. |
| R6 | blind-hunter | Each 60 s replay repeats `OtherAlert` side effects (user event log, broadcast, Amazfit, watch vibration) | **Real, low, rejected.** This is the intended meaning of "repeat", and it is identical to stock missed-reading re-raise every minute. Gating it would add complexity to an upstream method. |
| R7 (part) | blind-hunter | The fork's minute rounding differs from upstream | **False.** Upstream uses `Math.round(sec/60.0)` (`ActiveBgAlert.java:181`); the fork's `+30 s` floor is the same. The rest of R7 is kept in F11. |
| R10 | blind-hunter | The interim Q2 default (delay on for falling fast) goes against INV-2 | **Rejected: already tracked** as owner question Q2 and story 4. Changing it needs the owner's answer and an edit to the plan's intent. |
| R11 | blind-hunter | D3's rationale does not match the 120 s threshold | **False.** D3's "also later" refers to extra delay beyond the ramp. The ramp's own 3-minute vibrate start is the owner-chosen behaviour in D1. |
| R12 | blind-hunter | No in-app sign when the missed switch has no effect | **Real, low, rejected.** The fallback is stock volume (the safe direction), and the label states the condition. A dynamic UI would add upstream-file changes. |
| R13 | blind-hunter | Plan frontmatter says no follow-up review is needed | **False in effect.** This review is the follow-up (story 3). Frontmatter only. |
| R14 | blind-hunter | `FALLING_DISMISSED_SEC / 60` truncates (21,420 s vs 21,474 s) | **Real, low, rejected.** A 54 s difference on a quiet window of about 6 h that ends when the drop ends. Never visible. |
| R15 | blind-hunter | A dead test line; timing-based asserts may flake | **Real, low, rejected.** The 55-61 s windows give about 5 s of slack under Robolectric. Cosmetic. |
| R20 / R33 | edge-case-hunter, intent-alignment | The 33% and 50% steps fall below `MIN_ALARM_VOLUME` (0.6), and "full" can exceed phone volume | **False as a defect.** E02-REQ-01/02 require 33%, 50% and 67%. "Full" above stock is the louder, safe direction. |
| R23 | edge-case-hunter (deletion) | Removing the unconditional `activeTag = ""` loses a self-heal for a stale tag | **Maybe-false, low if true.** Same reasoning as R4: no stale-tag path found. Even if one exists, it only blocks vibrations below the stale tag's priority. |
| R41 | intent-alignment | The shared delete `PendingIntent` (request code 0) is refreshed every 60 s | **Known (D9), not worse.** Overlap of falling fast and missed reading needs `bg_missed_minutes` ≤ about 11 min. Re-posting falling fast can make a missed-reading swipe act as a falling dismiss: missed then keeps ringing, which is louder and safe. The unsafe direction (a falling swipe snoozing missed reading) is as likely as in stock. |
| R42 | intent-alignment | `MissedReadingActivity` now always writes the fork key on close | **False as a defect.** It writes `false`, which equals the default, when unticked. Stock behaviour is unchanged. |

## Raw finding index

| Raw | Lens | Short title | Outcome |
|---|---|---|---|
| R1 | blind-hunter | Plan INV-2 still says 300 s | Rejected (false at the tree) |
| R2 | blind-hunter | Phone checklist C outdated | F13 |
| R3 | blind-hunter | D9 "covered by tests" untrue | F4 |
| R4 | blind-hunter | Lock kept on muted stream | Rejected |
| R5 | blind-hunter | `glucoseAlarmIsSounding` too broad | F1 |
| R6 | blind-hunter | Replays repeat side effects | Rejected |
| R7 | blind-hunter | Formula not "identical" (profile, Medium, rounding) | F11 (rounding part false) |
| R8 | blind-hunter | Missed hook broader than docs | F14 |
| R9 | blind-hunter | Renewed drop jumps; untested | F10 |
| R10 | blind-hunter | Q2 interim default vs INV-2 | Rejected (tracked) |
| R11 | blind-hunter | D3 rationale | Rejected (false) |
| R12 | blind-hunter | No in-app feedback | Rejected (low) |
| R13 | blind-hunter | Plan review metadata | Rejected |
| R14 | blind-hunter | Integer division on the dismiss snooze | Rejected (low) |
| R15 | blind-hunter | Test cleanups and timing | Rejected (low) |
| R16 | edge-case-hunter | Clock moves backwards | F3 |
| R17 | edge-case-hunter | Vibrate off → silent ramp minutes | F2 |
| R18 | edge-case-hunter | `currentlyAlerting` suppresses while not sounding | F1 |
| R19 | edge-case-hunter | Glucose profile ignored | F11 |
| R20 | edge-case-hunter | Below `MIN_ALARM_VOLUME` | Rejected (spec) |
| R21 | edge-case-hunter | Unbounded overdue wakes | F15 |
| R22 | edge-case-hunter | `EnableControls` misses the checkbox | F16 |
| R23 | edge-case-hunter | Deletion: stale-tag self-heal | Rejected (maybe-false) |
| R24 | edge-case-hunter | Claim: one-line hooks | F17 |
| R25 | verification-gap | AlertPlayer hooks untested | F4 |
| R26 | verification-gap | `currentlyAlerting` branch untested | F5 |
| R27 | verification-gap | `calcuatleArmTime` hook untested | F6 |
| R28 | verification-gap | Episode-end hooks untested | F7 |
| R29 | verification-gap | 120 s boundary untested | F8 |
| R30 | verification-gap | Activity checkbox round trip untested | F9 |
| R31 | verification-gap (other) | Tests leak `activeTag` | F18 |
| R32 | verification-gap (other) | D9 test claim | F4 |
| R33 | intent-alignment | Absolute vs relative volume reading | Rejected (spec) |
| R34 | intent-alignment | REQ-05 reading (a) implemented; untested | F10 |
| R35 | intent-alignment | REQ-10 implemented as the broad reading | F1 |
| R36 | intent-alignment | REQ-07 episode end via the broader `else` | F14 |
| R37 | intent-alignment | INV-3 loose reading | F17 |
| R38 | intent-alignment | Vibration off → silent steps | F2 |
| R39 | intent-alignment | 30-min idle reset vs REQ-09 | F12 |
| R40 | intent-alignment | Tests hit helpers, not hook surfaces | F4 |
| R41 | intent-alignment | Shared delete intent refreshed every 60 s | Rejected (known, not worse) |
| R42 | intent-alignment | Activity always writes the fork key | Rejected (false) |

## Verification notes (code paths read)

These upstream paths were read at 1a4fc2dbe to verify the findings:

- `Notifications.onHandleIntent` → `notificationSetter`: the unclear-readings branch skips `checkForDropAllert`. Then `scheduleWakeup` (clamped to 6 minutes or less) and `calcuatleArmTime`.
- `OtherAlert`: the `UserNotification.timestamp <= now` gate, and the shared delete `PendingIntent` with request code 0.
- `BgReading.checkForDropAllert`, `checkForDropRiseAllert` and `getXRecentPoints`: the 26-minute recency window, and `time1 > 7` → true.
- `AlertPlayer`:
  - `triggerSoundAndVibration`, `playFile`: `activeTag` is set at line 356 before `prepareAsync`, and case 1 blocks only while playing.
  - `VibrateNotifyMakeNoise`: the profile-conditional cap, and Medium = 0.7.
  - `getPriority`, `adjustCurrentVolumeForAlert`.
- `JoH.vibrateInternal`: never sets `activeTag`. `JoH.wakeUpIntent`: `setExactAndAllowWhileIdle`.
- `ActiveBgAlert.currentlyAlerting` and `getAndUpdateAlertingMinutes`.
- `UserNotification`: `GetNotificationByType`, `snoozeAlert` and the legacy DB types.
- `MissedReadingService.onHandleIntent`: the `else` branch conditions, and `getOtherAlertReraiseSec`.
- `SnoozeOnNotificationDismissService`, and `MissedReadingActivity.EnableControls`.

## Handoff for a coding agent

- **Base:** `edeb37cae775c74e5f006294949f05044f542e31`. **Reviewed commit:** `1a4fc2dbe8d81101648ae78efc554bafc73a7e73`. The app code under review is unchanged up to HEAD (`git diff 1a4fc2dbe HEAD -- app` is empty).
- Nothing was run in this review. No fix or check has been confirmed.

**Patch findings to fix:**

1. **F3, backward clock jump.** In `AscendingOtherAlerts.onAlertRaised` and `adjustVolume`, a negative gap since the last sounding must not make the next sounding quieter than the monotonic-clock volume. Add the unit test described in F3.
2. **F4 to F10, missing tests.**
   - F4: the AlertPlayer hooks through `triggerSoundAndVibration`, checking the requested sound and that `activeTag` survives.
   - F5: the `currentlyAlerting` branch, shaped by the F1 decision.
   - F6: `calcuatleArmTime` by reflection.
   - F7: the missed-reading swipe through the service, a ramp-restart assertion after the falling swipe, and the `MissedReadingService` readings-OK path.
   - F8: the re-raise = 120 boundary.
   - F9: the missed-reading checkbox load and save in `MissedReadingActivityTest`.
   - F10: renewed-drop volume at +10 min and at more than 30 min.

   Each test must fail when its hook is removed. Run `tools/fork/gradle.sh :app:testProdReleaseUnitTest --tests '*AscendingOtherAlertsTest'` and the full suite (INV-4). Then correct DECISIONS D9's "covered by tests" wording if anything stays untested.
3. **F13.** Update `docs/fork/PHONE-TEST-CHECKLIST.md` section C for the renewed-drop and glucose-alarm exceptions, after F1 and F2 are decided.
4. **F14.** In `docs/fork/FORK-CHANGES.md` and DECISIONS D4, list every condition that ends a missed-reading episode.
5. **F15.** Bound the overdue re-check in `nextWakeTime`; extend `overdueReplayDoesNotSpin`.
6. **F16.** Add the fork checkbox to `MissedReadingActivity.EnableControls` as a single `// FORK:` line, and list it in FORK-CHANGES.md.
7. **F17.** Collapse the dismiss-service falling branch to one delegating line, or record the exception in FORK-CHANGES.md.
8. **F18.** Clear `AlertPlayer.activeTag` in both fork test classes' cleanup.

**Decision-needed findings (not the coding agent's to decide):**

- **F1:** narrow D8's glucose-priority suppression (recommended: drop the `currentlyAlerting` branch). Owner UX question.
- **F2:** behaviour when "Vibrate on alert" is off (recommended: skip the vibrate-only steps). Owner UX question.
- **F11:** apply "Ascend to medium" only under the Ascending glucose profile (recommended).
- **F12:** apply the 30-minute idle reset to falling fast only (recommended), or reword E02-REQ-09.

**Deferred:** none.

Safety-relevant items for DECISIONS.md (CLAUDE.md workflow step 4), once handled: F1, F2, F3 and F12.

## Outcomes (story 2.5, 2026-12-05)

Built by BMAD `bmad-build-auto` for ticket 2.5; plan `story-bmad-review-findings-on-the-ramp-are-fixed-and-tested-plan.md`. Decisions from DECISIONS.md D12. Not committed yet.

| Finding | Outcome |
|---|---|
| F1 | Fixed, option (a): the `currentlyAlerting()` branch is gone; only the `activeTag` priority lock mutes falling fast. Tests `fallingFastSoundsBetweenGlucoseAlarmPlays`, `fallingFastNeverInterruptsAGlucoseAlarm`, player test `fallingFastUnderALowAlarmPlaysNothingAndKeepsTheLock`. |
| F2 | Fixed, option (a): with "Vibrate on alert" off, a vibrate-only step plays the first audible step (33%). Hook passes `vibrate`. Tests `vibrationOffSkipsTheVibrateOnlyMinutes`, player test `vibrationOffPlaysTheFirstAudibleStepInsteadOfSilence`. |
| F3 | Fixed: a backward clock jump shifts the episode back. Test `clockMovedBackKeepsTheElapsedTimeVolume`. |
| F4 | Test added: `AscendingOtherAlertsPlayerTest` (volume played, lock kept). |
| F5 | Test added (shaped by F1): `fallingFastSoundsBetweenGlucoseAlarmPlays` (unsnoozed ActiveBgAlert, empty `activeTag` → sounds); muted under a higher-priority `activeTag`. |
| F6 | Test added: `alertServiceTimerWakesForTheReplay` (reflection on `calcuatleArmTime`). |
| F7 | Tests added: missed-reading swipe through the service, ramp-restart assertion after the falling swipe, `MissedReadingServiceAscendingTest` (episode ends on a "no alert due" pass, kept on an "alert due" pass). |
| F8 | Test added: `missedReadingWithReraiseOf120SecondsRamps`. |
| F9 | Test added: `MissedReadingActivityAscendingTest` (separate fork class, same helpers). |
| F10 | Tests added: `renewedDropContinuesTheRamp` (+10 min), `renewedDropAfterHalfAnHourStartsQuiet` (+31 min). |
| F11 | Fixed, option (a): "Ascend to medium" caps only under the Ascending glucose profile; canary pins upstream's condition. Test `ascendToMediumCapsOnlyUnderTheAscendingProfile`. |
| F12 | Fixed, option (a): idle reset for falling fast only. Tests `missedReadingContinuesLoudAfterALongDelayedWakeUp`, `staleEpisodeStartsQuietAgain` (now falling fast). |
| F13 | Doc fixed: PHONE-TEST-CHECKLIST.md section C (renewed drop starts loud; quiet only while a high/low alarm is playing), plus a vibration-off note in B. |
| F14 | Doc fixed: FORK-CHANGES.md and DECISIONS D4 list all four "no alert due" conditions, and the paths that leave an episode open. |
| F15 | Fixed: no extra wake-ups once a replay is over 10 min overdue. `overdueReplayDoesNotSpin` pins 5/9 min → 60 s, 11 min and 2 h → none. |
| F16 | Fixed: one `// FORK:` line in `EnableControls`. Test `checkboxGreysOutWithTheMissedReadingAlert`. |
| F17 | Fixed: dismiss-service falling block is one line (`onSwiped`); the AlertPlayer `else if` recorded in FORK-CHANGES as an accepted one-modified-line exception. |
| F18 | Fixed: all fork test classes clear `AlertPlayer.activeTag` in cleanup. |
