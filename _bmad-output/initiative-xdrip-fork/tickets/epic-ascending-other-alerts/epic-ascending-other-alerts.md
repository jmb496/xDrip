---
type: epic
title: "Missed reading and falling fast alerts ramp up in volume"
parent: initiative-xdrip-fork
covers: [CAP-2]
invariants: [INV-1, INV-2, INV-3, INV-4]
sources:
  - docs/fork/DECISIONS.md
companions:
  - docs/fork/PHONE-TEST-CHECKLIST.md
  - docs/fork/FORK-CHANGES.md
status: in-progress
refined: true
risk: high
---

# Missed reading and falling fast alerts ramp up in volume

## Description

The glucose alerts can use an "Ascending" volume profile: vibrate first, then louder each minute. The
owner wants the missed reading and falling fast alerts to do the same ("work the same way"), without
changing anything else about those alerts (DECISIONS D1, D2).

## Outcome

The owner hears the missed reading and falling fast alerts start gently and grow to full volume, the
same as their glucose alerts, and nothing changes when the new switches are off.

## Invariants

- Binding: INV-1, INV-2, INV-3, INV-4 (see the initiative).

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
- **E02-REQ-13 — Each swipe acts on its own alert:** WHEN the owner swipes one other-alert notification while a fork switch is on, the dismiss service shall receive that notification's own alert type and raise time.
- **E02-REQ-11 — Owner check:** WHEN a build with these changes is first installed, the owner shall run the phone checklist sections A, B and D.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants |
| --- | --- | --- | --- |
| **1** | Both alerts ramp, with switches, tests and release | E02-REQ-01 … E02-REQ-10, E02-REQ-12 | INV-1, INV-2, INV-3, INV-4 |
| **2** | Owner phone checklist passes | E02-REQ-11 | INV-2 |
| **3** | BMAD multi-reviewer validation of the shipped change | E02-REQ-01 … E02-REQ-10 | INV-1, INV-2 |
| **4** | Falling fast follows the owner's delay choice | E02-REQ-02, E02-REQ-04 | INV-2 |
| **5** | BMAD review findings fixed and tested (D12) | E02-REQ-03, E02-REQ-09, E02-REQ-10, E02-REQ-12 | INV-1, INV-2, INV-3, INV-4 |
| **6** | Swiping one other alert never silences the falling fast ramp (D14) | E02-REQ-06, E02-REQ-07, E02-REQ-13 | INV-1, INV-2, INV-3, INV-4 |

## Done when

- All unit tests in story 1's Verification pass in the full suite (INV-4).
- The owner reports "checklist passed" for sections A, B and D.
- The owner has seen a real falling fast alert ramp up (checklist section C) or chooses to skip it.

## Boundaries

- Non-goal: changing detection, thresholds, snooze lengths, notification text or channels of either alert.
- Non-goal: changing the glucose alerts' code path or their volume profile setting.

## References

- parent — _bmad-output/initiative-xdrip-fork/initiative-xdrip-fork.md, section Capabilities
- decisions — docs/fork/DECISIONS.md, D1–D4, D8, D9
- checklist — docs/fork/PHONE-TEST-CHECKLIST.md

## Notes

- Decision: 2026-12-05 REQ-03, REQ-09, REQ-10 reworded and REQ-12 added after the BMAD review (DECISIONS D12, story 5).
- Open question: Should falling fast skip the 3-minute delay even when the glucose alerts use it? Owner. (DECISIONS.md Q2; story 4)
