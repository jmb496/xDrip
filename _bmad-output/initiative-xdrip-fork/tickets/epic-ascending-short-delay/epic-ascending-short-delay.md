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
- The owner turns the switch on, triggers a low or high alert, hears sound at 1 minute, and says so.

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
- Decision: 2026-12-06 (BMAD review F1) E05-REQ-04 is about each alert's own volume. While a low or high alarm is making sound, a lower-ranked alert in the same moment waits, as in official xDrip (D8); with the switch on that starts at minute 1 instead of 3. Kept as upstream's rule, written into D19 and the guide, and the owner is told with the release.
- Decision: 2026-12-06 (BMAD review F4) E05-REQ-06 reads "the profile upstream applies to that alert". Upstream itself treats the built-in "55" low alert (old installs only) as Ascending under Vibrate only, so the switch raises it too: louder and sooner, pinned by a test.
- Decision: 2026-12-06 (BMAD review F11) The owner's phone check may use a low or a high alert: both run the same code. The checklist uses a made-up high alert because it cannot be confused with a real low.
- Decision: 2026-12-06 (BMAD follow-up review G1) A quiet ramp step never replaces another alert's sound: when the missed reading or falling fast ramp sounds while another alert's sound is active, it plays at official xDrip's normal volume. Possible since the ramp was added (story 2.1) at ramp minutes 3-4; this switch would have moved it to minutes 1-2. Fixed in this story; louder only.
- Decision: 2026-12-06 (BMAD follow-up review G2) In the owner's setup (official falling fast, once per drop), a falling fast alert in the same check as the low alarm's minute 1 or 2 plays its sound as official xDrip would, but that one sounding has no vibration and the low alarm's quiet tone is not heard that minute. Upstream's rule, the same from minute 3 today. Kept; the owner is told with the release and decides whether to turn the switch on.
