---
title: "Falling fast follows the owner's delay choice"
ticket: 4
status: done
---

**Traces:** E02-REQ-02, E02-REQ-04

## Implementation Notes

2026-12-06 — Decision (D17): owner chose to keep the delay ("1) A is ok"): falling fast follows the glucose alerts'
"Delay Ascending Volume" setting, as built in story 2.1. No code change.

## Verification

| Check | Result |
|---|---|
| `AscendingOtherAlertsTest.rampWithDelayVibratesTwoMinutesThenReachesFullVolumeAtFive` and the falling fast "first sounding, delay on" test | Pass (full suite 2026-12-06, 1443 tests, 0 failures) |
| Setting summary (`fork_ascending_falling_summary`) | "Repeat every minute and get louder, like the glucose alerts' Ascending profile", which includes the delay |
