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
- Review: no fork code changed (upstream merge only, no FORK hook touched), so no `bmad-code-review` run;
  upstream's diff to alert/notification code is the two-line removal above.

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
| Owner sees reading age in notification | Pending (phone checklist A3, story 2.2) |
