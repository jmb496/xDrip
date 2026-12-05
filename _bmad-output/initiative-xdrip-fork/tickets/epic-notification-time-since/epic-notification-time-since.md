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

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants |
| --- | --- | --- | --- |
| **1** | Fork release with upstream's fix | E03-REQ-01, E03-REQ-02 | INV-3, INV-4 |

## Done when

- The owner sees "time since last reading" in the notification on a fork build.

## References

- parent — _bmad-output/initiative-xdrip-fork/initiative-xdrip-fork.md, section Capabilities
- upstream — https://github.com/NightscoutFoundation/xDrip/discussions/4880
