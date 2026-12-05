---
id: 1
type: story
title: "Missed reading and falling fast alerts can ramp up"
parent: epic-ascending-other-alerts
covers: [E02-REQ-01, E02-REQ-02, E02-REQ-03, E02-REQ-04, E02-REQ-05, E02-REQ-06, E02-REQ-07, E02-REQ-08, E02-REQ-09, E02-REQ-10]
invariants: [INV-1, INV-2, INV-3, INV-4]
context:
  - CLAUDE.md
  - docs/fork/FORK-CHANGES.md
after: ["1.1"]
refined: true
hitl: false
risk: high
---

# Missed reading and falling fast alerts can ramp up

## Description

Adds an "Ascending volume" switch to the missed reading alert and the falling fast alert. With a switch
on, that alert follows the glucose alerts' ramp. With it off, nothing changes. Built and released as
`fork-2026.11.30` (commit 1a4fc2dbe).

## Requirements

- **E02-REQ-01 — Missed reading ramps:** WHEN the missed reading switch is on and re-raise is every 120 s or less, the alert shall follow the glucose ramp: vibrate minutes 0–2, 33% at 3, 67% at 4, full from 5.
- **E02-REQ-02 — No-delay ramp:** WHEN "Delay Ascending Volume" is off, the ramp shall play 33%, 50%, 67%, 83% and full volume from minute 4.
- **E02-REQ-03 — Ascend to medium:** WHEN "Ascend to medium" is on and the glucose profile is Ascending, the ramp shall stop at 70%.
- **E02-REQ-04 — Falling fast ramps:** WHEN the falling fast switch is on and a fast drop is detected, the alert shall sound every 60 s on the same ramp.
- **E02-REQ-05 — Drop ends:** WHEN the drop is no longer detected, falling fast repeats shall stop, keeping the ramp position for a new drop within 30 minutes.
- **E02-REQ-06 — Dismiss falling fast:** WHEN the owner swipes away the falling fast alert, the alert shall stay quiet until the drop ends.
- **E02-REQ-07 — Dismiss missed reading:** WHEN the owner swipes away the missed reading alert, the stock snooze shall apply, with the next episode starting quiet.
- **E02-REQ-08 — Stock fallback:** IF re-raise is off or slower than 120 s, THEN the missed reading alert shall play at stock volume and timing.
- **E02-REQ-09 — Late wake-ups:** IF Android delays a repeat, THEN the next sounding shall use the volume for the time elapsed (falling fast: gaps under 30 minutes).
- **E02-REQ-10 — Glucose alarm priority:** WHILE a higher-priority alarm sound is playing or loading, a falling fast repeat shall make no sound.
- **E02-REQ-12 — Never silent:** IF "Vibrate on alert" is off, THEN the ramp shall start at its first audible step.

## Invariants & Boundaries

- Binding invariants: `INV-1` (switch off means stock), `INV-2` (never quieter or later), `INV-3` (one-line hooks), `INV-4` (full suite passes)
- Must not change: detection, thresholds, snooze lengths, notification text or channels; the glucose alerts' path.

## Verification

Unit tests: `AscendingOtherAlertsTest` (A) and `SnoozeOnDismissAscendingTest` (S), in `app/src/test/java/com/eveningoutpost/dexdrip/`.

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E02-REQ-01 | Missed switch on, re-raise 60 s, delay on | 0 → 0 → 0 → 33% → 67% → 100% | A `rampWithDelayVibratesTwoMinutesThenReachesFullVolumeAtFive`, `missedReadingRampsFromVibrateOnlyToFullVolume`, `replayOneMinuteAfterStartCountsAsMinuteOne` |
| E02-REQ-02 | Delay off | 33%, 50%, 67%, 83%, 100% | A `rampWithoutDelayStartsAtAThirdAndReachesFullVolumeAtFour`, `missedReadingFollowsTheNoDelaySetting` |
| E02-REQ-03 | Ascend to medium on | capped at 70% | A `rampStopsAtMediumWhenAscendToMediumIsOn` |
| E02-REQ-01..03 | Upstream changes the glucose formula | test fails, forcing a re-check | A `glucoseAlertFormulaUpstreamIsUnchanged` (canary) |
| E02-REQ-04 | Falling switch on / off | repeat every 60 s only when on | A `fallingFastRepeatsEveryMinuteOnlyWhenSwitchedOn` |
| E02-REQ-05 | Drop clears, then returns | repeats stop; ramp continues | A `fallingFastStopsRepeatingWhenDropEnds` |
| E02-REQ-06 | Swipe falling fast | no more repeats until drop ends | A `dismissedFallingFastStopsRepeatingUntilTheDropEnds`; S `swipeStopsReplaysAndRestartsTheRamp` |
| E02-REQ-07 | Episode ended or 30 min idle | next sounding starts quiet | A `endedEpisodeStartsQuietAgain`, `staleEpisodeStartsQuietAgain` |
| E02-REQ-08 | Re-raise off / 121 s / short snooze without re-raise | stock volume | A `missedReadingWithoutReraiseKeepsStockVolume`, `missedReadingWithSlowReraiseKeepsStockVolume`, `missedReadingWithShortSnoozeButNoReraiseKeepsStockVolume` |
| E02-REQ-09 | 9-minute gap between soundings | louder, not quieter | A `slowDelayedRepeatsStillGetLouder`, `overdueReplayDoesNotSpin` |
| E02-REQ-10 | Glucose alarm active | falling fast vibrates only | A `fallingFastNeverInterruptsAGlucoseAlarm` |
| INV-1 | Both switches off | identical to stock | A `switchedOffChangesNothing`, `otherAlertTypesAreNeverTouched`; S `swipeWithSwitchOffKeepsStockBehaviour` |
| INV-2 | Alert stream muted; all alerts snoozed | stays silent; no extra wake-ups | A `mutedStreamStaysMuted`, `noReplayTimerWhileAllAlertsAreSnoozed` |
| INV-4 | Full suite | 1387 tests, 0 failures | `tools/fork/build-release.sh` log 2026-12-05 |

Verify: owner phone checklist sections A, B and D (story 2).

## References

- parent — _bmad-output/initiative-xdrip-fork/tickets/epic-ascending-other-alerts/epic-ascending-other-alerts.md, section Requirements
- code — app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java
- hooks — docs/fork/FORK-CHANGES.md

## Notes

- Decision: 2026-12-05 Built before this ticket tree existed; the plan beside this file was the original BMAD plan (`_bmad-output/plans/01-ascending-other-alerts.md`), moved here.
