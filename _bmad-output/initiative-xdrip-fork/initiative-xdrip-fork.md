---
type: initiative
title: "A parent's xDrip follower alarms the way they want, safely kept up to date"
okrs: []
sources:
  - CLAUDE.md
  - docs/fork/DECISIONS.md
companions:
  - docs/fork/STATUS.md
  - docs/fork/MAINTENANCE.md
  - docs/fork/FORK-CHANGES.md
  - docs/fork/PHONE-TEST-CHECKLIST.md
status: in-progress
risk: high
---

# A parent's xDrip follower alarms the way they want, safely kept up to date

## Description

A personal fork of NightscoutFoundation/xDrip, used on the owner's phone to follow their daughter's
Dexcom readings through Dexcom Share. The fork adds small alarm changes the owner asked for and stays in
step with upstream releases. Claude builds, tests, merges and documents; the owner answers questions
about how alarms should sound or behave and runs the phone checklist. The owner does not review code.

## Outcome

The owner gets the alarm behaviour they asked for, on a build that is never less reliable than official
xDrip, and every upstream fix within about a week of its release.

## Capabilities

| ID | Capability / Workstream | Owning Children | OKRs Moved |
| --- | --- | --- | --- |
| CAP-1 | Fork operations: build, test, sign, release, sync with upstream, track status | epic-fork-operations | |
| CAP-2 | Missed reading and falling fast alerts can ramp up in volume like the glucose alerts | epic-ascending-other-alerts | |
| CAP-3 | The notification shows time since the last reading again (upstream discussion #4880) | epic-notification-time-since | |
| CAP-4 | The owner understands how xDrip's alerts, snoozes and alert settings work | epic-alerts-guide | |
| CAP-5 | Ascending alerts can start their sound after 1 minute instead of 3 | epic-ascending-short-delay | |

## Invariants

These are the safety rules in `CLAUDE.md`, repeated here so every ticket can bind them.

- **INV-1 — Switch off means stock:** With every fork switch off (the default for each), the app shall behave like upstream.
- **INV-2 — Never quieter or later:** IF a fork feature cannot work as designed, THEN the alarm shall fall back to stock behaviour, never to silence.
- **INV-3 — Upstream files nearly untouched:** Changes to upstream files shall be one-line `FORK:` hooks listed in `docs/fork/FORK-CHANGES.md`.
- **INV-4 — Full suite passes:** The full upstream unit-test suite shall pass before any commit to `master` and before any release.
- **INV-5 — Clean tagged builds:** Claude shall ship only builds compiled and tested from a clean tree at a tagged commit.
- **INV-6 — Key safety:** The signing key in `~/.xdrip-signing/` shall never be committed, printed or moved.

## Done when

This initiative is ongoing while the owner uses the fork. Each epic has its own end checks.

## Boundaries

- Non-goal: features beyond what the owner asks for. New ideas go to the owner as a question first.
- Non-goal: changing detection, thresholds, snooze lengths or notification text of existing alerts unless the owner asks.

## References

- rules — CLAUDE.md, section Safety rules
- decisions — docs/fork/DECISIONS.md
- status — docs/fork/STATUS.md (plain-language board for the owner)

## Notes

- Decision: 2026-12-05 Tickets created after the first release, so the work done on day one is recorded as done entries with short plans. From now on every change starts as a ticket here.
- Decision: 2026-12-06 CAP-5 added at the owner's request (DECISIONS D19): the first fork change to the Low/High alarm volume, so it is its own epic and epic 2's boundary stays as written.
