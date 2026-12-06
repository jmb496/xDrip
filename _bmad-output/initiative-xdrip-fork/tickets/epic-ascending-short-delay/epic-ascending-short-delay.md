---
type: epic
title: "Ascending alerts can start sounding after one minute"
parent: initiative-xdrip-fork
covers: [CAP-5]
invariants: [INV-1, INV-2, INV-3, INV-4]
sources:
  - docs/fork/DECISIONS.md
companions:
  - docs/fork/PHONE-TEST-CHECKLIST.md
  - docs/fork/FORK-CHANGES.md
  - docs/fork/ALERTS-GUIDE.md
status: in-progress
refined: true
risk: high
---

# Ascending alerts can start sounding after one minute

## Description

With the Ascending volume profile and "Delay Ascending Volume" on, official xDrip vibrates for 3 minutes
before a Low or High alert makes any sound. With the delay off, sound starts at once. On 2026-12-06 the
owner tested the fork and asked for something in between: "changes at 1 minute intervals starting at 1
minute instead of 3 but otherwise the same" (DECISIONS D19). This epic adds that as a switch, off by
default.

## Outcome

The owner hears a Low or High alert one minute after it starts instead of three, and nothing changes
while the new switch is off.

## Invariants

- Binding: INV-1, INV-2, INV-3, INV-4 (see the initiative).

## Requirements

- **E05-REQ-01 — Short delay ramp:** WHILE both delay switches are on, an Ascending glucose alert shall play 0%, 33%, 67% at minutes 0, 1, 2, then 100%.
- **E05-REQ-02 — Off means stock:** WHILE "Delay only 1 minute" is off, every alert shall play at the volume upstream computes.
- **E05-REQ-03 — Needs the delay:** WHILE "Delay Ascending Volume" is off, the "Delay only 1 minute" switch shall change no alert's volume.
- **E05-REQ-04 — Never quieter:** The volume of every sounding with "Delay only 1 minute" on shall be at least the volume upstream computes for that sounding.
- **E05-REQ-05 — Ascend to medium:** WHILE "Ascend to medium" applies to an alert, its short-delay ramp shall stop at 70%.
- **E05-REQ-06 — Other profiles untouched:** WHILE the glucose volume profile is not Ascending, the "Delay only 1 minute" switch shall change no glucose alert's volume.
- **E05-REQ-07 — Other alerts follow:** WHILE a fork "Ascending volume" switch is on for missed reading or falling fast, that alert's ramp shall follow E05-REQ-01's steps.
- **E05-REQ-08 — Never silent:** IF "Vibrate on alert" is off for a ramping missed reading or falling fast alert, THEN its short-delay ramp shall start at 33%.
- **E05-REQ-09 — The switch:** The Ascending Volume settings screen shall show "Delay only 1 minute", off by default, greyed out while "Delay Ascending Volume" is off.
- **E05-REQ-10 — Owner check:** WHEN a build with this change is first installed, the owner shall run the phone checklist section for the 1-minute delay.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants |
| --- | --- | --- | --- |
| **1** | The switch, the ramp for glucose and other alerts, tests, docs, release, owner's phone check | E05-REQ-01 … E05-REQ-10 | INV-1, INV-2, INV-3, INV-4 |

## Done when

- The story's Verification tests pass in the full suite (INV-4).
- `FORK-CHANGES.md` lists every new hook, and the alerts guide and phone checklist describe the switch.
- The owner turns the switch on, triggers a low, hears sound at 1 minute, and says so.

## Boundaries

- Non-goal: sound earlier than 1 minute (the 30-second idea needs a new timer; assessed 2026-12-06, not chosen).
- Non-goal: changing the ramp when "Delay Ascending Volume" is off, or any other volume profile.
- Non-goal: changing when alerts repeat, snooze lengths, vibration, detection or notification text.
- Touch point: the fork ramp for missed reading and falling fast — reads the same switch; owner: epic-ascending-other-alerts.

## References

- parent — _bmad-output/initiative-xdrip-fork/initiative-xdrip-fork.md, section Capabilities
- decisions — docs/fork/DECISIONS.md, D19 (and D1, D17 for the other alerts)
- checklist — docs/fork/PHONE-TEST-CHECKLIST.md
- guide — docs/fork/ALERTS-GUIDE.md, sections on volume profiles and "Your settings"

## Notes

- Decision: 2026-12-06 Owner chose the 1-minute version over a 30-second one after Claude's assessment: "Please proceed with this recommendation." Steps are stock's 33%, 67%, 100%, two minutes earlier.
- Decision: 2026-12-06 Missed reading and falling fast follow the switch. Owner accepted this with the recommendation; it matches D1 ("work the same way") and D17 (falling fast keeps the glucose alerts' quiet start).
- Decision: 2026-12-06 One story. The owner's phone check is its last step (hitl), not a separate ticket: the change is one switch and one ramp.
- Decision: 2026-12-06 No epic PRD, UX or architecture run. The owner settled what it does; the screen change is one tick box whose wording is in the story; the code change is one hook beside the existing ones.
