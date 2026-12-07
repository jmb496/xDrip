---
title: "The GitHub front page says what the fork changes"
ticket: 11
type: chore
created: '2026-12-06'
status: done
baseline_revision: 'fe5761f30'
review: 'thorough'
lenses_ran: [blind-hunter, edge-case-hunter, verification-gap, intent-alignment]
context:
  - README.md
  - docs/fork/FORK-CHANGES.md
  - docs/fork/README.md
  - docs/fork/DECISIONS.md
---

**Traces:** E01-REQ-08, INV-3, INV-4

## Intent

Owner request 2026-12-06 (D20): a visitor to github.com/jmb496/xDrip should see at once that this is a
personal fork, what it adds, and where its docs and builds are. Wording shown to the owner and approved
("yes that's good"). Doc-only: no app code, no new build.

## Tasks

- [x] Note at the very top of the root `README.md`, marked `<!-- FORK: -->`, above upstream's first line.
- [x] `FORK-CHANGES.md`: new hook section "The GitHub front page (D20)"; completeness check now also names `README.md`.
- [x] `DECISIONS.md` D20; `CLAUDE.md` workflow step 5 (keep the note's feature list current).
- [x] BMAD code review (thorough) on the diff; findings below.
- [x] Full suite green (INV-4): 1,490 tests, 0 failures (`~/xdrip-logs/story1.11-full.log`).
- [x] Before the push: render the note through GitHub's markdown API and read it (quote, three bullets, both links).
- [x] After the push: set the repository's About line and link; check the note on the live page.
- [x] `STATUS.md` row for 1.11 and a `MAINTENANCE.md` Log entry.

## I/O matrix

| Case | Input / Condition | Expected | Check |
| --- | --- | --- | --- |
| E01-REQ-08 | Open github.com/jmb496/xDrip | The note is the first thing on the page, above "Nightscout xDrip"; it names the three switches, links to `docs/fork/README.md` and Releases | Read the rendered README through the GitHub API after the push |
| E01-REQ-08 | The About line | description = "Personal fork of xDrip+ with extra ascending-volume alert options", homepageUrl = `https://github.com/jmb496/xDrip/blob/master/docs/fork/README.md` | `gh repo view jmb496/xDrip --json description,homepageUrl` |
| INV-3 | `git diff 2026.12.05..master -- README.md` | Only added lines above upstream's first line; listed in `FORK-CHANGES.md` | Diff + review |
| E01-REQ-08 | After a later upstream sync | The note is still on line 1 of `README.md` | `tools/fork/sync-upstream.sh` prints "Front-page note present" or a warning |
| INV-4 | `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest` | 0 failures | Full suite |

## Review Triage Log

2026-12-06, `bmad-code-review`, thorough, non-interactive. Lenses: blind-hunter, edge-case-hunter,
verification-gap, intent-alignment (none failed). 32 raw findings: 0 high, 4 medium (one root cause), 24 low,
4 false. 23 patched, 2 left as an open owner question, 2 deferred, 5 rejected.

| Finding | Verdict | Outcome |
| --- | --- | --- |
| F1 The published wording had a clause the owner had not seen, and D20 gave a wrong reason for it ("the switch does nothing under the other profiles") | medium | Patched: the note is exactly the approved wording; D20 corrected |
| F2 The README hook was invisible to the hook search, the sync script and the sync steps; nothing reported a lost note | low | Patched: search hint, `sync-upstream.sh` line-1 check, MAINTENANCE Task 1 step 3 |
| F3 Hook row: wrong line count, conflict case too narrow, About command without its values | low | Patched in `FORK-CHANGES.md` |
| F4 "Keep the note current" trigger too narrow; release task did not mention the note | low | Patched: CLAUDE.md step 5, `FORK-CHANGES.md`, D20, MAINTENANCE Task 2 |
| F5 D20 did not record the `.github/README.md` alternative | low | Patched: D20 "Considered and not chosen" |
| F6 Plan and ticket bookkeeping (exact About URL, STATUS/MAINTENANCE tasks, render check, context list, REQ covers the About line) | low | Patched |
| F7 Should the note say more for a visitor (official download link and QR code just below; own signing key)? | low | Open owner question; recommended: keep the approved wording |
| F8 The linked fork README names folder locations on the owner's PC (no key material) | low | Deferred: pre-existing, public since 2026-12-05 |

## Code Review

### 2026-12-06

**Code review complete.** 1 `decision-needed`, 6 `patch`, 1 `defer`, 5 rejected.

- [ ] [Review][Decision] Should the note say more for a visitor? — Upstream's "APK download" link and QR code sit directly below the note, and the note does not say the fork has its own signing key. Options: (a) keep the approved wording. (b) add one line: "The download link and QR code further down are official xDrip's". Recommended: (a) — the owner approved it, the note already points to Releases, and the rest is one click away in `docs/fork/README.md`.
- [x] [Review][Patch] Publish exactly the approved wording; correct D20's reason [README.md:6, docs/fork/DECISIONS.md D20]
- [x] [Review][Patch] Make the README hook visible to the hook search, the sync script and the sync steps [docs/fork/FORK-CHANGES.md:31, tools/fork/sync-upstream.sh:29, docs/fork/MAINTENANCE.md Task 1]
- [x] [Review][Patch] Hook row: line count, conflict case, About command with values [docs/fork/FORK-CHANGES.md:37]
- [x] [Review][Patch] Wider "keep the note current" trigger; release task mentions the note [CLAUDE.md:96, docs/fork/MAINTENANCE.md Task 2]
- [x] [Review][Patch] D20 records the `.github/README.md` alternative [docs/fork/DECISIONS.md D20]
- [x] [Review][Patch] Plan and ticket bookkeeping [this plan, tickets.toml, epic-fork-operations.md]
- [x] [Review][Defer] The linked fork README names folder locations on the owner's PC [docs/fork/README.md:8] — deferred: pre-existing

Rejected:
- "Nothing is on GitHub yet" (false): the push and the About edit are this plan's last task, after review, by design.
- "Docs describe the About line as already changed" (low): the text is right for the committed state; the About edit follows the push at once and is verified.
- "No story file" (false): every ticket in this epic has only a plan.
- "'Not supported by the xDrip team' is beyond the ticket" (false): it is in the wording the owner approved.
- "CLAUDE.md step 5 edit is beyond the ticket" (false): it is a plan task and what keeps the note current.

## Result

2026-12-06, commit 98e2b118f pushed. Read back from GitHub:

- Rendered front page (`gh api repos/jmb496/xDrip/readme`, HTML): the note is the first block, above "Nightscout xDrip"; three switches; links to NightscoutFoundation/xDrip, `docs/fork/README.md` and the Releases page.
- About (`gh repo view --json description,homepageUrl`): "Personal fork of xDrip+ with extra ascending-volume alert options", `https://github.com/jmb496/xDrip/blob/master/docs/fork/README.md`.
- Full suite before the commit: 1,490 tests, 0 failures. No app code changed, so no new build and no phone check.

Open for the owner (review F7): whether the note should also say that the download link and QR code just below it are official xDrip's. Recommended: leave the approved wording.
