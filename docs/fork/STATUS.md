# Project status

Last updated: 2026-12-05. Plain-language view of the BMAD ticket tree in
`_bmad-output/initiative-xdrip-fork/`, which is the source of truth. Ticket numbers are *epic.story*.
Claude updates this page at the end of every session.

## Waiting on you

| # | What | How |
|---|---|---|
| — | **Hold off on installing** `fork-2026.11.30`: a corrected build (story 2.5) is coming; install that one instead | — |
| 1.7 | Switch your phone from official xDrip to the fork, **using the build that includes 2.5** (not `fork-2026.11.30`) | Release notes, or `docs/fork/README.md` → "Switching from the official app" |
| 2.2 | Run the phone checklist on the build that includes 2.5, then tell Claude "checklist passed" or what went wrong | `docs/fork/PHONE-TEST-CHECKLIST.md`, sections A, B, D (about 15 min) |
| 1.8 | Back up the signing key off this PC | Copy `\\wsl.localhost\Ubuntu\home\jared\.xdrip-signing` to a USB stick or private cloud folder |
| 2.4 | **Question:** should falling fast skip the 3-minute quiet delay (sound at 33% right away, full by minute 4)? | Answer in chat. Details: `DECISIONS.md` Q2 |
| 1.9 | **Question:** follow every upstream Nightly (current) or only releases marked Latest? | Answer in chat. Details: `DECISIONS.md` Q1 |
| 1.10 | Optional: let Claude test alarms on a virtual phone | Type `! sudo usermod -aG kvm jared` in Claude Code once |

Saved for your review: `docs/fork/notes/2026-12-05-first-release-briefing.md` (the first-release message).

## Next up (Claude)

| # | What |
|---|---|
| 4.1 | A plain-language guide to xDrip's alerts: every alert, snoozing, re-raise, "start snoozed", volume profiles, override silent. Written from the code. You asked for this; it should come before you answer the two questions above. |
| 4.2 | After 4.1: if you share a settings export, a section on what *your* settings do |

## In progress

| # | What | State |
|---|---|---|
| 2.5 | Fix what BMAD's review found (DECISIONS.md D12): never quieter than official xDrip in four rare cases, more tests | Built and tested, not yet released (needs a release and the phone checklist) |
| 2.1 | Missed reading and falling fast ramp up | Built and released; done once 2.2 passes |
| 1.5 | Project moved to `D:\CodeProjects\xdrip`, builds still fast | Built; full test suite re-run from the new location |
| 1.6 | This status page + BMAD ticket tree | Built |

## Waiting on upstream

| # | What |
|---|---|
| 3.1 | "Time since last reading" in the notification (#4880): arrives with an upstream release. If not by 2027-01-05, Claude copies the two-line fix. |

## Done

| # | What | When |
|---|---|---|
| 1.1 | Fork created; builds and passes all 1,363 upstream tests | 2026-12-05 |
| 1.2 | Working agreement, safety rules and operating docs | 2026-12-05 |
| 1.3 | Daily upstream-release watcher and merge routine | 2026-12-05 |
| 1.4 | Signed release pipeline; first release `fork-2026.11.30` (1,387 tests, 0 failures) | 2026-12-05 |
| 2.3 | BMAD code review of the ramp: 4 reviewers, 42 raw findings → 18 real (none high), fixes in 2.5 | 2026-12-05 |

## Recurring

Upstream sync and release, phone checks, toolchain, key safety: `docs/fork/MAINTENANCE.md`. Each run
becomes a ticket here.
