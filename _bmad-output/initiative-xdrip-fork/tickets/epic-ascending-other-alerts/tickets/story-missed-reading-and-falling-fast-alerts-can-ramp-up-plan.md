---
title: 'Ascending volume for the missed reading and falling fast alerts'
type: feature
ticket: '1'
created: '2026-12-05'
status: built
baseline_revision: 'bc85cfc418577877addbec96b38029ccf442d050'
route: full
route_source: pinned
risk: medium
review: thorough
review_source: pinned
lenses_ran: [independent-diff-review]
review_loop_iteration: 0
followup_review_recommended: false
context:
  - CLAUDE.md
  - docs/fork/DECISIONS.md
  - docs/fork/FORK-CHANGES.md
warnings: []
deferred: []
---

<intent-contract>

## Intent

**Traces:** E02-REQ-01, E02-REQ-02, E02-REQ-03, E02-REQ-04, E02-REQ-05, E02-REQ-06, E02-REQ-07, E02-REQ-08, E02-REQ-09, E02-REQ-10, INV-1, INV-2, INV-3, INV-4 (this plan predates the ticket tree: its local REQ-1..7 map to E02-REQ-01..07, its INV-2 to E02-REQ-08, its INV-3 to E02-REQ-09)

**Problem:** The glucose alerts can use an "Ascending" volume profile (vibrate, then louder each minute),
but the missed reading and falling fast alerts always play at the phone's volume (minimum 60% / 40%).
The owner wants them to ramp up the same way.

**Approach:** A fork-only class applies the glucose alerts' exact ramp to these two alerts, behind one
switch per alert (off by default). Upstream files get single-line hooks. A ramp needs repeats: missed
reading already repeats when "re-raise" is on. Falling fast is made to repeat every minute **only while
its switch is on**, until the drop ends or the user dismisses it.

## Boundaries & Constraints

**Always:** INV-1 switch off means byte-for-byte stock behaviour. INV-2 never quieter than stock when the
ramp cannot work (re-raise off or > 120 s means stock volume). INV-3 delayed wake-ups make the next sounding
louder, never quieter (time-based ramp). INV-4 Silent / Vibrate-only global profiles, in-call silencing,
ringer mode and override-silent behave as stock. INV-5 the full upstream unit suite passes.

**Never:** change detection, thresholds, snooze lengths, notification text or channels; touch the glucose
alerts' code path; add translations to upstream strings files.

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| REQ-1 | Missed reading ramps | switch on, re-raise 60 s, delay on | minutes 0–2 vibrate only, 33% at 3, 67% at 4, 100% from 5 | — |
| REQ-2 | No-delay ramp | delay off | 33%, 50%, 67%, 83%, 100% from minute 4 | — |
| REQ-3 | Ascend to medium | ascend-to-medium on | capped at 70% | — |
| REQ-4 | Falling fast ramps | switch on, drop detected | sounds every 60 s with the same ramp | — |
| REQ-5 | Drop ends | next reading not falling fast | repeats stop; a renewed drop within 30 min continues the ramp (D4) | — |
| REQ-6 | Dismiss falling fast | user swipes notification | quiet until the drop ends (stock one-shot behaviour) | — |
| REQ-7 | Dismiss missed reading | re-raise on | stock snooze; next sounding starts quiet | — |
| INV-2 | Missed reading, re-raise off or > 120 s | switch on | stock volume, stock timing | — |
| INV-1 | Switches off | any | identical to upstream | — |
| INV-3 | Doze delays a repeat | 9 min gap | next sounding at the elapsed-time volume (louder) | — |
| EDGE-1 | All alerts snoozed | alerts_disabled_until in future | no extra wake-ups | — |
| EDGE-2 | Stale episode | no sounding for 30 min | next sounding starts a new ramp | — |

</intent-contract>

## Code Map

- `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java`: new, all logic
- `utilitymodels/Notifications.java`: hooks in `OtherAlert`, `RiseDropAlert`, `calcuatleArmTime`
- `utilitymodels/AlertPlayer.java`: hook in `triggerSoundAndVibration`
- `services/MissedReadingService.java`, `services/SnoozeOnNotificationDismissService.java`: episode end hooks
- `MissedReadingActivity.java`, `res/layout/activity_missed_readings.xml`, `res/xml/pref_notifications.xml`,
  `res/values/strings_fork.xml`: switches
- `app/src/test/.../AscendingOtherAlertsTest.java`: tests; `defaults-golden.txt`: one new default

## Tasks

1. [x] AscendingOtherAlerts with ramp, episode tracking, applicability guard, falling replay timer
2. [x] Hooks in upstream files, each marked `FORK:` and listed in FORK-CHANGES.md
3. [x] Settings switches (missed reading screen, falling fast preference)
4. [x] Unit tests for REQ/INV rows above, plus canary on the upstream formula
5. [x] Full suite green; independent review of the diff; fixes (see DECISIONS.md D9)
6. [x] Signed release build (fork-2026.11.30); owner runs PHONE-TEST-CHECKLIST.md sections A, B, D (C during real use)

## Acceptance Criteria

- WHEN either switch is off THE app SHALL behave as upstream (INV-1), verified by unit tests on volume, re-raise and wake-up.
- WHEN the missed reading alert sounds with its switch on and re-raise ≤ 120 s THE volume SHALL follow REQ-1/2/3.
- WHEN re-raise is off or > 120 s THE missed reading alert SHALL play at stock volume (INV-2).
- WHEN falling fast is detected with its switch on THE alert SHALL re-raise every 60 s until the drop ends or it is dismissed (REQ-4/5/6).
- WHEN the full upstream unit suite runs THE result SHALL be zero failures (INV-5).
