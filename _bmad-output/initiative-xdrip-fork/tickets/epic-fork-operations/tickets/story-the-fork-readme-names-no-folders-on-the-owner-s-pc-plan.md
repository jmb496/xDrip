---
title: "The fork README names no folders on the owner's PC"
ticket: 12
type: chore
created: '2026-12-07'
status: built
baseline_revision: '95eec788f'
review: 'thorough'
lenses_ran: [blind-hunter, edge-case-hunter, verification-gap, intent-alignment]
context:
  - README.md
  - docs/fork/README.md
  - docs/fork/MAINTENANCE.md
  - docs/fork/DECISIONS.md
---

**Traces:** E01-REQ-09, INV-4, INV-6

## Intent

Owner 2026-12-07 (D21): "probably don't want to mention things on my pc in the readme". The fork README is
the page the GitHub front page links to (story 1.11). It must not show where things are kept on the owner's
PC, and the owner must still find how to keep the signing key safe. Doc-only: no app code, no new build.

## Tasks

- [x] `docs/fork/README.md`: no folder of the owner's PC (local `releases/` sentence removed; "Signing key" section without folders or pointers to them).
- [x] PC user name removed from every tracked file (`STATUS.md`, emulator ticket, archived briefing, one old review file).
- [x] `MAINTENANCE.md` Task 5 lists where the key and its backup are, in Windows form, without the user name.
- [x] `tools/fork/check-public-pages.sh` (new, fork-only), run by `sync-upstream.sh` and at workflow step 5.
- [x] `DECISIONS.md` D21; `CLAUDE.md` row and step 5; E01-REQ-09; deferred-work item updated.
- [x] BMAD code review (thorough) on the diff; findings below.
- [x] Full suite green (INV-4): 1,490 tests, 0 failures (`~/xdrip-logs/story1.12-full.log`).
- [x] Push; read the live page back; `STATUS.md` row and `MAINTENANCE.md` Log entry.

## I/O matrix

| Case | Input / Condition | Expected | Check |
| --- | --- | --- | --- |
| E01-REQ-09 | `tools/fork/check-public-pages.sh` | "Public pages OK", exit 0: no drive, UNC, home or mount path and none of this PC's folder names in `docs/fork/README.md` or the note at the top of `README.md`; `$(id -un)` in no tracked file | Run the script |
| E01-REQ-09 | The same patterns against the README before this change (95eec788f), and against web links | 4 lines caught; 0 false positives on `https://` | Run once, recorded below |
| E01-REQ-09 | Read the "Signing key" section | Key is outside the project, has a backup, keep a copy outside the PC; no location | Read; live page after the push |
| INV-6 | The key folder and its backup | Not moved, printed or committed; only text about them changed | `git diff --stat`: docs, tickets and `tools/fork/` only |
| INV-4 | `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest` | 0 failures | Full suite |

## Review Triage Log

2026-12-07, `bmad-code-review`, thorough, non-interactive. Lenses: blind-hunter, edge-case-hunter,
verification-gap (no gaps), intent-alignment; none failed. 32 raw findings: 0 high, 3 medium (one root cause),
29 low, 0 false. 27 patched, 4 left as one open owner question, 1 rejected, 0 deferred.

| Finding | Verdict | Outcome |
| --- | --- | --- |
| F1 The PC user name and the full key path stayed public on other pages (STATUS.md, archived briefing, two ticket files) | medium | Patched: the name is in no tracked file; Explorer steps without it |
| F2 The README still described or signposted PC folders | low | Patched: sentence and pointers removed |
| F3 The owner lost the Windows-form locations; circular cross-reference | low | Patched: MAINTENANCE Task 5 lists both |
| F4 The rule was wider than its requirement and nothing checked it | low | Patched: E01-REQ-09 reworded; `tools/fork/check-public-pages.sh` |
| F5 D21 and deferred-work wording inaccurate | low | Patched |
| F6 INV-4 and plan bookkeeping | low | Patched: INV-4 traced, full suite run |
| F7 Folder names stay on the working pages and in the public history | low | Open owner question (D21); recommended: leave them |

## Code Review

### 2026-12-07

**Code review complete.** 1 `decision-needed`, 6 `patch`, 0 `defer`, 1 rejected.

- [ ] [Review][Decision] Folder names on the working pages and in the public history — `CLAUDE.md`, `MAINTENANCE.md`, `STATUS.md`, `DECISIONS.md`, `docs/fork/notes/`, `tools/fork/` and the ticket tree still name the project, build, key and backup folders, and older versions of the changed pages stay in the history. Options: (a) leave them. (b) move the folder names into a private file that is not uploaded. (c) also rewrite the public history. Recommended: (a) — ordinary folder names, the key is never in the repository, and (c) would break the release tags.
- [x] [Review][Patch] PC user name removed from every tracked file [docs/fork/STATUS.md:27, docs/fork/notes/2026-12-05-first-release-briefing.md:46]
- [x] [Review][Patch] README without PC folders or pointers to them [docs/fork/README.md:8,64]
- [x] [Review][Patch] Task 5 lists the two locations for the owner [docs/fork/MAINTENANCE.md:86]
- [x] [Review][Patch] Requirement reworded and checked by a script [tools/fork/check-public-pages.sh]
- [x] [Review][Patch] D21 and deferred-work wording [docs/fork/DECISIONS.md D21]
- [x] [Review][Patch] INV-4 traced; plan bookkeeping [this plan]

Rejected:
- "The README still mentions that a key and a backup exist" (low): the ticket keeps the key-safety advice, which needs the mention; no location is given.

## Result

2026-12-07. `tools/fork/check-public-pages.sh`: "Public pages OK", exit 0. The same patterns catch 4 lines of
the README as it was at 95eec788f and give 0 false positives on web links. Full suite: 1,490 tests, 0 failures.
Release notes and issues on GitHub were searched for the user name and PC paths: none. After the push the live
fork README was read back from GitHub (see the MAINTENANCE.md Log). No app code changed: no build, no phone check.

Open for the owner (review F7, D21): folder names stay on the working pages and in the public history;
recommended to leave them.
