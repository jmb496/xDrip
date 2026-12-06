---
title: "A fork release includes upstream's time-since fix"
ticket: 1
status: built
route: oneshot
---

**Traces:** E03-REQ-01, E03-REQ-02, INV-3, INV-4

## Plan

Routine upstream sync (MAINTENANCE.md Task 1) to nightly `2026.12.05`, then release (Task 2) as
`fork-2026.12.05`. No fork code changes: the fix arrives unchanged from upstream (E03-REQ-01), so the
E03-REQ-02 fallback cherry-pick is not needed.

## I/O matrix

| Input | Expected | Check |
|---|---|---|
| `tools/fork/sync-upstream.sh 2026.12.05` | Clean merge, no conflicts in FORK-hook files | Script output |
| `XdripNotification.java` after merge | No `setWhen(0)` / `setShowWhen(false)` | `grep` on master |
| Full suite | All tests pass, incl. `AscendingOtherAlertsTest` canary | `testProdReleaseUnitTest` |
| Release build | Signed APK, version name starts with `fork-2026.12.05` | `build-release.sh` output |
| Owner's phone | Notification shows the reading's age | Phone checklist (story 2.2) |

## Implementation Notes

- 2026-12-06: `sync/2026.12.05` merged cleanly (13 files, 3be74606f). Only alert/notification change:
  3528b115c "Last reading in persistent notification (#4884)" (two lines removed in
  `XdripNotification.java`). FORK hooks: 15, unchanged. No FORK-CHANGES.md update needed.
- 2026-12-06: Full suite on the merge (`assembleProdRelease testProdReleaseUnitTest`): 1437 tests, 0 failures,
  0 skipped (1416 before + 21 new upstream tests). `AscendingOtherAlertsTest` canary passes.
- Review: first released without `bmad-code-review` because no fork code changed. That was a gap: the merge
  also brings alarm-adjacent upstream changes (SnoozeActivity: "Disable alerts → Until you re-enable" now
  asks for confirmation, #4875; GcmListenerSvc xDrip Sync payload checks; UiBasedCollector unit detection;
  Calibration divide-by-zero guard). Thorough review run afterwards, see Code Review (D16).

- 2026-12-06: Tagged `fork-2026.12.05` at 9f3f495e5, released
  https://github.com/jmb496/xDrip/releases/tag/fork-2026.12.05 (APK `xdrip-fork-2026.12.05-9f3f495e5.apk`).
  `fork-2026.11.30-3` retitled "replaced by 2026.12.05". No watcher issue was open. Status `built`;
  `done` when the owner sees the reading age (checklist A3).

## Verification

| Check | Result |
|---|---|
| `grep setShowWhen XdripNotification.java` on master | No match |
| Full unit suite | 1437 tests, 0 failures |
| Release build (`build-release.sh fork-2026.12.05`) | 1437 tests, 0 failures; cert a1019999…1f3814 (same key); version `fork-2026.12.05-2026.12.06`; published as Latest |
| `XdripNotificationTimeTest` (2 tests; both fail with the old `setWhen(0)`/`setShowWhen(false)` put back) | Pass |
| `SnoozeActivityIndefiniteConfirmTest` (4 tests) | Pass |
| Owner sees reading age in notification | Pending (phone checklist A3, story 2.2) |

## Code Review

### 2026-12-06
**Code review complete.** 1 `decision-needed`, 4 `patch`, 2 `defer`, 13 rejected. Thorough, non-interactive;
lenses blind-hunter, edge-case-hunter, verification-gap, intent-alignment (none failed). Diff: `git diff
17ac02789 c71ba2062` (upstream 2026.11.30..2026.12.05 merged). No finding makes an alarm quieter or later.

- [x] [Review][Decision] UiBasedCollector unit detection can drop readings — An unlabelled decimal reading of 29 or more (about 522+ mg/dL) from a companion app with no "mmol" in its package or text now returns -1, and the user's unit setting is no longer consulted; text with both "mmol" and "mg/d" is also rejected (unverified, needs a sample notification). Not on the owner's path (Dexcom Share follower). Options: (a) report upstream, no fork change; (b) FORK hook restoring the `Unitized.usingMgDl()` fallback; (c) do nothing. Recommended: (a) — the collector never runs on the owner's phone, a fix is multi-line upstream logic (INV-3), and upstream owns it; posting needs the owner's OK (DECISIONS.md Q3). **Resolved 2026-12-06: owner declined (D17); story 3.2 dropped, finding kept in deferred-work.md.**
- [x] [Review][Patch] No test guards the notification reading time [app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/XdripNotification.java:21] — added `XdripNotificationTimeTest`
- [x] [Review][Patch] No test guards the indefinite-disable confirmation [app/src/main/java/com/eveningoutpost/dexdrip/SnoozeActivity.java:284] — added `SnoozeActivityIndefiniteConfirmTest`
- [x] [Review][Patch] Checklist A3 does not say compact persistent notifications never show the time [docs/fork/PHONE-TEST-CHECKLIST.md:13] — A3 explains it; new A5 checks the confirmation
- [x] [Review][Patch] Plan notes omitted the other alarm-adjacent upstream changes and the skipped review [this plan] — Implementation Notes corrected
- [x] [Review][Defer] xDrip Sync delete-all replayable within a day [app/src/main/java/com/eveningoutpost/dexdrip/GcmListenerSvc.java:285] — deferred: pre-existing (was replayable forever before); not the owner's path
- [x] [Review][Defer] xDrip Sync sensorupdate/binary payloads not dropped when unreadable [app/src/main/java/com/eveningoutpost/dexdrip/GcmListenerSvc.java:247] — deferred: pre-existing, acknowledged in the code comment

Rejected:
- lastMessageReceived set before drops / silent key-missing drop — low: intentional per code comment; xDrip Sync not used; fix would add a toast in an upstream file.
- Hard-coded English toasts in GcmListenerSvc — low, cosmetic, upstream style.
- GcmListenerSvcPayloadTest coverage gaps — low: upstream tests for a path the owner doesn't use.
- UiBasedCollectorTest unused import / no unit-pref case — low, cosmetic; substance is in the decision above.
- GcmActivityDeleteAllTest fragile (log scraping, sleep, tearDown race) — low: passed in both full runs; fixing means editing an upstream test (INV-3/INV-4). Report upstream if it ever flakes.
- Calibration mixes JoH.tsl() and new Date() — false: `JoH.tsl()` is `System.currentTimeMillis()` in production.
- Bulgarian translation errors — low, cosmetic; owner uses English.
- Confirmation dialog not tied to activity lifecycle — low: window-leak log only, no alarm effect.
- Confirmation only on this dialog, not other snoozeForType callers — false: other callers are programmatic (Tasker, broadcasts) by design.
- Delete-all ignored silently with >1 day clock skew — low: log only, xDrip Sync not used.
- JoH.ratelimit resets on restart — low.
- Intent audit: release and owner check sit outside the diff — not a defect: release recorded above; owner check is checklist A3.
- Intent audit: nightly vs Latest — not a defect: open question Q1 (ticket 1.9).
