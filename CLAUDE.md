# CLAUDE.md: xDrip fork (jmb496/xDrip)

This is a personal fork of [NightscoutFoundation/xDrip](https://github.com/NightscoutFoundation/xDrip).
It runs on a parent's phone to follow a child's Dexcom readings through **Dexcom Share** and raise
glucose alarms. **This app is safety-critical. A bug can mean a missed hypo alarm.**

## Working agreement with the owner (read first)

- **Claude builds, tests, merges and documents. The owner does not review code.**
- Ask the owner **only** about user-experience questions: how an alert should sound, look or behave,
  or a choice that changes what they will see or hear. Decide everything technical yourself, record the
  decision in `docs/fork/DECISIONS.md`, and keep going.
- The owner **does** run the on-phone alarm checklist (`docs/fork/PHONE-TEST-CHECKLIST.md`) before
  relying on a new build. That is the only manual step. Tell them when a build needs it.
- Keep explanations short and in plain language. The owner is not a developer.

## Safety rules (never break these)

1. **Fork features are off by default.** With every fork switch off, the app must behave exactly like
   upstream. Each feature has its own switch.
2. **Never make an alarm quieter or later than upstream would in a way the owner did not choose.**
   When a feature cannot work as designed (for example, a repeat interval too long to ramp), fall back
   to stock behaviour, never to silence.
3. **Keep upstream files almost untouched.** Fork logic lives in fork-only files. Upstream files get
   only one-line hooks marked `// FORK:` (or `<!-- FORK: -->`). Every hook is listed in
   `docs/fork/FORK-CHANGES.md`; update that file in the same commit as any hook change.
4. **Full unit-test suite must pass** (`testProdReleaseUnitTest`, same as upstream CI) before any
   commit to `master` and before any release. Never skip, disable or loosen an upstream test.
5. **Never ship a build that was not compiled and tested from a clean tree at a tagged commit.**
6. The signing key in `~/.xdrip-signing/` is irreplaceable. Never commit it, print its password, or
   move it. Losing it forces the owner to uninstall and reinstall the app.

## Where things are

| What | Where |
|---|---|
| **Project (source of truth)** | `D:\CodeProjects\xdrip` = `/mnt/d/CodeProjects/xdrip`. The owner sees and backs up this folder. All edits, git and docs happen here. |
| Build mirror | `~/xdrip-build` (Linux side, fast). Overwritten by `tools/fork/mirror.sh`; never edit there; it cannot push. Never run `./gradlew` on D: directly (several times slower). |
| Remotes | `origin` = github.com/jmb496/xDrip, `upstream` = NightscoutFoundation/xDrip |
| Toolchain env | `source tools/fork/env.sh` (JDK 17 + Android SDK in `~/.local/toolchains`, `~/Android/Sdk`) |
| Signing key | `~/.xdrip-signing/` (keystore + `keystore.properties`) |
| Built APKs | `releases/` in the project (ignored by git) and attached to GitHub releases |
| Build logs | `~/xdrip-logs/` |
| **Status board (read first)** | `docs/fork/STATUS.md`: done, waiting on the owner, next up. Plain language. |
| **BMAD ticket tree** | `_bmad-output/initiative-xdrip-fork/` (initiative → epics → stories + plans). Source of truth for work status. |
| Fork overview | `docs/fork/README.md` (linked from the GitHub front page: no folders of the owner's PC there or in the note at the top of the root `README.md`; the PC's user name in no file at all, D21) |
| **Recurring maintenance tasks** | `docs/fork/MAINTENANCE.md` (**start here on any "maintenance" or "update" request**) |
| Every upstream-file change | `docs/fork/FORK-CHANGES.md` |
| Decisions + open questions | `docs/fork/DECISIONS.md` |
| Phone test checklist | `docs/fork/PHONE-TEST-CHECKLIST.md` |
| Virtual phone (Claude's extra check, falling fast only so far) | `docs/fork/EMULATOR.md`, `tools/fork/emulator.sh`. Never replaces the owner's checklist, not a release step (D22) |
| BMAD install | `_bmad/` (v7; `_bmad/method` and `_bmad/scripts` are git-ignored, so a fresh clone needs `npx bmad-method install`), skills in `.claude/skills/` |
| Fork feature code | `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java` (ascending volume for other alerts), `AscendingShortDelay.java` beside it ("Delay only 1 minute") |
| Fork strings | `app/src/main/res/values/strings_fork.xml` |

## Commands

Run from `/mnt/d/CodeProjects/xdrip`. Gradle always goes through `tools/fork/gradle.sh`, which copies the
working tree to the Linux-side mirror and builds there.

```bash
tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest   # what upstream CI runs (~6 min)
tools/fork/gradle.sh :app:testProdReleaseUnitTest --tests '*AscendingOtherAlertsTest'   # one test class
tools/fork/sync-upstream.sh            # merge the newest upstream release tag (see MAINTENANCE.md)
tools/fork/build-release.sh            # exact commit, clean mirror, full tests, sign -> releases/
tools/fork/emulator.sh start           # virtual phone (then install, prefs, falling, watch, log, stop): EMULATOR.md
T="uv run -q _bmad/method/scripts/tickets.py --project-root ."
$T next                                # BMAD board: ready, in progress, blocked (and why)
$T status                              # every ticket with its status
$T trace                               # requirement -> story -> plan coverage check
```

## Start of every session

1. Read `docs/fork/STATUS.md`, then run `$T next`. They must agree; if not, the ticket tree wins, fix STATUS.md.
2. If the owner's message answers a blocked ticket (an owner question, a checklist result), record it:
   dated `Decision:` in the ticket or epic Notes and in `DECISIONS.md`, remove the entry's `unknown`, or
   `$T mark <ref> <status>` to clear a block. Then continue the work it unblocks.
3. Before ending a session: every change has a ticket, plan statuses are current, `STATUS.md` matches
   `$T next`, the `MAINTENANCE.md` Log has an entry, and everything is committed and pushed.

## Workflow for every change (BMAD)

Every change, including upstream syncs and doc-only work, is a ticket in the BMAD tree before work starts.

1. **Ticket** (BMAD `bmad-agent-po`, "Sofia"): add a `[[entry]]` to the right epic's `tickets/tickets.toml`
   (or a new epic). Requirements as EARS lines in the epic (`E0N-REQ-xx`), binding `INV-N` from the
   initiative. An owner UX question goes in the entry's `unknown` (it blocks the ticket) and in
   `DECISIONS.md` Open questions. Never invent the answer.
2. **Build** (BMAD `bmad-build`, or `bmad-build-auto` when unattended): render the skill with
   `uv run --no-cache _bmad/scripts/render_skill.py --project-root . --skill .claude/skills/bmad-build --require-version 2`
   and follow it. The plan file sits beside the story (`story-<slug>-plan.md`, `ticket:` = entry id) and
   carries a `**Traces:**` line with every REQ/INV id it implements.
3. **Test**: unit tests for every row of the plan's I/O matrix; the story's Verification table names
   each test. Full suite green via `tools/fork/gradle.sh` (INV-4).
4. **Review** (BMAD `bmad-code-review`, thorough, non-interactive) on the diff. Record findings and their
   outcome in the plan's Review Triage Log. Safety-relevant findings also go in `DECISIONS.md`.
5. **Validate**: `$T trace` shows no gaps; update `FORK-CHANGES.md`, `DECISIONS.md`, the phone checklist,
   and, when a fork feature is added, removed, renamed or changed in what it does or its default, the feature
   list in `docs/fork/README.md` and the note at the top of the root `README.md` (D20; new wording there is
   shown to the owner first). `tools/fork/check-public-pages.sh` must pass (D21).
6. **Release** (MAINTENANCE.md Task 2) when the change affects the app. Plan status `built`; the owner's
   checklist result moves it to `done` (`$T mark <ref> done`).
7. **Close an epic** with `bmad-retrospective` once all its stories are done.
