---
type: epic
title: "The owner understands how xDrip's alerts and snoozes work"
parent: initiative-xdrip-fork
covers: [CAP-4]
invariants: []
sources:
  - docs/fork/DECISIONS.md
refined: true
risk: low
---

# The owner understands how xDrip's alerts and snoozes work

## Description

The owner said on 2026-12-05: "I thought I understood how the notifications worked, but the wording here
makes me think I don't. There are a lot of settings in the app that I don't understand, such as starting
alerts snoozed, which makes no sense to me. Perhaps I need a more comprehensive understanding." The
owner can only answer the open alarm questions (Q1, Q2) and judge the phone checklist well if they know
how the alerts behave today. This epic writes that explanation, from the code, in plain language.

## Outcome

The owner can predict what their phone will do for each alert, and why, before they change a setting.

## Requirements

- **E04-REQ-01 — Every alert covered:** The guide shall explain each alert the owner relies on: low, high, urgent and persistent high, missed reading, falling and rising fast, and the other alerts.
- **E04-REQ-02 — Snooze and re-raise:** The guide shall explain snoozing, swiping, re-raise, "start snoozed" and the default and pre-snooze settings, with a timeline example.
- **E04-REQ-03 — Volume and override:** The guide shall explain volume profiles, Ascending, "Delay Ascending Volume", "ascend to medium", override silent mode and alert priority.
- **E04-REQ-04 — From the code:** Every statement in the guide shall come from the fork's code at the time of writing, not from memory or forums.
- **E04-REQ-05 — Fork notes:** The guide shall mark where the fork behaves differently and link the decision.
- **E04-REQ-06 — Owner's own setup:** WHEN the owner shares their settings export, the guide shall add what their current settings do.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants |
| --- | --- | --- | --- |
| **1** | Plain-language alerts guide, checked against the code | E04-REQ-01 … E04-REQ-05 | |
| **2** | What the owner's own settings do | E04-REQ-06 | |

## Done when

- The owner reads the guide and says they understand their alerts, or asks follow-up questions that are answered in it.

## Boundaries

- Non-goal: changing any alert behaviour. Ideas that come up become new tickets, as questions to the owner first.

## Notes

- 2026-12-06 — Decision: owner read `ALERTS-GUIDE.md` on their phone and said "I read through it. Makes sense."
  Story 4.1 accepted as done.
- 2026-12-06 — Decision: owner shared their settings export (from official xDrip). Story 4.2 unblocked and
  built: `ALERTS-GUIDE.md` section 8. Export kept out of the repo (D18). BMAD review (quick + code fact-check):
  13 findings, all fixed, 4 of them places where the first draft could have made the owner expect an alarm
  that won't sound. Done when the owner says section 8 matches their phone.

## References

- parent — _bmad-output/initiative-xdrip-fork/initiative-xdrip-fork.md, section Capabilities
