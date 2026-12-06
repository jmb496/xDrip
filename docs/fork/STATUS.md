# Project status

Last updated: 2026-12-06. Plain-language view of the BMAD ticket tree in
`_bmad-output/initiative-xdrip-fork/`, which is the source of truth. Ticket numbers are *epic.story*.
Claude updates this page at the end of every session.

## Start here (next session)

**Claude, next job: story 3.1.** Upstream's nightly `2026.12.05` includes the "time since last reading"
notification fix (#4884). Sync the fork to it and release `fork-2026.12.05`:

1. `$T next` should list 3.1 as ready. Follow `MAINTENANCE.md` Task 1 (sync `2026.12.05`) and Task 2
   (tag `fork-2026.12.05`, build, publish as Latest). The pre-check and the list of upstream changes are in
   the epic 3 Notes; none of the files with fork hooks changed.
2. Close the watcher's issue `Upstream release 2026.12.05 available` if it has opened one by then.
3. Tell the owner what changed: the notification shows time since last reading again, and "Disable alerts
   indefinitely" now asks for confirmation. Phone checklist needed.
4. Mark 3.1 `built`; it becomes `done` when the owner sees the reading age in the notification.

**Owner:** if you haven't switched your phone yet, wait for `fork-2026.12.05` and install that one instead of
`-3`. It has everything `-3` has plus the notification fix. Run the phone checklist once, on that build.

## Waiting on you

| # | What | How |
|---|---|---|
| 1.7 | Switch your phone from official xDrip to the fork, using the newest release: **`fork-2026.12.05`** once Claude publishes it (else `fork-2026.11.30-3`). Obtainium: add `https://github.com/jmb496/xDrip`; it picks the newest. Don't use the builds marked "replaced". | Release notes, or `docs/fork/README.md` → "Switching from the official app" |
| 2.2 | Run the phone checklist on the build you installed, then tell Claude "checklist passed" or what went wrong. Also check the notification shows the reading's age (story 3.1). | `docs/fork/PHONE-TEST-CHECKLIST.md`, sections A, B, the C swipe item, D (about 15 min) |
| 2.4 | **Question:** should falling fast skip the 3-minute quiet delay (sound at 33% right away, full by minute 4)? | Answer in chat. Details: `DECISIONS.md` Q2 |
| 1.9 | **Question:** follow every upstream Nightly (current) or only releases marked Latest? | Answer in chat. Details: `DECISIONS.md` Q1 |
| 1.10 | Optional: let Claude test alarms on a virtual phone | Type `! sudo usermod -aG kvm jared` in Claude Code once |

Saved for your review: `docs/fork/notes/2026-12-05-first-release-briefing.md` (the first-release message).

**Read first:** `docs/fork/ALERTS-GUIDE.md`, the plain-language guide to every alert, snooze and volume setting
(story 4.1). Its last section explains the two open questions.

## Next up (Claude)

| # | What |
|---|---|
| **3.1** | **Sync to upstream nightly `2026.12.05` (has the notification "time since" fix) and release `fork-2026.12.05`.** See "Start here" above. |
| 4.2 | If you share a settings export (Settings → Load / Save settings → Save all Settings), a guide section on what *your* settings do |

## In progress

| # | What | State |
|---|---|---|
| 2.6 | Swiping one "other alert" now acts only on that alert (DECISIONS.md D14) | Released in `fork-2026.11.30-3` (1,416 tests, 0 failures); done once 2.2 passes |
| 4.1 | Alerts guide written and checked against the code by BMAD's reviewers | Built: waiting for you to read it |
| 2.5 | Fix what BMAD's review found (DECISIONS.md D12): never quieter than official xDrip in four rare cases, more tests | Released as `fork-2026.11.30-2` (1,410 tests, 0 failures); done once 2.2 passes |
| 2.1 | Missed reading and falling fast ramp up | Built and released; done once 2.2 passes |
| 1.5 | Project moved to `D:\CodeProjects\xdrip`, builds still fast | Built; full test suite re-run from the new location |
| 1.6 | This status page + BMAD ticket tree | Built |

## Waiting on upstream

Nothing. (3.1's fix arrived in upstream nightly `2026.12.05` on 2026-12-05; now in Next up.)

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
