# Project status

Last updated: 2026-12-06. Plain-language view of the BMAD ticket tree in
`_bmad-output/initiative-xdrip-fork/`, which is the source of truth. Ticket numbers are *epic.story*.
Claude updates this page at the end of every session.

## Start here (next session)

**Newest release: `fork-2026.12.05`** (published 2026-12-06, Latest). It has everything earlier fork builds
had plus upstream's fix: the notification shows how long ago the last reading arrived again.

Claude's only ready item, 4.2, needs your settings export. Everything else waits on the owner (table below): switching the phone (1.7),
the phone checklist (2.2, now with A5 for the new snooze confirmation), and the questions (3.2, 2.4, 1.9). The next upstream sync is routine (watcher issue).

## Waiting on you

| # | What | How |
|---|---|---|
| 1.7 | Switch your phone from official xDrip to the fork, using the newest release: **`fork-2026.12.05`**. Obtainium: add `https://github.com/jmb496/xDrip`; it picks the newest. Don't use the builds marked "replaced". | Release notes, or `docs/fork/README.md` → "Switching from the official app" |
| 2.2 | Run the phone checklist on the build you installed, then tell Claude "checklist passed" or what went wrong. Item A3 now also checks the notification shows the reading's age (story 3.1). | `docs/fork/PHONE-TEST-CHECKLIST.md`, sections A, B, the C swipe item, D (about 15 min) |
| 3.2 | **Question:** the review found a bug in the official xDrip's companion-app reader (not used by your Dexcom Share setup): very high mmol readings can be ignored. OK for Claude to report it on the official xDrip GitHub under your account? | Answer in chat. Details: `DECISIONS.md` Q3, D16 |
| 2.4 | **Question:** should falling fast skip the 3-minute quiet delay (sound at 33% right away, full by minute 4)? | Answer in chat. Details: `DECISIONS.md` Q2 |
| 1.9 | **Question:** follow every upstream Nightly (current) or only releases marked Latest? | Answer in chat. Details: `DECISIONS.md` Q1 |
| 1.10 | Optional: let Claude test alarms on a virtual phone | Type `! sudo usermod -aG kvm jared` in Claude Code once |

Saved for your review: `docs/fork/notes/2026-12-05-first-release-briefing.md` (the first-release message).

**Read first:** `docs/fork/ALERTS-GUIDE.md`, the plain-language guide to every alert, snooze and volume setting
(story 4.1). Its last section explains the two open questions.

## Next up (Claude)

| # | What |
|---|---|
| 4.2 | If you share a settings export (Settings → Load / Save settings → Save all Settings), a guide section on what *your* settings do |

## In progress

| # | What | State |
|---|---|---|
| 3.1 | Synced to upstream nightly `2026.12.05` (notification "time since" fix) | Released as `fork-2026.12.05` (1,437 tests, 0 failures). BMAD code review done afterwards (D16): nothing makes an alarm quieter; 6 guard tests added (1,443 tests, 0 failures), no new build needed. Done once you see the reading's age on the phone (checklist A3) |
| 2.6 | Swiping one "other alert" now acts only on that alert (DECISIONS.md D14) | Released in `fork-2026.11.30-3` (1,416 tests, 0 failures); done once 2.2 passes |
| 4.1 | Alerts guide written and checked against the code by BMAD's reviewers | Built: waiting for you to read it |
| 2.5 | Fix what BMAD's review found (DECISIONS.md D12): never quieter than official xDrip in four rare cases, more tests | Released as `fork-2026.11.30-2` (1,410 tests, 0 failures); done once 2.2 passes |
| 2.1 | Missed reading and falling fast ramp up | Built and released; done once 2.2 passes |
| 1.5 | Project moved to `D:\CodeProjects\xdrip`, builds still fast | Built; full test suite re-run from the new location |
| 1.6 | This status page + BMAD ticket tree | Built |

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
| 2.3 | BMAD code review of the ramp: 4 reviewers, 42 raw findings → 18 real (none high), fixes in 2.5 | 2026-12-05 |

## Recurring

Upstream sync and release, phone checks, toolchain, key safety: `docs/fork/MAINTENANCE.md`. Each run
becomes a ticket here.
