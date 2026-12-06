# Project status

Last updated: 2026-12-06. Plain-language view of the BMAD ticket tree in
`_bmad-output/initiative-xdrip-fork/`, which is the source of truth. Ticket numbers are *epic.story*.
Claude updates this page at the end of every session.

## Start here (next session)

**Newest release: `fork-2026.12.05`** (published 2026-12-06, Latest). It has everything earlier fork builds
had plus upstream's fix: the notification shows how long ago the last reading arrived again.

Nothing is ready for Claude. Everything waits on you (table below): switching the phone (1.7), the phone
checklist (2.2), and reading section 8 of the alerts guide, which describes your own settings (4.2). Your three questions are answered (D17). The next
upstream sync is routine: the watcher opens an issue when a new nightly is out (at most weekly).

## Waiting on you

| # | What | How |
|---|---|---|
| 1.7 | Switch your phone from official xDrip to the fork, using the newest release: **`fork-2026.12.05`**. Obtainium: add `https://github.com/jmb496/xDrip`; it picks the newest. Don't use the builds marked "replaced". | Release notes, or `docs/fork/README.md` → "Switching from the official app" |
| 2.2 | Run the phone checklist on the build you installed, then tell Claude "checklist passed" or what went wrong. Section A now also checks the reading's age in the notification (A3) and the new "Until you re-enable" confirmation (A5) (story 3.1). | `docs/fork/PHONE-TEST-CHECKLIST.md`, sections A, B, the C swipe item, D (about 15 min) |
| 4.2 | Read section 8 of `docs/fork/ALERTS-GUIDE.md` ("Your settings") and tell Claude whether it matches your phone. It flags a few settings that may surprise you. | Claude can send it to your phone |
| 1.10 | Optional: let Claude test alarms on a virtual phone | Type `! sudo usermod -aG kvm jared` in Claude Code once |

Saved for your review: `docs/fork/notes/2026-12-05-first-release-briefing.md` (the first-release message).

`docs/fork/ALERTS-GUIDE.md` is the plain-language guide to every alert, snooze and volume setting (story 4.1, read
by you 2026-12-06).

## Next up (Claude)

Nothing until you do something on the list above.

## In progress

| # | What | State |
|---|---|---|
| 4.2 | Alerts guide section 8: what your own settings do (D18) | Built and checked by BMAD's reviewers; done when you say it matches your phone |
| 3.1 | Synced to upstream nightly `2026.12.05` (notification "time since" fix) | Released as `fork-2026.12.05` (1,437 tests, 0 failures). BMAD code review done afterwards (D16): nothing makes an alarm quieter; 6 guard tests added (1,443 tests, 0 failures), no new build needed. Done once you see the reading's age on the phone (checklist A3) |
| 2.6 | Swiping one "other alert" now acts only on that alert (DECISIONS.md D14) | Released in `fork-2026.11.30-3` (1,416 tests, 0 failures); done once 2.2 passes |
| 2.5 | Fix what BMAD's review found (DECISIONS.md D12): never quieter than official xDrip in four rare cases, more tests | Released as `fork-2026.11.30-2` (1,410 tests, 0 failures); done once 2.2 passes |
| 2.1 | Missed reading and falling fast ramp up | Built and released; done once 2.2 passes |

## Waiting on upstream

Nothing.

## Done

| # | What | When |
|---|---|---|
| 1.1 | Fork created; builds and passes all 1,363 upstream tests | 2026-12-05 |
| 1.2 | Working agreement, safety rules and operating docs | 2026-12-05 |
| 1.3 | Daily upstream-release watcher and merge routine | 2026-12-05 |
| 1.4 | Signed release pipeline; first release `fork-2026.11.30` (1,387 tests, 0 failures) | 2026-12-05 |
| 1.8 | Signing key backed up to `D:\CodeProjects\xdrip-signing-backup\` (covered by your online backup) | 2026-12-05 |
| 1.5 | Project lives in `D:\CodeProjects\xdrip`; builds run fast in a Linux-side copy | 2026-12-06 |
| 1.6 | This status page + BMAD ticket tree; survived a context reset in practice | 2026-12-06 |
| 2.4 | Falling fast keeps the glucose alerts' 3-minute quiet start (your choice, D17) | 2026-12-06 |
| 1.9 | Updates follow upstream nightlies, at most weekly (your choice, D17) | 2026-12-06 |
| 3.2 | Not reporting the companion-app bug upstream (your choice, D17; dropped) | 2026-12-06 |
| 4.1 | Plain-language alerts guide (`ALERTS-GUIDE.md`); you read it | 2026-12-06 |
| 2.3 | BMAD code review of the ramp: 4 reviewers, 42 raw findings → 18 real (none high), fixes in 2.5 | 2026-12-05 |

## Recurring

Upstream sync and release, phone checks, toolchain, key safety: `docs/fork/MAINTENANCE.md`. Each run
becomes a ticket here.
