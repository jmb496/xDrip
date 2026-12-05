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
| Repo (WSL, fast builds) | `~/xdrip` (Linux filesystem; do not build from `/mnt/d`) |
| Remotes | `origin` = github.com/jmb496/xDrip, `upstream` = NightscoutFoundation/xDrip |
| Toolchain env | `source tools/fork/env.sh` (JDK 17 + Android SDK in `~/.local/toolchains`, `~/Android/Sdk`) |
| Signing key | `~/.xdrip-signing/` (keystore + `keystore.properties`) |
| Built APKs | `~/xdrip-releases/` |
| Build logs | `~/xdrip-logs/` |
| Fork overview | `docs/fork/README.md` |
| **Recurring maintenance tasks** | `docs/fork/MAINTENANCE.md` (**start here on any "maintenance" or "update" request**) |
| Every upstream-file change | `docs/fork/FORK-CHANGES.md` |
| Decisions + open questions | `docs/fork/DECISIONS.md` |
| Phone test checklist | `docs/fork/PHONE-TEST-CHECKLIST.md` |
| BMAD planning artifacts | `_bmad-output/` (BMAD v7 installed in `_bmad/`, skills in `.claude/skills/`) |
| Fork feature code | `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java` |
| Fork strings | `app/src/main/res/values/strings_fork.xml` |

## Commands

```bash
source tools/fork/env.sh
./gradlew --no-daemon assembleProdRelease testProdReleaseUnitTest   # what upstream CI runs (~6 min)
./gradlew --no-daemon :app:testProdReleaseUnitTest --tests '*AscendingOtherAlertsTest'   # one test class
tools/fork/sync-upstream.sh            # merge the newest upstream release tag (see MAINTENANCE.md)
tools/fork/build-release.sh            # clean build + full tests + sign -> ~/xdrip-releases/
```

## Workflow for new fork features

Use BMAD to plan: write a plan in `_bmad-output/plans/` using `.claude/skills/bmad-build/plan-template.md`
(intent, boundaries, I/O matrix, acceptance criteria), implement, run the full suite, get an independent
review of the diff (fresh subagent, given the code, not your conclusions), update `FORK-CHANGES.md`,
`DECISIONS.md`, and the phone checklist, then build a release. Raise a UX question to the owner only when
the plan has one.
