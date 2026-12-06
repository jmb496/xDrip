---
type: epic
title: "The notification shows time since the last reading again"
parent: initiative-xdrip-fork
covers: [CAP-3]
invariants: [INV-3, INV-4]
sources:
  - docs/fork/MAINTENANCE.md
refined: true
risk: low
---

# The notification shows time since the last reading again

## Description

Recent xDrip builds stopped showing how long ago the last reading arrived in the ongoing notification
(upstream discussion https://github.com/NightscoutFoundation/xDrip/discussions/4880). Upstream has a
fix: remove `setWhen(0)` / `setShowWhen(false)` in `XdripNotification.java`. The fork should get it from
upstream, not write its own.

## Outcome

The owner can glance at the notification and see the age of the last reading again.

## Requirements

- **E03-REQ-01 — Picked up from upstream:** WHEN an upstream release containing the fix is synced, the fork release shall include it unchanged.
- **E03-REQ-02 — Fallback:** IF no synced upstream release contains the fix by 2027-01-05, THEN Claude shall cherry-pick the two-line change as a listed `FORK:` hook.
- **E03-REQ-03 — Upstream defects off the owner's path:** IF a sync review finds an upstream defect in code the owner's setup does not run, THEN Claude shall report it upstream once the owner agrees, and shall not patch the fork.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants |
| --- | --- | --- | --- |
| **1** | Fork release with upstream's fix | E03-REQ-01, E03-REQ-02 | INV-3, INV-4 |
| **2** | Report the companion-app reader bug upstream | E03-REQ-03 | INV-3 |

## Done when

- The owner sees "time since last reading" in the notification on a fork build.

## Notes

- Dropped: E03-REQ-03 — owner declined reporting upstream on 2026-12-06 (D17); story 3.2 dropped.
- 2026-12-06 — Thorough `bmad-code-review` of the merge, run after release when the owner asked (D16): no finding
  makes an alarm quieter or later; 4 patches (2 fork-only guard tests, checklist A3/A5, plan notes), 2 deferred,
  13 rejected, 1 decision (report UiBasedCollector bug upstream: story 3.2, Q3). 1443 tests, 0 failures.
- 2026-12-06 — Synced and released `fork-2026.12.05` (commit 9f3f495e5, 1437 tests, 0 failures, Latest).
  Merge was clean; story 3.1 `built`. Done when the owner sees the reading age on the phone (checklist A3).
- 2026-12-06 — Upstream nightly `2026.12.05` (commit b20dbda63) contains the fix as #4884 "Last reading in
  persistent notification" (3528b115c: removes the two lines in `XdripNotification.java`). Story 3.1 is
  unblocked: do MAINTENANCE.md Task 1 (sync to `2026.12.05`) then Task 2 (release `fork-2026.12.05`).
  E03-REQ-02's fallback cherry-pick is no longer needed. Owner asked to do this after a context reset.
- 2026-12-06 — Decision (D15): sync now although it is 5 days after the last one (D7 says at most weekly),
  because the owner asked for this fix.
- Pre-checked 2026-12-06: `2026.11.30..2026.12.05` touches none of the files holding FORK hooks
  (AlertPlayer, Notifications, MissedReadingService, SnoozeOnNotificationDismissService,
  MissedReadingActivity), so a clean merge is expected. Upstream also changed SnoozeActivity ("Disable
  alerts indefinitely" now asks for confirmation, #4875), GCM sync payload checks, the companion-app
  collector and calibration. 13 files, upstream tests added. Alert UI changed, so the owner's phone checklist is needed.

## References

- parent — _bmad-output/initiative-xdrip-fork/initiative-xdrip-fork.md, section Capabilities
- upstream — https://github.com/NightscoutFoundation/xDrip/discussions/4880
