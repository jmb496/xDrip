---
title: 'Swiping one other alert never silences the falling fast ramp'
type: bugfix
ticket: '6'
created: '2026-12-05'
status: built
baseline_revision: '95c066ffb731c44833d7ec9fd8030a06ee5b3070'
route: full
route_source: pinned
risk: high
review: thorough
review_source: pinned
lenses_ran: [blind-hunter, edge-case-hunter, verification-gap, intent-alignment]
review_loop_iteration: 0
followup_review_recommended: false
context:
  - CLAUDE.md
  - docs/fork/DECISIONS.md
  - docs/fork/FORK-CHANGES.md
warnings: [dirty-tree-at-start, oversized]
deferred:
  - summary: >-
      Swiping any other alert stops the alert player, cutting off a falling fast sound that is playing at that moment.
    evidence: |-
      SnoozeOnNotificationDismissService.onHandleIntent calls AlertPlayer.getPlayer().stopAlert(...) for every non-bg_alerts swipe, whatever the type. Stock does the same (including during the stock one-shot falling fast sound). After story 2.6 the ramp itself is no longer stopped, so the next minute's replay sounds. Settle: decide whether stopAlert should skip when the sounding type differs from the swiped type (an upstream-file change).
    location: >-
      app/src/main/java/com/eveningoutpost/dexdrip/services/SnoozeOnNotificationDismissService.java onHandleIntent
    severity: low
  - summary: >-
      docs/fork/ALERTS-GUIDE.md still says all other alerts share one swipe action and cites the old lines.
    evidence: |-
      ALERTS-GUIDE.md "Worth knowing" (around line 395) and "Where this comes from" (around line 408, "one shared swipe action 1042-1046"). True with both switches off; with either switch on it is fixed by story 2.6. The dispatcher excluded ALERTS-GUIDE.md from this run (owner/dispatcher updates it, with STATUS.md and README.md, when the fix is released).
    location: >-
      docs/fork/ALERTS-GUIDE.md
    severity: low
---

<intent-contract>

## Intent

**Traces:** E02-REQ-06, E02-REQ-07, E02-REQ-13, INV-1, INV-2, INV-3, INV-4

**Problem:** `Notifications.OtherAlert` gives every other-alert notification the same delete PendingIntent (`getService(context, 0, …, FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE)`), so its extras (`alertType`, `raisedTimeStamp`) are those of the newest post. With the falling fast ramp re-posting every minute, swiping a forecasted low, persistent high, rising fast or missed reading reaches `SnoozeOnNotificationDismissService` as `bg_fall_alert` and stops the falling fast ramp (quieter than stock, D14); the swiped alert's own stock handling (missed reading snooze) is lost, and swiping falling fast while missed reading re-posts snoozes missed reading instead.

**Approach:** With either fork "Ascending volume" switch on, the delete PendingIntent uses a per-type, non-zero request code from a new fork method `AscendingOtherAlerts.deleteRequestCode(type)`, so each alert type has its own PendingIntent and extras; with both switches off the method returns 0 (upstream). The change is one modified upstream line marked `// FORK:`.

## Boundaries & Constraints

**Always:** INV-1 both switches off = upstream request code 0, byte-for-byte stock delete intents. INV-2 a swipe acts only on the swiped alert: never stops or snoozes a different alert. INV-3 one-line `// FORK:` hook, listed in FORK-CHANGES.md. INV-4 full suite 0 failures. Each new test fails when the hook is reverted (mutation-checked).

**Never:** change the content intent (Home, request code 0, no extras) or the full-screen intent (no extras; sharing is harmless); change notification ids, channels, text, snooze lengths or the dismiss service logic; touch the glucose alerts' snooze PendingIntent (`AlertPlayer.snoozeIntent`, code 0, mutable: a different PendingIntent key from the immutable other-alert one); decide Q2 (story 2.4); edit `docs/fork/STATUS.md`, `README.md`, `MAINTENANCE.md`, `ALERTS-GUIDE.md`; commit, push or branch.

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| E02-REQ-13, INV-2 | Missed reading swiped while falling fast ramps | falling switch on, re-raise 60 s on; missed posted, then falling posted (newest); swipe the missed notification's delete intent after > 2 s | dismiss service sees `bg_missed_alerts`; falling replay still due ≤ 61 s and its episode start unchanged; missed reading gets the stock snooze (≥ 15 min) | — |
| E02-REQ-13, INV-2 | Forecasted low swiped while falling fast ramps | falling switch on; predicted low posted, then falling | service sees `bg_predict_alert`; falling replay and episode untouched | — |
| E02-REQ-06, E02-REQ-13 | Falling fast swiped while missed reading re-posts | falling switch on, re-raise on; falling posted, then missed (newest) | service sees `bg_fall_alert`; falling stops (due > 1 h); missed reading not snoozed (due ≤ 61 s) | — |
| E02-REQ-07 | Missed reading switch only | missed switch on, falling switch off | per-type codes still used (either switch) | — |
| INV-1 | Both switches off | any other alert posted | delete PendingIntent request code 0, one shared PendingIntent as upstream | — |

</intent-contract>

## Code Map

- `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/Notifications.java:1046` -- `mBuilder.setDeleteIntent(PendingIntent.getService(context, 0, deleteIntent, …))` inside the private `OtherAlert(...)`; replace `0` with `AscendingOtherAlerts.deleteRequestCode(type)` on the same line + `// FORK:` comment. `AscendingOtherAlerts` is already referenced in this file (same package, no import).
- Notification ids (octal constants, `Notifications.java:113-119`): unclear 7, missed 8, rise 9, fall 10, predict 11, persistent high 13, ob1 restart 14 — one id per type, so notify-replace and `cancel(id)` are per type already; a distinct PendingIntent changes neither (app `cancel` never fires a delete intent).
- `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java` -- add `public static int deleteRequestCode(String type)`; reuse `isEnabled(MISSED/FALLING)`.
- `app/src/main/java/com/eveningoutpost/dexdrip/services/SnoozeOnNotificationDismissService.java` -- read-only; missed/unclear branch snoozes with re-raise on (reads re-raise from the app's `PreferenceManager` store); other types reach `onSwiped`.
- `AlertPlayer.snoozeIntent` (`AlertPlayer.java:545`) -- glucose alert's delete intent, request code 0 without `FLAG_IMMUTABLE`; do not change.
- Test harness to reuse: `app/src/test/java/com/eveningoutpost/dexdrip/services/SnoozeOnDismissAscendingTest.java` (pref setup/cleanup, `dueInSeconds`, re-raise written to both `Pref` and `PreferenceManager`, `AlertPlayer.activeTag` reset). Robolectric 4.16, sdk 26: `shadowOf(NotificationManager).getNotification(id).deleteIntent`, `shadowOf(PendingIntent).getSavedIntent()` / `getRequestCode()`.

## Tasks & Acceptance

**Execution:**
- [x] `AscendingOtherAlerts.java` -- add `deleteRequestCode(type)`: 0 when both switches are off, else a stable non-zero per-type code -- one PendingIntent per alert type.
- [x] `Notifications.java` -- one modified line at the delete intent, `// FORK:` -- the hook.
- [x] `app/src/test/java/com/eveningoutpost/dexdrip/services/OtherAlertSwipeIntentTest.java` (new) -- the five matrix rows through the real `Notifications` posts, the notification's own delete PendingIntent and the real dismiss service; plus distinct non-zero codes for the eight known types (incl. "BlueReader Alarm").
- [x] `docs/fork/FORK-CHANGES.md` -- new hook row and new test file; `docs/fork/DECISIONS.md` -- D9 shared-intent item fixed when a switch is on, D14 outcome; epic -- add E02-REQ-13 and its coverage row; `tickets.toml` entry 6 `covers` += E02-REQ-13.

**Acceptance Criteria:**
- E02-REQ-13: WHEN the owner swipes one other-alert notification while a fork switch is on, the dismiss service shall receive that notification's own alert type and raise time.
- INV-1: WHEN both fork switches are off, the other-alert delete PendingIntent shall use request code 0.
- INV-3: WHEN `git diff 95c066ffb -- app/src/main` is read, the only upstream-file change shall be one line marked `FORK:`, listed in FORK-CHANGES.md.
- INV-4: WHEN `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest` runs, the result shall be 0 failures and more than 1410 tests.
- WHEN the hook is reverted to request code 0, each swipe test shall fail; WHEN the switch gate is removed, the switches-off test shall fail.

## Implementation Notes

- 2026-12-05: `AscendingOtherAlerts.deleteRequestCode(type)` returns 0 unless `isEnabled(MISSED) || isEnabled(FALLING)`, else `type.hashCode()` with 0 (and a null type) mapped to 1. Hook: `Notifications.java` line 1046, request code `0` -> `AscendingOtherAlerts.deleteRequestCode(type)`, `// FORK: own swipe intent per alert type`. `git diff 95c066ffb -- app/src/main` = that one line + the fork class.
- `OtherAlertSwipeIntentTest` (6 tests): rows 1-3 post through `Notifications.bgMissedAlert` / `lowPredictAlert` / `DropAlert`, take the posted notification's `deleteIntent` from `ShadowNotificationManager`, hand a copy of its saved intent (raise time moved back 10 s, i.e. swiped 10 s after it appeared) to the real `SnoozeOnNotificationDismissService`, assert the outcome first, then that the saved intent carries the swiped alert's own type and a raise time inside that alert's own post window (posts are 5 ms apart so the windows do not overlap). Row 4 (missed switch only) and row 5 (both off: codes 0, shared intent carrying the newest post's type, `deleteRequestCode` 0 for all eight types) check the PendingIntents directly. `knownTypesGetDistinctNonZeroCodes` pins distinct non-zero codes for the eight known types (the seven in `Notifications` plus `"BlueReader Alarm"` from `blueReader.java`) with each switch on. The swipe tests assert the intent the notification holds; the service gets a copy with the raise time moved back 10 s.
- Mutation checks (2026-12-05): hook reverted to `0` -> rows 1-4 fail (rows 1-3 on the outcome: falling fast replay snoozed / missed reading snoozed; row 4 on the request code); switch gate removed -> `bothSwitchesOffKeepTheStockSharedSwipeIntent` fails. Both restored; targeted run green.

- Review patch round (2026-12-05): test wording `received` → `held`; `"BlueReader Alarm"` (from `blueReader.java:78`) added to `KNOWN_TYPES`; FORK-CHANGES row says why the hook is a modified line; D14 notes that notifications already on screen when a switch is turned on keep the shared swipe until re-posted; entry 6 description says "either fork Ascending volume switch"; phone checklist C gains a "swipe another alert, falling fast keeps going" bullet.
- Independent mutation re-check by the orchestrator after the patch round: hook reverted to `0` → `missedReadingSwipeLeavesTheFallingFastRampAlone`, `forecastedLowSwipeLeavesTheFallingFastRampAlone`, `fallingFastSwipeStopsFallingFastAndNotMissedReading`, `missedReadingSwitchAloneGivesEachAlertItsOwnSwipeIntent` fail; switch gate removed → `bothSwitchesOffKeepTheStockSharedSwipeIntent` fails. `knownTypesGetDistinctNonZeroCodes` calls the fork method directly (killed by a constant-code mutant, not by the hook revert). Sources restored (byte-compared) and the full suite re-run.

## Plan Change Log

## Review Triage Log

### 2026-12-05 — Review pass
- verdicts: 24 findings — high 0, medium 0, low 20, false 4, maybe-false 0 (blind-hunter 13, edge-case 4, verification-gap 1 other finding and 0 gaps, intent-alignment 6)
- findings:
  - `[low]` `[patch]` (blind-hunter 1) The hook modifies an upstream line but FORK-CHANGES only says "(one modified upstream line)" — row now states it is a single modified line because the argument sits inside the upstream call, and how to re-apply it on a sync (same kind as the existing `RiseDropAlert` re-raise hook).
  - `[low]` `[patch]` (blind-hunter 2) Ticket entry 6 description says "falling fast switch" while code/plan/D14/E02-REQ-13 gate on either switch — description changed to "With either fork Ascending volume switch on" (the dispatcher's instruction; nothing else in the entry changed).
  - `[low]` `[reject]` (blind-hunter 3) Rising fast, persistent high, unclear readings not swiped end to end — every type goes through the same `OtherAlert` line; `knownTypesGetDistinctNonZeroCodes` pins a distinct non-zero code per type, and the dismiss service's per-type handling is unchanged and covered by `SnoozeOnDismissAscendingTest`; more end-to-end tests add no path the hook can distinguish.
  - `[low]` `[reject]` (blind-hunter 4) "Clear all" claim untested — clear-all fires each notification's own delete PendingIntent (Android behaviour, not app code); the per-notification PendingIntents it would fire are exactly the ones the swipe tests exercise.
  - `[low]` `[patch]` (blind-hunter 5) `swipeNotification` returns the held intent but callers call it `received` and messages say "the dismiss service receives" — renamed to `held`, Javadoc and messages now say "swipe intent the notification holds"; no behaviour change.
  - `[false]` `[reject]` (blind-hunter 6) Row 4 does not set `falling_alert`, so it "passes by accident" — `Notifications.DropAlert` → `RiseDropAlert` → `OtherAlert` posts regardless of `falling_alert` (that pref is read by the alert check and `nextWakeTime`, not by the post), so row 4 posts falling fast deliberately.
  - `[low]` `[patch]` (blind-hunter 7) `KNOWN_TYPES` is hand-copied and can go stale; hash collisions — verified an eighth type exists (`blueReader.java:78`, `"BlueReader Alarm"` via `RiseDropAlert`); added to `KNOWN_TYPES` (distinct code). General future-collision concern rejected: a collision needs a new upstream type whose `String.hashCode` equals an existing one, and even then only that pair shares (stock behaviour for that pair).
  - `[low]` `[reject]` (blind-hunter 8) No assertion that content/full-screen intents are unchanged — the hook line touches only the delete intent's request code; no edit path reaches the other intents.
  - `[low]` `[reject]` (blind-hunter 9) No full-suite result recorded in the plan — plan-process finding naming no code defect; the full suite result is recorded in Auto Run Result.
  - `[low]` `[reject]` (blind-hunter 10) `lenses_ran` set but triage log empty — plan-process finding naming no code defect; the log was written after the lenses reported (this entry).
  - `[low]` `[patch]` (blind-hunter 11) Owner guide and phone check not updated — phone checklist section C gains a bullet: swiping another alert during a falling fast episode must leave falling fast repeating and ramping. The guide part is deferred (see verification-gap other finding).
  - `[false]` `[reject]` (blind-hunter 12) Task says "covers += E02-REQ-13" though the diff adds the whole entry — entry 6 already existed (uncommitted, written by the dispatcher before this run; `dirty-tree-at-start`); this run changed only `covers` and, after review, one phrase of `description`. No story file is normal for an entry (`story_file: null`).
  - `[low]` `[reject]` (blind-hunter 13) E02-REQ-13 listed after 12 and before 11 — follows the epic's existing layout (E02-REQ-12 already sits before 11, which keeps the owner check last); renumbering would break trace references.
  - `[low]` `[patch]` (edge-case 1) Notifications posted before a switch is turned on keep the shared code-0 PendingIntent with frozen newest-pre-switch extras — confirmed; behaves as stock for those notifications until each is re-posted. Rare (owner toggles the switch while alerts are on screen). Fix that would change behaviour (cancel the shared PendingIntent) needs another hook; instead D14 now states this explicitly.
  - `[low]` `[defer]` (edge-case 2) Swiping any other alert still calls `AlertPlayer.stopAlert`, cutting off a falling fast sound that is playing at that moment — pre-existing and stock (upstream stops the player on every other-alert swipe, including during the stock one-shot falling fast sound); the next minute's replay still sounds because the ramp is no longer stopped. Deferred.
  - `[low]` `[patch]` (edge-case 3, claim) E02-REQ-13 holds only for notifications posted after the switch came on — same root cause as edge-case 1; D14 sentence added.
  - `[low]` `[patch]` (edge-case 4, claim) `KNOWN_TYPES` misses `"BlueReader Alarm"` — same as blind-hunter 7; added.
  - `[low]` `[defer]` (verification-gap other) `docs/fork/ALERTS-GUIDE.md:395,408` still describes one shared swipe action — real once this ships with a switch on; the dispatcher's instructions exclude editing ALERTS-GUIDE.md (owner/dispatcher updates it). Until then the guide tells the owner to keep the falling fast switch off, the safe direction. Deferred.
  - `[low]` `[patch]` (intent-alignment 1) Description gates on the falling fast switch, diff on either — same as blind-hunter 2; description corrected.
  - `[false]` `[reject]` (intent-alignment 2) E02-REQ-13's text was written by the change it judges — the requirement and its wording were specified by the dispatcher's instruction ("add an E02-REQ-13 for 'a swipe acts only on the swiped alert'"), not invented by the implementation.
  - `[low]` `[reject]` (intent-alignment 3) Tests call `onHandleIntent` with the held intent instead of `PendingIntent.send()` — under Robolectric `send()` delivers that same saved intent (the swipe would also land inside the 2 s guard); the real-Android rule that request code is part of a PendingIntent's identity is platform behaviour, now covered by the new phone-checklist bullet.
  - `[low]` `[reject]` (intent-alignment 4) "Keeps repeating" checked through stored state (replay due ≤ 61 s, episode kept), not a later replay — `OtherAlert` re-raises exactly when that record is due, and replay timing through the real code is pinned by existing tests (`SnoozeOnDismissAscendingTest`, `AscendingOtherAlertsTest`).
  - `[low]` `[reject]` (intent-alignment 5) Only two of four named types end to end — same reasoning as blind-hunter 3.
  - `[false]` `[reject]` (intent-alignment 6) Clear-all and reverse-direction fix go beyond the description — both are the same mechanism the intent asks for ("each alert's swipe must act only on that alert"), documented in D14; no defect.

## Design Notes

- Gate on the switches (`isEnabled`), not on `applies()`: a ramping alert re-posts every minute whenever the switch is on and re-raise fits, and per-type intents are correct in every case; the gate exists only for INV-1.
- Per-type code: `type.hashCode()`, with 0 mapped to 1 so a type can never fall back onto the shared stock code. Works for any type upstream adds; the test pins that the eight known types (incl. "BlueReader Alarm") get distinct non-zero codes.
- Switching a fork switch while notifications are shown: already-posted notifications keep the PendingIntent they were built with; the next post of each type uses the new code. No stale extras can cross types.
- "Clear all" with a switch on: each notification fires its own delete intent once with its own type (stock fires the shared one N times with the newest type). Each alert gets the handling stock gives it when swiped alone.

## Verification

**Commands:**
- `tools/fork/gradle.sh :app:testProdReleaseUnitTest --tests '*OtherAlertSwipeIntentTest' --tests '*SnoozeOnDismissAscendingTest' --tests '*AscendingOtherAlertsTest'` -- expected: all pass
- `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest` -- expected: BUILD SUCCESSFUL, 0 failures, count > 1410

**Manual checks (if no CLI):**
- `git diff -- app/src/main` shows only one-line `FORK:` hooks in upstream files.

## Auto Run Result

Status: built

**Summary:** With either fork "Ascending volume" switch on, every other-alert notification now gets its own swipe (delete) PendingIntent, so a swipe reaches the dismiss service with that notification's own alert type and raise time. Swiping a forecasted low, persistent high, rising fast or missed reading no longer stops the falling fast ramp; a missed reading swipe gets its stock snooze; a falling fast swipe no longer snoozes missed reading. With both switches off the request code is upstream's 0 (byte-for-byte stock). Notification ids were already one per type, and an app `cancel(id)` never fires a delete intent, so cancel/replace behaviour is unchanged; the glucose alert's own swipe intent (`AlertPlayer.snoozeIntent`, code 0, mutable) is a different PendingIntent key and is untouched; content and full-screen intents carry no extras and are unchanged.

**Files changed:**
- `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java` -- new `deleteRequestCode(type)`: 0 with both switches off, else `type.hashCode()` (0 or null → 1).
- `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/Notifications.java` -- one modified line (`OtherAlert`, `setDeleteIntent`), request code `0` → `AscendingOtherAlerts.deleteRequestCode(type)`, `// FORK: own swipe intent per alert type`.
- `app/src/test/java/com/eveningoutpost/dexdrip/services/OtherAlertSwipeIntentTest.java` (new, 6 tests) -- matrix rows 1-5 through real `Notifications` posts, the notification's own delete PendingIntent and the real dismiss service; distinct non-zero codes for the eight known types.
- `docs/fork/FORK-CHANGES.md` -- new hook row and test file.
- `docs/fork/DECISIONS.md` -- D14 outcome (incl. notifications already on screen), D9 shared-intent item fixed when a switch is on.
- `docs/fork/PHONE-TEST-CHECKLIST.md` -- section C bullet: swiping another alert leaves falling fast repeating.
- epic `epic-ascending-other-alerts.md` -- E02-REQ-13 and story 6 coverage row; `tickets.toml` entry 6 -- `covers` += E02-REQ-13, description "either fork Ascending volume switch".

**Review findings:** 24 (high 0, medium 0, low 20, false 4). Patched (all low): FORK-CHANGES hook wording; ticket description gate wording; test `held` naming; `"BlueReader Alarm"` added to the type list; D14 note on notifications already on screen; phone checklist bullet. Deferred (low): `stopAlert` on any other-alert swipe cuts off a falling fast sound playing at that instant (pre-existing stock behaviour); ALERTS-GUIDE.md still describes the shared swipe (excluded from this run). Rejected: 4 false (row 4 `falling_alert` not needed by `DropAlert`; entry 6 pre-existed; E02-REQ-13 was specified by the dispatcher; clear-all/reverse fix are the intended mechanism) and low items with reasons in the Review Triage Log (untested types share the same line; clear-all is Android behaviour; no path to content/full-screen intents; plan-process items; REQ order; `send()` adds nothing under Robolectric; replay timing pinned elsewhere).

**Follow-up review recommendation:** false (first pass; 0 high and 0 medium entries patched; 6 low entries patched, docs/test wording only, no production code changed in the patch round).

**Verification:**
- Targeted: `tools/fork/gradle.sh :app:testProdReleaseUnitTest --tests '*OtherAlertSwipeIntentTest' --tests '*SnoozeOnDismissAscendingTest' --tests '*AscendingOtherAlertsTest'` -- passed (6, 5, 32).
- Full: `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest` -- BUILD SUCCESSFUL, 1416 tests, 0 failures, 0 errors, 0 skipped (was 1410), re-run after the mutation checks on restored sources.
- Mutation: hook → `0` kills the 3 swipe tests and the missed-switch-only test; gate removed kills the switches-off test (implementer and orchestrator both ran these).
- Matrix audit: every I/O row has a passing test (rows 1-5 → `missedReadingSwipeLeavesTheFallingFastRampAlone`, `forecastedLowSwipeLeavesTheFallingFastRampAlone`, `fallingFastSwipeStopsFallingFastAndNotMissedReading`, `missedReadingSwitchAloneGivesEachAlertItsOwnSwipeIntent`, `bothSwitchesOffKeepTheStockSharedSwipeIntent`).
- `tickets.py trace`: clean; 2.6 plan covers all its ids. `git diff 95c066ffb -- app/src/main`: only the fork class and the one `FORK:` line.

**Residual risks / deviations:**
- Workflow deviations by instruction of the dispatcher: the tree was dirty at start (entry 6 and D14 written by the dispatcher, uncommitted), so the step-01 clean-tree halt was not applied; Finalize's commit and clean-tree check were skipped (no commits, pushes or branches). Changes are left in the working tree for review.
- The swipe tests hand the service a copy of the held intent with its raise time moved back 10 s (past upstream's 2 s guard) instead of advancing a clock; they assert the held intent's own type and raise time first. Real-Android PendingIntent identity (request code is part of the key) is platform behaviour, not unit-testable; the new phone-checklist bullet covers it.
- Notifications already on screen when a switch is turned on keep the shared swipe until re-posted (stock behaviour for them; D14).
- Not done here (dispatcher's): STATUS.md, README.md, MAINTENANCE.md, ALERTS-GUIDE.md; release; owner phone checklist (needed for this build, section C new bullet).
