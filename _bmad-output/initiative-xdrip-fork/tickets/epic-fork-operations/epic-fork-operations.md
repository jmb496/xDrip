---
type: epic
title: "The fork is built, tested, released and kept in step with upstream"
parent: initiative-xdrip-fork
covers: [CAP-1]
invariants: [INV-3, INV-4, INV-5, INV-6]
sources:
  - docs/fork/MAINTENANCE.md
  - docs/fork/DECISIONS.md
status: in-progress
refined: true
risk: medium
---

# The fork is built, tested, released and kept in step with upstream

## Description

Everything needed to run the fork as a dependable product: the toolchain, the build and signing
pipeline, the upstream release watcher and sync routine, the project location the owner can see and
back up, and the status tracking that lets a new Claude session continue without losing anything.

## Outcome

The owner gets a tested, signed fork release within about a week of each upstream release and can see
at any time what is done, what waits on them and what comes next.

## Invariants

- Binding: INV-3, INV-4, INV-5, INV-6 (see the initiative).

## Requirements

- **E01-REQ-01 — Reproducible build:** WHEN Claude runs the release script on a clean tagged commit, the script shall build, run the full unit suite, sign and verify the APK.
- **E01-REQ-02 — Dirty tree refused:** IF the working tree has uncommitted changes, THEN the release script shall refuse to build.
- **E01-REQ-03 — Upstream watch:** WHEN upstream publishes a release on the chosen channel, the watcher shall open a GitHub issue on the fork.
- **E01-REQ-04 — Sync routine:** WHEN Claude runs maintenance, Claude shall merge the upstream tag on a branch, re-check every `FORK:` hook, and run the full suite before merging to `master`.
- **E01-REQ-05 — Owner-visible project:** The project shall live in `D:\CodeProjects\xdrip` so the owner can open it and their backup copies it.
- **E01-REQ-06 — Fast builds:** WHEN Claude builds or tests, the build shall run from a Linux-side copy so it is not slowed by the D: drive.
- **E01-REQ-07 — Status survives context loss:** The project shall record done work, open owner questions and next steps in files a new session reads first.
- **E01-REQ-08 — Front page says it is a fork:** The fork's GitHub front page shall say at its top that this is a personal fork, list the fork's features and link to the fork's docs and releases; the repository's About line shall name the fork.
- **E01-REQ-09 — No PC details on the visitor pages:** The fork README and the note at the top of the root `README.md` shall contain no drive letter or folder path of the owner's PC, and no tracked file shall contain that PC's user name.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants |
| --- | --- | --- | --- |
| **1** | Toolchain and upstream baseline build | E01-REQ-01 | INV-4 |
| **2** | Working agreement and operating docs | E01-REQ-07 | INV-3 |
| **3** | Upstream watcher and sync routine | E01-REQ-03, E01-REQ-04 | INV-3, INV-4 |
| **4** | Signed release pipeline and first release | E01-REQ-01, E01-REQ-02 | INV-4, INV-5, INV-6 |
| **5** | Project on D: with Linux-side builds | E01-REQ-05, E01-REQ-06 | INV-5 |
| **6** | BMAD ticket tree and status board | E01-REQ-07 | |
| **7** | Owner switches the phone to the fork | | INV-6 |
| **8** | Owner backs up the signing key | | INV-6 |
| **9** | Release channel follows the owner's choice | E01-REQ-03 | |
| **10** | Alarm tests on an Android emulator | | INV-2 |
| **11** | Front-page note and About line for visitors | E01-REQ-08 | INV-3, INV-4 |
| **12** | Visitor pages without the owner's PC folders; no PC user name in any file | E01-REQ-09 | INV-4, INV-6 |

## Done when

- A fork release built by `tools/fork/build-release.sh` is installed on the owner's phone.
- The watcher has opened at least one issue and maintenance has turned it into a release.
- The signing key has a backup outside this PC.

## Boundaries

- Non-goal: editing upstream Gradle or CI files. The fork's tooling lives in `tools/fork/` and `.github/workflows/fork-*`.

## References

- parent — _bmad-output/initiative-xdrip-fork/initiative-xdrip-fork.md, section Capabilities
- maintenance — docs/fork/MAINTENANCE.md
