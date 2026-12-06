# Project status

Last updated: 2026-12-06. Plain-language view of the BMAD ticket tree in
`_bmad-output/initiative-xdrip-fork/`, which is the source of truth. Ticket numbers are *epic.story*.
Claude updates this page at the end of every session.

## Start here (next session)

**Newest release: `fork-2026.12.05-2`** (published 2026-12-06, Latest). It adds one new switch, **Delay only
1 minute** (story 5.1, D19): with it on, a low or high alert makes sound after 1 minute of vibration instead
of 3. It is **off** until you tick it, so the update changes nothing by itself.

**Your phone runs `fork-2026.12.05`** (installed 6 Dec 2026 with Obtainium, story 1.7). Nothing is ready for
Claude. Waiting on you: update to `fork-2026.12.05-2` in Obtainium and run checklist section E (5.1), the rest
of the phone checklist (2.2, in progress) and reading section 8 of the alerts guide (4.2).
All your questions are answered (D17). Upstream syncs are routine: the watcher opens an issue when a new
nightly is out, at most weekly (MAINTENANCE.md Task 1).

## Waiting on you

| # | What | How |
|---|---|---|
| 5.1 | **New:** update to `fork-2026.12.05-2` (Obtainium), tick **Delay only 1 minute** (Settings → Alarms and Alerts → Glucose Alerts Settings → Ascending Volume settings) and run checklist **section E**. Then tell Claude "section E passed" or what went wrong. Read "Delay only 1 minute" in section 6 of the alerts guide first: it says what happens when two alerts go off in the same moment. | `docs/fork/PHONE-TEST-CHECKLIST.md`, section E (about 10 min) |
| 2.2 | **In progress:** run the phone checklist on `fork-2026.12.05` or newer, then tell Claude "checklist passed" or what went wrong. Section A now also checks the reading's age in the notification (A3) and the new "Until you re-enable" confirmation (A5) (story 3.1). | `docs/fork/PHONE-TEST-CHECKLIST.md`, sections A, B, the C swipe item, D (about 15 min) |
| 4.2 | Read section 8 of `docs/fork/ALERTS-GUIDE.md` ("Your settings") and tell Claude whether it matches your phone. It flags a few settings that may surprise you. | Claude can send it to your phone |
| 1.10 | Optional: let Claude test alarms on a virtual phone | Type `! sudo usermod -aG kvm jared` in Claude Code once |

`docs/fork/ALERTS-GUIDE.md` is the plain-language guide to every alert, snooze and volume setting (story 4.1, read
by you 2026-12-06).

## Next up (Claude)

Nothing until you do something on the list above.

## In progress

| # | What | State |
|---|---|---|
| 5.1 | **Delay only 1 minute**: low and high alerts can make sound after 1 minute instead of 3 (your request, D19) | Released in `fork-2026.12.05-2`, switch off until you tick it. Checked by BMAD's reviewers in three passes; the low or high alarm is never quieter than official xDrip. Done when you report checklist section E |
| 1.7 | Your phone runs the fork (`fork-2026.12.05`, installed with Obtainium) | Installed; done when checklist A1 confirms readings arrive |
| 4.2 | Alerts guide section 8: what your own settings do (D18) | Built and checked by BMAD's reviewers; done when you say it matches your phone |
| 3.1 | Synced to upstream nightly `2026.12.05` (notification "time since" fix) | Released as `fork-2026.12.05` (1,437 tests, 0 failures). BMAD code review done afterwards (D16): nothing makes an alarm quieter; 6 guard tests added (1,443 tests, 0 failures), no new build needed. Done once you see the reading's age on the phone (checklist A3) |
| 2.6 | Swiping one "other alert" now acts only on that alert (DECISIONS.md D14) | Released in `fork-2026.11.30-3`, included in `fork-2026.12.05` on your phone; done once 2.2 passes |
| 2.5 | Fix what BMAD's review found (DECISIONS.md D12): never quieter than official xDrip in four rare cases, more tests | Released in `fork-2026.11.30-2`, included in `fork-2026.12.05` on your phone; done once 2.2 passes |
| 2.1 | Missed reading and falling fast ramp up | On your phone (`fork-2026.12.05`), switches off until you turn them on; done once 2.2 passes |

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
