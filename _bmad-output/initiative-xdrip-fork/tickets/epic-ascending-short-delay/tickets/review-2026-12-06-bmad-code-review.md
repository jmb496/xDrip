# Triage: BMAD review of story 5.1 ("Delay only 1 minute"), 2026-12-06

Diff: working tree against baseline `f50202b92901a2fed79c46e58989bf20bc0d0247` (17 files, +1137 −35).
Lenses: `quick` (bmad-build-auto step 4), then bmad-code-review's `blind-hunter`, `edge-case-hunter`,
`verification-gap`, `intent-alignment`. All five ran from a fresh context. failed_layers: none.

Headline: no lens found a case where the Low/High alarm itself is quieter or later than official xDrip.
One real interaction with lower-ranked alerts was found (F1) and the docs overstated "never quieter".

## Raw findings

| Id | Source | Finding | Location | Verdict and evidence | Route |
|---|---|---|---|---|---|
| R1 | quick | With the switch on, the glucose alarm sounds, and so holds upstream's audio priority lock, at minutes 1-2. A lower-ranked alert in that moment yields two minutes sooner: a ramping falling fast replay is muted (D8); upstream's `playFile` blocks other lower-ranked sounds. Docs say "never quieter" without limit; no test | `AlertPlayer.java:648`, `AscendingOtherAlerts.java` `higherPrioritySoundIsActive` | **medium**. Verified: `playFile` sets `activeTag` only when volume > 0 (line 356), so minute 1-2 soundings now take the lock; `Notifications.java:337-338` runs the glucose check before the drop check in one pass. Same rule as at minutes 3+ today and from minute 0 with the delay off | patch (docs, test, decision recorded; owner told) |
| R2 | quick | Built-in "55" low alert under Vibrate only is raised by the switch (REQ-06, guide row) | `AlertPlayer.java:600-604` | **low**. Verified: upstream promotes that uuid to Ascending and keeps the real minute. Louder, sooner. Alert exists only in old or imported databases (`IdempotentMigrations.java:78` commented out) | patch (test, docs) |
| R3 | quick | FORK-CHANGES: new section splits the old feature's section; golden-row sentence stale | `docs/fork/FORK-CHANGES.md` | **low**. Verified in the diff | patch |
| R4 | quick | "Both stay true for the first minute" is wrong for upstream's "by 3 minutes" summary; guide header lists too few sections | `DECISIONS.md` D19, `FORK-CHANGES.md`, `ALERTS-GUIDE.md` intro | **low**. Verified against `strings.xml:1613` | patch |
| R5 | quick | Checklist E time understated; intro still "about 15 minutes" | `PHONE-TEST-CHECKLIST.md` | **low** | patch |
| R6 | quick | Story Verification table, STATUS.md, MAINTENANCE log, flake note not in the diff | tree, docs | **low**. Real; these are the workflow's later steps (validate, finalize) | patch (orchestrator) |
| R7 | quick | Reviewer could not confirm INV-4 by inspection | — | **false**. Not a defect: `~/xdrip-logs/story5.1-full-2.log` ends BUILD SUCCESSFUL; the full suite runs again after the fixes, before commit | rejected |
| R8 | blind-hunter | Same as R2 | same | **low** | patch (with R2) |
| R9 | blind-hunter | No test covers where the minute comes from (`startAlert` → `ClockTick` → `getAndUpdateAlertingMinutes`) or the restart after a snooze; rounding could play 33% after 30 s | `AlertPlayer.java:175-193, 300-328`, `ActiveBgAlert.java:174-182` | **medium** for the test gap. The 30-second sub-claim is false: `ClockTick` plays only after `next_alert_at` (start + 60 s) | patch (tests) |
| R10 | blind-hunter | Wear module has its own ramp and ignores the switch; nothing says so | `wear/.../AlertPlayer.java:505-507` | **low**. Verified. Deliberate (plan: no edit to the wear module) | patch (docs) |
| R11 | blind-hunter | The hook logs nothing | `AscendingShortDelay.java` | **low**. A phone report "the switch did nothing" could not be diagnosed | patch |
| R12 | blind-hunter | Same as R3, plus fork-only-files rows miss the D19 tests | `FORK-CHANGES.md` | **low** | patch (with R3) |
| R13 | blind-hunter | Same as R4 | D19, FORK-CHANGES | **low** | patch (with R4) |
| R14 | blind-hunter | MAINTENANCE Task 1 step 5 does not name the new canary; no Log entry; STATUS.md unchanged | `docs/fork/MAINTENANCE.md`, `STATUS.md` | **low**. Real: a sync that trips the canary needs the instruction | patch (orchestrator) |
| R15 | blind-hunter | Checklist E tests a high alert; ticket says a low | checklist, story, epic | **low**. Same `VibrateNotifyMakeNoise` path; texts aligned | patch |
| R16 | blind-hunter | Checklist E: made-up alert never fires when the reading is already at or above the owner's high | checklist E | **medium**. Verified: `get_highest_active_alert_helper` orders highs by threshold descending, so the owner's 175 alert wins | patch |
| R17 | blind-hunter | Older checklist sections stale (intro time, section D, A4) | checklist | **low** | patch |
| R18 | blind-hunter | Plan: `review: quick`, `lenses_ran: []`, empty triage log, Verification table task open | plan | **false** as a defect: the review was in progress when the diff was taken; closed by this run (`lenses_ran`, triage log, thorough review recorded) | rejected |
| R19 | blind-hunter | Upstream `BlueReaderTest` flake not explained or recorded | plan, `deferred-work.md` | **low**. Looked at: the test sends 25 packets in a tight loop and failed on the second ("expected 95 but was 100"), i.e. one packet was not processed; passes in every other run. Recorded in `deferred-work.md` | defer |
| R20 | blind-hunter | Guide intro: commit for line references, sections list | `ALERTS-GUIDE.md` | **low** | patch (with R4) |
| R21 | blind-hunter | Guide does not say other-alert ramps follow the switch under any glucose profile; no test of it | guide, `AscendingOtherAlertsTest` | **low** | patch |
| R22 | blind-hunter | `rampVolume` hides a preference read; `enabled()` read up to three times; key literal repeated | `AscendingOtherAlerts.java:153-173` | **low**. Same root as R24 | patch |
| R23 | blind-hunter | Test harness duplicated; player singleton left holding a media player | `AscendingShortDelayPlayerTest` | **low**. Stopping the player is a direct fix; the duplication is not worth a refactor (the older class has the same shape) | patch (stop only) |
| R24 | edge-case-hunter | Settings changed between `firstAudibleMinute()` and `rampVolume`'s re-read: vibration-off floor computes 0, one silent sounding | `AscendingOtherAlerts.java:153-155` | **low**. Real in principle (two reads); needs a settings change within the same millisecond | patch (read once) |
| R25 | edge-case-hunter (claim) | Report says 8 tests added to `AscendingOtherAlertsTest`; the diff adds 7 | plan notes | **low** | patch (notes) |
| R26 | verification-gap (other) | Same as R2 | same | **low** | patch (with R2) |
| R27 | intent-alignment | Timing surface untested; late replay skips steps (louder, sooner) | as R9 | **medium** (with R9) | patch (tests, doc line) |
| R28 | intent-alignment | "Vibrates at once" not asserted for low/high | tests | **low** | patch (if the vibrator shadow can show it) |
| R29 | intent-alignment | Low versus high in the phone check | checklist | **low** (with R15) | patch |
| R30 | intent-alignment | REQ-04 for other alerts is tested against switch-off, not against upstream | `AscendingOtherAlertsTest` | **false** as a defect: the fork ramp's quiet start is the owner's earlier choice (D1, D17); this change can only raise it. Reading recorded in the epic Notes | rejected |
| R31 | intent-alignment | Same as R2 | same | **low** | patch (with R2) |
| R32 | intent-alignment | "Greyed out" checked on the XML, not a rendered screen | `AscendingShortDelayTest` | **low**. Android applies `android:dependency` itself; the owner sees it in checklist E | rejected |
| R33 | intent-alignment | Real loudness depends on the phone's volume steps | — | **false**: upstream's unchanged volume code; checked on the phone | rejected |
| R34 | intent-alignment | Upstream texts still mention the old timing | docs | **false**: documented on purpose; wording fixed under R4 | rejected |
| R35 | intent-alignment | XML hook is a seven-line block, not one line | `pref_notifications.xml` | **false**: the accepted form of the existing fork checkbox in that file, listed in FORK-CHANGES | rejected |

verification-gap reported **no gap** in E05-REQ-01 … REQ-09: for each it named the smallest regression and
found an assertion that fails on it.

## Deduplicated

| Id | Verdict | Route | Finding | Members |
|---|---|---|---|---|
| F1 | medium | patch | Lower-ranked alerts yield to the glucose alarm from minute 1 instead of 3; docs overstated "never quieter"; untested | R1 |
| F2 | medium | patch | No test of the real minute source or of the restart after a snooze | R9, R27 |
| F3 | medium | patch | Checklist E's made-up alert cannot fire at or above the owner's high | R16 |
| F4 | low | patch | "55" low alert under Vibrate only is raised; untested, docs say otherwise | R2, R8, R26, R31 |
| F5 | low | patch | "Short delay in force" read several times per sounding | R22, R24 |
| F6 | low | patch | Hook leaves no log | R11 |
| F7 | low | patch | FORK-CHANGES section order and rows | R3, R12 |
| F8 | low | patch | Wrong or incomplete statements in D19, FORK-CHANGES, guide intro | R4, R13, R20 |
| F9 | low | patch | Wear module not mentioned | R10 |
| F10 | low | patch | Guide: other-alert ramps under any profile; late wake-ups | R21 |
| F11 | low | patch | Checklist: times, low vs high, stale sections D and A4 | R5, R15, R17, R29 |
| F12 | low | patch | Vibration at minute 0 not asserted for low/high | R28 |
| F13 | low | patch | Test class leaves a media player in the shared player | R23 |
| F14 | low | patch | Workflow documents and test count | R6, R14, R25 |
| F15 | low | defer | Upstream `BlueReaderTest` flaked once | R19 |

## F1 in plain words (recorded in DECISIONS D19)

Official xDrip lets a more important alarm keep the speaker: while a low or high alarm is making sound, a
less important alert that goes off in the same moment waits. With "Delay only 1 minute" on, the low or high
alarm makes sound from minute 1, so that rule starts two minutes sooner. The only case where the owner
could notice: the fork's falling fast ramp is on and already loud when a low alarm starts. The phone then
goes from full volume to the low alarm's 33 % and 67 % at minutes 1 and 2 and is full again at minute 3.
With the switch off the same dip comes at minutes 3 and 4 and full volume returns at minute 5. Kept as
upstream's rule (D8); no link between the two alerts' volumes was added. The owner is told in the release
message and the guide.

---

# Follow-up pass (after the first round of fixes), 2026-12-06

Diff: the fixes alone (11 files, +432 −67) and the whole change against the baseline. Lenses: `quick`
(whole change, with the first pass's triage log) and `edge-case-hunter` (the fixes). failed_layers: none.
Full suite on the fixed tree before this pass: BUILD SUCCESSFUL, 1,484 tests, 0 failures
(`~/xdrip-logs/story5.1-full-3.log`).

## Raw findings

| Id | Source | Finding | Location | Verdict and evidence | Route |
|---|---|---|---|---|---|
| S1 | quick | The fork's missed reading ramp outranks a low/high alarm (95 against 90). An audible but quiet ramp step (33 %, 67 %) that sounds while the low alarm's tone is playing stops that tone and plays the quieter one. With the switch on those steps come at minutes 1-2 instead of 3-4. Docs describe only the other direction; no test | `AscendingOtherAlerts.java` `adjustVolume`, `AlertPlayer.java:341-348, 827-828` | **medium**. Verified: `playFile` Case 2 stops the active player for an equal or higher rank. Official xDrip plays missed reading at normal volume there, so the quiet step is the fork ramp's doing; present at minutes 3-4 since story 2.1, moved earlier by this change. Both alerts repeat every 60 s, so an overlap can repeat | patch (code: a quiet ramp step uses official xDrip's volume while another alert's sound is active; tests; D19) |
| S2 | quick | Checklist E: the made-up high alert does not start while a snooze of the owner's real high alert is running, even in range; repeats can pause when a new reading is falling | `PHONE-TEST-CHECKLIST.md` E, `Notifications.java:256-257, 277-285` | **medium** for the checklist (the owner would wait for nothing). Same class as F3 | patch |
| S3 | quick | The debug line reaches xDrip's event log only with the tag in "Extra tags for logging"; it reports the value before upstream's 70 % cap | `AscendingShortDelay.java:56`, `UserError.java:346-351` | **low**. Verified | patch (wording, how to see it) |
| S4 | quick | Full-suite evidence in the plan is for the tree before the fixes; mutation check predates the refactor; stale plan sentences | plan | **low**. Full suite was re-run on the fixed tree (above) and runs again after this round; mutation check repeated; notes appended | patch |
| S5 | quick | STATUS.md and the MAINTENANCE Log still not in the diff; 2.2 row lists sections A-D only | docs | **low**. Written at finalize, in the same commit | patch (orchestrator) |
| S6 | edge-case-hunter | Log says "raised to 1.0" where upstream then plays 0.7 | `AscendingShortDelay.java:54-57` | **low** (with S3) | patch |
| S7 | edge-case-hunter | Log is written even when upstream then plays nothing (phone call, ringer silent) | same | **low** (with S3) | patch |
| S8 | edge-case-hunter | A once-only lower-ranked alert that fires while the minute-1/2 low sound is still loading takes over the sound, and no vibration happens | `AlertPlayer.java:336-348`, `JoH.java:1665-1668` | **medium**. Verified: Case 1 needs `isPlaying()`; the sound loads with `prepareAsync`. Not rare for official falling fast: it is checked in the same pass right after the glucose alert (`Notifications.java:337-338`), so the low tone is always still loading. Outcome: falling fast's sound at its normal volume, as official xDrip would play it; the low alarm's 33 % tone is not heard that minute; no vibration for that one sounding. Upstream's rule, the same from minute 3 today. Part of F1's decision | patch (test pinning this case, D19 detail) |
| S9 | edge-case-hunter | A higher-ranked official alert (persistent high, missed reading) that sounds during the minute-1/2 low sound takes the alarm volume as the low alarm set it (33 %, 67 %, raised to its own minimum) | `AlertPlayer.java:793-799` | **low**. Verified. Upstream's rule, the same at minutes 3-4 today. Part of F1's decision | patch (docs) |
| S10 | edge-case-hunter | Checklist A4: with "Vibrate on alert" off, Test alert does nothing | `PHONE-TEST-CHECKLIST.md`, `AlertPlayer.java:678` | **low** | patch |
| S11 | edge-case-hunter | Guide: "they never look at the profile" is wrong: the 70 % cap depends on it | `ALERTS-GUIDE.md` section 6 | **low** | patch |
| S12 | edge-case-hunter | Class comment still says "an alert is never quieter" without limit | `AscendingShortDelay.java:15-16` | **low** | patch |
| S13 | edge-case-hunter (claim) | "Waits" is the wrong word: upstream drops a lower-ranked sound and vibration with no retry, so a once-only alert is not heard | D19, guide | **medium** as wording the owner relies on. Verified | patch (docs say "skipped", and what that means for a once-only alert) |
| S14 | edge-case-hunter (claim) | "Can be checked from the logs" needs the extra log tag | D19 | **low** (with S3) | patch |

## Deduplicated

| Id | Verdict | Route | Finding | Members |
|---|---|---|---|---|
| G1 | medium | patch | A quiet missed reading ramp step can replace a louder low/high alarm tone | S1 |
| G2 | medium | patch | Docs said lower-ranked alerts "wait"; they are skipped, and two more upstream overlap effects now start at minute 1 | S8, S9, S13 |
| G3 | medium | patch | Checklist E: two more reasons the made-up alert stays quiet | S2 |
| G4 | low | patch | Debug line: wording and how to see it | S3, S6, S7, S14 |
| G5 | low | patch | Checklist A4, guide profile sentence, class comment | S10, S11, S12 |
| G6 | low | patch | Plan evidence and workflow documents | S4, S5 |

## G1 in plain words (recorded in DECISIONS D19)

Official xDrip ranks "missed reading" above a low alarm. If both sound in the same moment, missed reading
takes the speaker. With the fork's ramp on, missed reading could do that at one of its quiet steps and so
replace a loud low alarm with a quiet tone. Now, when a ramp step would sound while another alert's sound
is playing, it plays at official xDrip's normal volume instead. It can only be louder than before.

---

# Third pass (after the second round of fixes), 2026-12-06

Diff: the second round alone (11 files, +304 −47). Lens: `edge-case-hunter`, asked to walk every path
through the new quiet-step rule and the sound lock. failed_layers: none. Full suite on that tree:
BUILD SUCCESSFUL, 1,490 tests, 0 failures (`~/xdrip-logs/story5.1-full-4.log`).

| Id | Finding | Location | Verdict and evidence | Route |
|---|---|---|---|---|
| T1 | A soundless notification of a third alert clears the sound lock while an earlier alarm's tone still plays; the quiet-step rule then does not fire | `AscendingOtherAlerts.java:161-167`, `AlertPlayer.java:806, 810` | **low**. Verified. Upstream clears the lock there. Needs three alerts in the same few seconds. The step then plays as it did before this change, so nothing got worse | defer (`deferred-work.md`; known gap in D19) |
| T2 | Test cannot tell falling fast's 0.4 from the low tone's 1/3: both are step 2 of Robolectric's 7 | `AscendingShortDelayPlayerTest.java:381-396` | **low**. Verified | patch (test) |
| T3 | Claim "the low tone is always still loading when same-pass falling fast runs" is not certain: the prepared callback runs on the main thread and can come first; then falling fast is dropped for that drop | `AlertPlayer.java:446-451`, `Notifications.java:337-338` | **medium** as a statement the owner relies on. Both outcomes are possible; both exist from minute 3 today | patch (docs state both outcomes; owner told) |
| T4 | Guide: quiet-step rule "plays at your alarm volume"; it is the volume the sounding alarm has set, raised to the alert's minimum | `ALERTS-GUIDE.md:415` | **low** | patch (docs) |
| T5 | Docs say the rule raises "33 % or 67 %"; it raises any audible step below official xDrip's volume, also the 70 % "Ascend to medium" limit | D19, guide | **low**. Louder; as official xDrip in that moment | patch (docs) |
| T6 | "A quiet tone never takes the place of a louder alarm" holds for one order only; a quiet missed reading tone already playing still blocks a later lower-ranked alert | guide, D19 | **low**. Official xDrip's rule for missed reading; the ramp's quiet start is the owner's choice (D1) | patch (docs) |
| T7 | "With no other sound active the ramp is as before": the lock can be held with nothing audible; the step is then raised with nothing to replace | D19 | **low**. Louder only | patch (wording: "holds the sound lock") |

No finding in this pass shows the low/high alarm, or a ramp, quieter than before this change.
