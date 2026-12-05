---
title: 'BMAD review findings on the ramp are fixed and tested'
type: bugfix
ticket: '5'
created: '2026-12-05'
status: built
baseline_revision: '135dfdae6ac1e70314204ef5ed618a8ea24a2192'
route: full
route_source: pinned
risk: high
review: thorough
review_source: pinned
lenses_ran: [blind-hunter, edge-case-hunter, verification-gap, intent-alignment]
review_loop_iteration: 0
followup_review_recommended: true
context:
  - CLAUDE.md
  - docs/fork/DECISIONS.md
  - docs/fork/FORK-CHANGES.md
  - _bmad-output/initiative-xdrip-fork/tickets/epic-ascending-other-alerts/tickets/review-2026-12-05-bmad-code-review.md
warnings: [oversized, dirty-tree-at-start]
deferred:
  - summary: >-
      A vibrate-only ramp step is silent when the phone cannot actually vibrate (no vibrator, or Android's system vibration/haptics switched off), even with "Vibrate on alert" on.
    evidence: |-
      The D12 F2 floor keys off the app's "Vibrate on alert" setting passed to triggerSoundAndVibration; JoH.vibrateInternal checks v.hasVibrator() and the OS may suppress app vibrations. Pre-existing since story 2.1 and identical to the glucose alerts' Ascending profile. Settle: decide whether to also floor when JoH.getVibrator() is null/!hasVibrator, and check on the owner's phone whether system haptics off suppresses JoH.vibrateInternal.
    location: >-
      app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java adjustVolume
    severity: medium
  - summary: >-
      Large wall-clock jumps: a backward jump stalls falling fast replays until the clock catches up (the replay record is due in the "future"); a forward jump over 30 minutes restarts the falling ramp quiet.
    evidence: |-
      UserNotification.timestamp drives OtherAlert's re-raise and nextWakeTime treats due-now > 60 s as dismissed; the D4 idle reset uses wall-clock now - last. Pre-existing (story 2.1); needs elapsedRealtime-based tracking to fix. Rare: needs a large time correction during an active drop.
    location: >-
      app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java onAlertRaised / nextWakeTime
    severity: low
---

<intent-contract>

## Intent

**Traces:** E02-REQ-01, E02-REQ-03, E02-REQ-04, E02-REQ-05, E02-REQ-07, E02-REQ-08, E02-REQ-09, E02-REQ-10, E02-REQ-12, INV-1, INV-2, INV-3, INV-4

**Problem:** BMAD's review of the shipped ramp (story 2.3) found four places where the fork plays an alert quieter than stock (F1, F2, F11, F12), a backward-clock bug (F3), endless overdue wake-ups (F15), hooks the tests never reach (F4–F10, F18), a multi-line hook (F17), an ungreyed checkbox (F16) and wrong docs (F13, F14).

**Approach:** Apply DECISIONS D12 exactly (F1 a, F2 a, F11 a, F12 a) inside `AscendingOtherAlerts`, fix F3/F15/F16/F17 with fork-class logic and one-line hooks, add a test per finding that fails when its hook or fix is removed, and correct the docs.

## Boundaries & Constraints

**Always:** INV-1 both switches off = byte-for-byte stock. INV-2 every change moves toward stock or louder. INV-3 upstream files get only one-line `// FORK:` hooks, each listed in FORK-CHANGES.md. INV-4 full suite 0 failures. New tests fail when their hook/fix is reverted (mutation-checked).

**Never:** change detection, thresholds, snooze lengths, notification text or channels; touch the glucose alerts' path; edit or weaken an upstream test; add preference keys (no golden change expected); decide Q2 (falling fast delay, story 2.4); write ticket files; commit, push or branch.

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| E02-REQ-10 (F1) | Glucose alert active but silent between plays | unsnoozed ActiveBgAlert row, `activeTag` empty, falling episode 9 min | falling fast plays at ramp volume (1.0) | — |
| E02-REQ-10 (F1) | Higher-priority sound playing/loading | `activeTag = low_glucose_level` | falling fast volume 0, lock kept | — |
| INV-2 (F2) | "Vibrate on alert" off | ramp minute 0–2, delay on | 33% (first audible step), never 0 | — |
| INV-2 (F11) | Ascend to medium on, glucose profile High | minute 9 | 100% (cap only under Ascending profile) | — |
| E02-REQ-09 (F12) | Missed reading, 2 h since last sounding | episode open | continues at elapsed-time volume (1.0) | — |
| E02-REQ-05 (F12) | Falling fast, >30 min since last sounding | renewed drop | new quiet episode (0, delay on) | — |
| E02-REQ-05 (F10) | Falling fast renewed 10 min after last sounding | episode open | elapsed-time volume (1.0) | — |
| E02-REQ-09 (F3) | Clock moved back 1 h | start/last 1 h ahead of now, episode 9 min | elapsed-time volume (1.0), not 0 | shift start/last back by the jump |
| E02-REQ-08 (F8) | Re-raise exactly 120 s | missed switch on, fresh episode | ramp applies (0, delay on) | — |
| INV-2 (F15) | Falling record overdue 2 h (readings unclear) | record exists | no extra wake-up (`Long.MAX_VALUE`) | 5 min overdue still re-checks in 60 s |
| E02-REQ-04 (F6) | Replay timer through `Notifications.calcuatleArmTime` | switch on + drop record / switch off | ≤ now+61 s / stock (`Long.MAX_VALUE`) | — |
| E02-REQ-07 (F7) | Missed swipe via dismiss service, re-raise on | episode 8 min | stock snooze set, episode ended | — |
| E02-REQ-07 (F7) | Readings OK pass of MissedReadingService | episode open | episode ended | — |
| INV-1 (F4) | Vibrate-only ramp step through `triggerSoundAndVibration` | override-silent on, `activeTag` low | no sound requested, `activeTag` kept; 9-min episode requests a sound | — |

</intent-contract>

## Code Map

- `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java` -- all logic: `onAlertRaised` (F3, F12), `adjustVolume` (F1, F2, F11), `glucoseAlarmIsSounding` (F1), `nextWakeTime` (F15), new one-line-hook target for the dismiss service (F17). `AlertPlayer.isAscendingMode(ctx)` is public (use for F11; `getAlertProfile` is private).
- `utilitymodels/AlertPlayer.java:799` -- hook line; add the `vibrate` argument (still one line). `:804` `else if` stays (one modified line; record as accepted in FORK-CHANGES).
- `services/SnoozeOnNotificationDismissService.java:67-70` -- 4-line falling block becomes one delegating line.
- `MissedReadingActivity.java` `EnableControls` -- one line greys the fork checkbox (assigned in `onCreate` before `enableAllControls()`).
- `utilitymodels/Notifications.java:472` private `calcuatleArmTime(Context,long,boolean)` -- reflect in tests; `new Notifications()` works.
- `services/MissedReadingService.onHandleIntent` -- reaches the `else` hook with `bg_missed_alerts` on, follower collection (`dex_collection_method=Follower`), uptime ≥ 15 min (`ShadowSystemClock.advanceBy`), no readings (`getTimeSinceLastReading` = 0).
- Test harnesses: `AlertPlayerSystemSoundTest` (`ShadowMediaPlayer.setMediaInfoProvider`, override-silent so volume > 0), `MissedReadingActivityTest` helpers, `SnoozeOnDismissAscendingTest.swipe`.
- `ActiveBgAlert.Create(uuid, false, next)` / `ClearData()` -- for F5.

## Tasks & Acceptance

**Execution:**
- [x] `AscendingOtherAlerts.java` -- F1 drop `currentlyAlerting()`; F2 `adjustVolume(..., vibrate)` floors a 0 ramp step at the first audible step when `!vibrate`; F11 cap only when `isAscendingMode`; F12 idle reset for FALLING only; F3 shift start/last back on negative gap; F15 `Long.MAX_VALUE` once overdue > 10 min; F17 `onSwiped(type, accepted)`; fix Javadoc "kept identical".
- [x] `AlertPlayer.java`, `SnoozeOnNotificationDismissService.java`, `MissedReadingActivity.java` -- one-line hooks (F2, F17, F16).
- [x] `AscendingOtherAlertsTest.java` -- add F2, F3, F5, F6, F8, F10, F11, F12, F15 tests; pass `vibrate`; canary pins the profile condition; clear `activeTag`, ActiveBgAlert, `bg_alert_profile` in reset (F18).
- [x] new `utilitymodels/AscendingOtherAlertsPlayerTest.java` -- F4 (and F2 through the player).
- [x] `SnoozeOnDismissAscendingTest.java` -- F7 missed swipe + ramp restart; F18 cleanup.
- [x] new `services/MissedReadingServiceAscendingTest.java` -- F7 readings-OK path.
- [x] new `MissedReadingActivityAscendingTest.java` -- F9 load/save round trip, F16 greying.
- [x] `docs/fork/PHONE-TEST-CHECKLIST.md` C (F13), `FORK-CHANGES.md` (hooks, new tests, F14 end conditions), `DECISIONS.md` D4/D8/D9 (F14, test claim).

**Acceptance Criteria:**
- INV-1: WHEN both fork switches are off, the existing switch-off tests and the full upstream suite shall pass unchanged.
- INV-3: WHEN `git diff` of an upstream file is read, each fork change shall be one line marked `FORK:` and listed in FORK-CHANGES.md.
- INV-4: WHEN `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest` runs, the result shall be 0 failures.
- WHEN each new test's hook or fix is reverted, that test shall fail.

## Implementation Notes

- **Logic (AscendingOtherAlerts):** F1 `glucoseAlarmIsSounding` is now only the `activeTag` priority check. F2 `adjustVolume(ctx, type, stock, vibrate)` floors a 0 ramp step at `volumeFrac(MAX_VIBRATING_MINUTES + 1, ...)` when `!vibrate` (not when F1 mutes). F11 "to medium" only `&& AlertPlayer.isAscendingMode(ctx)`. F12 idle reset only for FALLING. F3 negative gap shifts `start` back by `last - now` before the idle check. F15 `OVERDUE_GIVE_UP_MS` = 10 min → `Long.MAX_VALUE`; ≤ 10 min overdue keeps the 60 s re-check. F17 new `onSwiped(type, accepted)`. Javadoc "kept identical" corrected. `STORE_START`/`STORE_LAST` made public so tests in `services` can read them (fork-only class).
- **Upstream hooks:** AlertPlayer volume line gains `vibrate` (still one line; `else if` recorded as accepted exception). Dismiss service: 4-line falling block → one `onSwiped` line at the end of `onHandleIntent` (diff vs upstream now +1 import, +2 lines). MissedReadingActivity: one `setEnabled` line in `EnableControls`.
- **Tests:** AscendingOtherAlertsTest 32 (new: F2 ×2, F3, F5, F6, F8, F10 ×2, F11, F12; F15 case added to `overdueReplayDoesNotSpin`; canary pins the profile condition; reset clears `activeTag`, ActiveBgAlert, `bg_alert_profile`). New AscendingOtherAlertsPlayerTest 3 (F4, F2 through the player), MissedReadingServiceAscendingTest 1 (F7), MissedReadingActivityAscendingTest 4 (F9, F16). SnoozeOnDismissAscendingTest 3 (F7 missed swipe; ramp-restart assert after the falling swipe with an 8-min episode; F18 cleanup).
- **Test harness notes:** `Pref` binds to the first preference store it sees, while `AlertPlayer.getAlertProfile`, the dismiss service's re-raise read and the activity's `onDestroy` use the current app's `PreferenceManager` store; tests set each value on the side that reads it.
- **Mutation check (20 mutants, all killed):** F1 branch restored; F2 floor removed; F2 hook passes `true`; F11 profile condition removed; F12 idle reset for missed; F3 shift removed; F15 give-up removed; F17 `onSwiped` line removed; F16 line removed; F9 load removed; F9 save removed; F4 `else if` → `else`; F4 volume hook moved above the floor; F6 arm-time hook removed; F7 missed swipe hook removed; F7 MissedReadingService hook removed; F8 `<=` → `<`; F10 `onConditionCleared` ends falling; F7 `onDismissed` without `endEpisode`; canary with upstream's profile condition removed. Each made its named test(s) fail.
- **Docs:** FORK-CHANGES (hooks, accepted exception, new tests, episode end conditions F14), DECISIONS D4/D8/D9, PHONE-TEST-CHECKLIST B (vibration-off note) and C (F13), README "Ascend to medium" wording.
- **Follow-up review fixes:** swipe-guard and other-type swipe tests; player tests now assert the played volume (`volumeForThisAlert`, alarm stream pinned low so stock 0.6 differs from 1/3 and 1) and drive the F1 mute through the real player; MissedReadingService "alert due" pass keeps the episode; F15 bound pinned at 9/11 min. `glucoseAlarmIsSounding` → `higherPrioritySoundIsActive`; wording: falling fast under a louder sound gets no sound and no vibration. Known open missed-reading paths documented (D4, FORK-CHANGES). 6 more mutants, all killed.

## Plan Change Log

## Review Triage Log

### 2026-12-05 — Review pass
- verdicts: 33 findings — high 0, medium 7, low 23, false 3, maybe-false 0
- findings:
  - `[medium]` `[patch]` (verification-gap) The 2 s swipe guard now reaches the fork as `onSwiped(..., accepted)` and no test sends a swipe under 2 s — added `swipeWithinTwoSecondsIsIgnored` (replay still due ≤ 61 s, episode unchanged); mutant "ignore accepted" killed.
  - `[low]` `[patch]` (intent-alignment 1) Falling fast under a higher-priority lock gets no vibration either (`JoH.vibrateInternal` drops priority 75 under 90), but docs/comment say "vibrates"; no player-level test — wording fixed in code comment, D8, D9, checklist C; player test `fallingFastUnderALowAlarmPlaysNothingAndKeepsTheLock` added (mutant `else if`→`else` killed).
  - `[low]` `[reject]` (intent-alignment 2) F3 keeps elapsed time as of the last sounding, not the true monotonic elapsed time; a backward jump also skips the idle check once — the lost span is at most one repeat interval (≤ 120 s) and both errors are on the louder side; measuring true elapsed time needs extra clock state (complexity for a rare event).
  - `[low]` `[patch]` (intent-alignment 3) Without the idle reset, a missed-reading episode stays open when `MissedReadingService` returns early (alert off, no sensor, uptime < 15 min); next alert continues loud — safe direction (D12 F12); documented in D4 and FORK-CHANGES "How a ramp episode ends".
  - `[low]` `[reject]` (intent-alignment 4) F11/F2/F12 make the story's E02-REQ-03/-01/-09 wording incomplete — requirement text lives in ticket files this workflow must not write; reported to the owner/PO for a ticket refresh. Code follows D12.
  - `[medium]` `[defer]` (intent-alignment 5) F2 floor keys off the "Vibrate on alert" setting, not whether a vibration is delivered (no vibrator, system vibration off) — pre-existing since story 2.1 (same as the glucose alerts' Ascending profile); deferred.
  - `[low]` `[reject]` (intent-alignment 6) Second half of `alertServiceTimerWakesForTheReplay` (switch off → `Long.MAX_VALUE`) would pass with the hook removed — the first half bites (mutant killed); the second half only documents stock and costs nothing.
  - `[low]` `[reject]` (intent-alignment 7) `MissedReadingServiceAscendingTest` reaches the `else` branch with no readings, not with readings resuming — same branch and same hook line; creating the "resumed" history adds nothing the hook can distinguish. Negative case added for BH8.
  - `[low]` `[patch]` (intent-alignment 8) F15 tested only far from its bound — 9 min → 60 s and 11 min → `Long.MAX_VALUE` pinned; mutants 8 and 12 min killed.
  - `[low]` `[patch]` (intent-alignment 9) Verify clause: review report has no per-finding outcomes — "Outcomes (story 2.5)" table appended to `review-2026-12-05-bmad-code-review.md`; mutation evidence recorded in Implementation Notes.
  - `[false]` `[reject]` (intent-alignment 10) INV-3 strict: the AlertPlayer `else if` is a modified line — the review itself offered "record as accepted exception" (F17 option), done in FORK-CHANGES; every other hook is a single line.
  - `[low]` `[reject]` (intent-alignment 11) Extras: `STORE_*` made public, STATUS edits, Medium-profile Javadoc — fork-only class, no upstream effect; STATUS is the owner's board; the Javadoc states existing behaviour.
  - `[low]` `[patch]` (blind-hunter 1) "Falling fast only vibrates" wording is wrong — same as intent-alignment 1; fixed.
  - `[low]` `[defer]` (blind-hunter 2) After a large backward clock jump the falling replay record is due far in the future so replays stall; a forward jump > 30 min restarts the falling ramp quiet — pre-existing (2.1 replay timer, D4 idle reset, upstream timestamp semantics); rare; deferred.
  - `[low]` `[patch]` (blind-hunter 3) Watch/companion snooze (`BroadcastService.java:365`), alert off, sensor stopped, switch/re-raise off leave a missed episode open — confirmed; documented as accepted safe-direction behaviour in D4 and FORK-CHANGES.
  - `[medium]` `[defer]` (blind-hunter 4) "Never completely silent" not guaranteed (no vibrator, system haptics off, priority block) — grouped with intent-alignment 5; the priority-block case is not silence (a louder alarm is sounding); deferred.
  - `[low]` `[patch]` (blind-hunter 5) Player test counts sounds, not the volume played — now asserts `volumeForThisAlert` (1.0 at minute 9, 1/3 with vibration off; alarm stream pinned low so stock 0.6 differs); mutant "hook removed" killed.
  - `[low]` `[patch]` (blind-hunter 6) F1 falling mute never driven through the player; lock assertion could not fail — player test added; useless assertion replaced by a Javadoc line.
  - `[medium]` `[patch]` (blind-hunter 7) `onSwiped` missing the under-2 s and other-type cases — grouped with verification-gap; added `swipeWithinTwoSecondsIsIgnored` and `swipeOfAnotherAlertLeavesFallingFastAlone`.
  - `[medium]` `[patch]` (blind-hunter 8) No negative case for the MissedReadingService hook: moving it above the `if` would end the episode every pass (ramp stuck vibrate-only) — added `passThatRaisesTheAlertKeepsTheEpisode` (BgReading 40 min old); mutant killed.
  - `[false]` `[reject]` (blind-hunter 9) Checkbox read via `Pref`, written via `prefs`, so not a round trip; checkbox active with re-raise off — in the app both are the same default store (they differ only under Robolectric); greying by re-raise is a UX change the label already covers.
  - `[low]` `[patch]` (blind-hunter 10) STATUS.md hold-off row contradicts 1.7/2.2 — 1.7/2.2 now point to the 2.5 build; 2.5 row "Built and tested, not yet released".
  - `[false]` `[reject]` (blind-hunter 11) D12 records F1 without the owner — D12 is the recorded decision this ticket was dispatched to implement; it moves every case to the stock/louder side (safety rule 2).
  - `[low]` `[reject]` (blind-hunter 12) Reflection on misspelled `calcuatleArmTime` is brittle — a rename fails the test loudly, which is the intended signal to re-check the hook.
  - `[low]` `[reject]` (blind-hunter 13) Public `STORE_*`, duplicated test helpers, two PreferenceManager imports — test-only cosmetics in fork files; no named harm.
  - `[low]` `[patch]` (blind-hunter 14) `glucoseAlarmIsSounding` misnamed, class Javadoc ignores the accepted exception, over-long Javadoc line, per-minute profile logging — renamed `higherPrioritySoundIsActive`, Javadocs fixed; log noise rejected (same per-play logging upstream's glucose path does).
  - `[low]` `[patch]` (blind-hunter 15) F15 bound unpinned — same as intent-alignment 8; pinned.
  - `[medium]` `[defer]` (edge-case 1) No vibrator → minutes 0–2 silent — grouped with intent-alignment 5; deferred.
  - `[low]` `[defer]` (edge-case 2) Forward clock jump > 30 min restarts falling quiet — grouped with blind-hunter 2; deferred.
  - `[low]` `[reject]` (edge-case 3) Backward jump after a real > 30 min idle skips the reset, so a new drop starts loud — louder side; rare.
  - `[low]` `[reject]` (edge-case 4) Overdue > 10 min for other reasons waits for the next reading/6-min cap — at most one ≤ 6 min gap, after which the drop check re-raises; stock never repeats at all.
  - `[low]` `[reject]` (edge-case 5) Checkbox enabled while re-raise is off — grouped with blind-hunter 9; label states the condition.
  - `[medium]` `[patch]` (edge-case 6) `rampAtFullVolumePlaysTheSound` passes with the hook removed; `fallingFastStaysMuted...` passes with F2 reverted — player tests now assert played volume (hook-removal mutant kills all four); the latter documented as guarding F2-must-not-override-F1.

## Design Notes

- F2 floor = `volumeFrac(MAX_VIBRATING_MINUTES + 1, delay, toMedium)` (1/3), so it follows the same formula; applies only when the ramp step is 0 because of the delay, not when F1 mutes it (a louder alarm is then sounding).
- F3: `if (last != 0 && now < last) { start -= last - now; last = now; }` before the idle check: keeps the elapsed time as of the last sounding (never quieter than that sounding).
- F15 bound 10 min: the stock 6-minute cap and each new reading still run Notifications, so nothing is lost; the existing 5-min-overdue case keeps its 60 s re-check.
- Fork tests that already exist keep their names (story 2.1's Verification table cites them); `staleEpisodeStartsQuietAgain` moves to falling fast per F12.

## Verification

**Commands:**
- `tools/fork/gradle.sh :app:testProdReleaseUnitTest --tests '*AscendingOtherAlerts*' --tests '*SnoozeOnDismissAscendingTest' --tests '*MissedReadingServiceAscendingTest' --tests '*MissedReadingActivity*'` -- expected: all pass
- `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest` -- expected: BUILD SUCCESSFUL, 0 failures (count > 1387)

**Manual checks (if no CLI):**
- `git diff -- app/src/main` shows only one-line `FORK:` hooks in upstream files.

## Auto Run Result

Status: built

**Summary:** Applied DECISIONS D12 (F1 a, F2 a, F11 a, F12 a) in `AscendingOtherAlerts`, fixed F3, F15, F16, F17, added tests for F4–F10 and F18, and corrected the docs (F13, F14). All behaviour changes move toward stock or louder; with both fork switches off nothing changes (switch-off tests and the full upstream suite pass).

**Files changed:**
- `app/src/main/java/.../utilitymodels/AscendingOtherAlerts.java` -- F1, F2, F3, F11, F12, F15 logic; `onSwiped` (F17); `higherPrioritySoundIsActive`; Javadoc fixes; `STORE_*` public for tests.
- `app/src/main/java/.../utilitymodels/AlertPlayer.java` -- hook line now passes `vibrate` (one modified line).
- `app/src/main/java/.../services/SnoozeOnNotificationDismissService.java` -- 4-line falling block replaced by one `onSwiped` line.
- `app/src/main/java/.../MissedReadingActivity.java` -- one `setEnabled` line in `EnableControls` (F16).
- `app/src/test/.../utilitymodels/AscendingOtherAlertsTest.java` -- 32 tests (new F2, F3, F5, F6, F8, F10, F11, F12, F15 cases; canary pins the profile condition; F18 cleanup).
- `app/src/test/.../utilitymodels/AscendingOtherAlertsPlayerTest.java` (new, 4) -- F4/F2/F1 through the real player, asserting the volume played and the audio lock.
- `app/src/test/.../services/SnoozeOnDismissAscendingTest.java` (5) -- F7 swipes, swipe guard, other-type swipe, F18.
- `app/src/test/.../services/MissedReadingServiceAscendingTest.java` (new, 2) -- F7 episode end on "no alert due", kept on "alert due".
- `app/src/test/.../MissedReadingActivityAscendingTest.java` (new, 4) -- F9 load/save, F16 greying.
- `docs/fork/FORK-CHANGES.md`, `DECISIONS.md` (D4, D8, D9), `PHONE-TEST-CHECKLIST.md` (B, C), `README.md`, `STATUS.md`; outcome table appended to `review-2026-12-05-bmad-code-review.md`.

**Review findings:** 33 (high 0, medium 7, low 23, false 3). Patched: 4 entries at medium (swipe guard tests, MissedReadingService negative case, non-biting player tests) plus low wording/doc/boundary fixes. Deferred: 2 (vibration-capability floor; large clock jumps), both pre-existing. Rejected: 3 false (INV-3 strict reading, checkbox Pref/prefs store, D12 owner question) and low items listed in the Review Triage Log with reasons.

**Follow-up review recommendation:** true (first pass, 3 medium entries patched). Named risk: the patch round added test harness state that no lens reviewed (player test pins the alarm stream volume and resets `volumeForThisAlert`/`volumeBeforeAlert`; MissedReadingService test resets `Home`'s follower cache by reflection and writes BgReading rows). The full suite passed in one order; a cross-class state leak would show as order-dependent failures.

**Verification:**
- Targeted: `tools/fork/gradle.sh :app:testProdReleaseUnitTest --tests '*AscendingOtherAlerts*' --tests '*SnoozeOnDismissAscendingTest' --tests '*MissedReadingServiceAscendingTest' --tests '*MissedReadingActivity*'` -- passed.
- Full: `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest` -- BUILD SUCCESSFUL, 1410 tests, 0 failures, 0 errors (was 1387). Settings golden unchanged (no new preference).
- Mutation checks: 26 mutants, each killed by its named test (see Implementation Notes).
- `tickets.py trace`: clean; 2.5 plan covers all its ids.
- Manual: `git diff -- app/src/main` shows only one-line `FORK:` hooks in upstream files (plus the recorded `else if` exception).

**Residual risks / deviations:**
- Workflow deviations by instruction of the dispatcher: the working tree was already dirty at start (this ticket's own inputs: D12, tickets.toml, STATUS, review report), so the step-01 clean-tree halt was not applied; Finalize's commit and clean-tree check were skipped (no commits, pushes or branches requested). Changes are left in the working tree for review.
- The story/epic requirement wording (E02-REQ-01, -03, -09, -10) no longer describes F2/F11/F12 exactly; ticket files were not edited (PO task).
- Behaviour changed: the owner must run the phone checklist on the next release build.
