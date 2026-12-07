# Project status

Last updated: 2026-12-07. Plain-language view of the BMAD ticket tree in
`_bmad-output/initiative-xdrip-fork/`, which is the source of truth. Ticket numbers are *epic.story*.
Claude updates this page at the end of every session.

## Start here (next session)

**Newest release: `fork-2026.12.05-2`** (published 2026-12-06, Latest). It adds one new switch, **Delay only
1 minute** (story 5.1, D19): with it on, a low or high alert makes sound after 1 minute of vibration instead
of 3. It is **off** until you tick it, so the update changes nothing by itself.

**Your phone runs `fork-2026.12.05-2`** (updated 6 Dec 2026 with Obtainium; you said it "seems to be working
well so far"). Nothing is ready for Claude. Waiting on you: the result of checklist section E (5.1), the rest
of the phone checklist (2.2, in progress) and reading section 8 of the alerts guide (4.2).
The GitHub front page now starts with a short note saying what this fork changes (story 1.11, D20), and the
fork README it links to no longer names folders on your PC; your PC user name is in no file (story 1.12, D21).
Claude can now try alarms on a virtual phone on this PC (story 1.10, D22): an extra check before yours, never
instead of it. Nothing is blocked on a question; three optional ones are open (Q4, Q5, Q6, in the table below). Upstream syncs are routine: the watcher opens an issue when a new
nightly is out, at most weekly (MAINTENANCE.md Task 1).

## Waiting on you

| # | What | How |
|---|---|---|
| 5.1 | **Installed, working well so far (your words, 6 Dec).** Still to do: with **Delay only 1 minute** ticked (Settings → Alarms and Alerts → Glucose Alerts Settings → Ascending Volume settings), run checklist **section E**, then tell Claude "section E passed" or what went wrong. "Delay only 1 minute" in section 6 of the alerts guide says what happens when two alerts go off in the same moment. | `docs/fork/PHONE-TEST-CHECKLIST.md`, section E (about 10 min) |
| 2.2 | **In progress:** run the phone checklist on `fork-2026.12.05-2` (the build on your phone), then tell Claude "checklist passed" or what went wrong. Section A now also checks the reading's age in the notification (A3) and the new "Until you re-enable" confirmation (A5) (story 3.1). | `docs/fork/PHONE-TEST-CHECKLIST.md`, sections A, B, the C swipe item, D (about 15 min) |
| 4.2 | Read section 8 of `docs/fork/ALERTS-GUIDE.md` ("Your settings") and tell Claude whether it matches your phone. It flags a few settings that may surprise you. | Claude can send it to your phone |
| Q4 | Optional: should the note at the top of the GitHub page also say that the download link and QR code just below it are official xDrip's, not this fork's? Claude recommends leaving the note as you approved it (D20) | Tell Claude "add it" or "leave it" |
| Q5 | Optional: Claude's working pages (maintenance guide, this page, decisions, ticket files) still name the project, key and backup folders on your PC. They are in the same public repository. The key and its password are never there. Claude recommends leaving them (D21) | Tell Claude "move them to a private file" or "leave it" |
| Q6 | Optional: the virtual phone runs hidden and silent. Should it open as a window on your PC, with sound, so you can watch and hear a test alarm? Claude recommends leaving it hidden: it is Claude's check, and your phone checklist is where you hear the alarms (D22) | Tell Claude "show it" or "leave it" |

`docs/fork/ALERTS-GUIDE.md` is the plain-language guide to every alert, snooze and volume setting (story 4.1, read
by you 2026-12-06).

## Next up (Claude)

Nothing until you do something on the list above.

## In progress

| # | What | State |
|---|---|---|
| 5.1 | **Delay only 1 minute**: low and high alerts can make sound after 1 minute instead of 3 (your request, D19) | Released in `fork-2026.12.05-2`, on your phone since 6 Dec; the switch is off until you tick it. Checked by BMAD's reviewers in three passes; the low or high alarm is never quieter than official xDrip. Done when you report checklist section E |
| 1.7 | Your phone runs the fork (now `fork-2026.12.05-2`, installed and updated with Obtainium) | Installed, and the first Obtainium update worked; done when checklist A1 confirms readings arrive |
| 4.2 | Alerts guide section 8: what your own settings do (D18) | Built and checked by BMAD's reviewers; done when you say it matches your phone |
| 3.1 | Synced to upstream nightly `2026.12.05` (notification "time since" fix) | Released as `fork-2026.12.05` (1,437 tests, 0 failures). BMAD code review done afterwards (D16): nothing makes an alarm quieter; 6 guard tests added (1,443 tests, 0 failures), no new build needed. Included in `fork-2026.12.05-2` on your phone. Done once you see the reading's age on the phone (checklist A3) |
| 2.6 | Swiping one "other alert" now acts only on that alert (DECISIONS.md D14) | Released in `fork-2026.11.30-3`, included in `fork-2026.12.05-2` on your phone; done once 2.2 passes |
| 2.5 | Fix what BMAD's review found (DECISIONS.md D12): never quieter than official xDrip in four rare cases, more tests | Released in `fork-2026.11.30-2`, included in `fork-2026.12.05-2` on your phone; done once 2.2 passes |
| 2.1 | Missed reading and falling fast ramp up | On your phone (`fork-2026.12.05-2`), switches off until you turn them on; done once 2.2 passes |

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
| 1.11 | GitHub front page: a note at the top says this is a personal fork and lists its three switches; the About line names the fork (your request, D20). Checked by BMAD's reviewers; no app change, so no new build | 2026-12-06 |
| 1.12 | Fork README names no folders on your PC; your PC user name removed from every file; a script now checks both (your request, D21). Checked by BMAD's reviewers; no app change | 2026-12-07 |
| 1.10 | Virtual phone for Claude's alarm checks (you ran the one-time command). The released build was installed on it and a forced falling fast alert ramped as designed, with and without **Delay only 1 minute**; with the switch off it played like official xDrip. Nobody hears it and it has none of your settings, so your phone checklist stays. Covers falling fast only so far. Checked by BMAD's reviewers; no app change | 2026-12-07 |
| 2.3 | BMAD code review of the ramp: 4 reviewers, 42 raw findings → 18 real (none high), fixes in 2.5 | 2026-12-05 |

## Recurring

Upstream sync and release, phone checks, toolchain, key safety: `docs/fork/MAINTENANCE.md`. Each run
becomes a ticket here.
