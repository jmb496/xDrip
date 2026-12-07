# Maintenance tasks

This file is the source of truth for every recurring task on this fork. Any Claude session asked to
"update", "sync", "do maintenance" or "check for a new version" starts here. Update the **Log** at the
bottom every time a task runs.

Where things are: the project is `D:\CodeProjects\xdrip` (`/mnt/d/CodeProjects/xdrip`); all git work
happens there. Gradle runs only through `tools/fork/gradle.sh` / `build-release.sh`, which build in the
Linux-side mirror `~/xdrip-build`. Each sync or release is also a ticket in the BMAD tree: add an entry
to `epic-fork-operations` ("Fork synced to upstream <tag>"), and keep `docs/fork/STATUS.md` current.

## Task 1: Sync with a new upstream release (when one appears, at most weekly)

Upstream publishes date-tagged builds (`2026.11.30` and so on) as GitHub releases. Most are marked
*Pre-release* ("Nightly"); occasionally one is marked *Latest*. **Policy: see "Release channel" in
`DECISIONS.md`.**

How we find out: the GitHub Actions workflow `.github/workflows/fork-upstream-watch.yml` runs daily and
opens an issue titled `Upstream release <tag> available` on github.com/jmb496/xDrip. The owner gets a
GitHub notification and asks Claude to run maintenance. You can also check by hand:
`gh release list -R NightscoutFoundation/xDrip --limit 5`.

Steps:
1. `cd /mnt/d/CodeProjects/xdrip && git status` must be clean, on `master`. Add the sync ticket.
2. `tools/fork/sync-upstream.sh [tag]` merges the tag (newest by default) on a branch `sync/<tag>`.
3. **On conflicts:** they will almost always be in a `// FORK:` hook line (or, in the root `README.md`, the
   fork's note at the top: keep upstream's text and put the note back as the first lines; the sync script
   says whether it is there). Use `FORK-CHANGES.md` to see
   what each hook does and re-apply it to the new upstream code. If upstream rewrote the surrounding
   logic so a hook no longer makes sense, stop and redesign (new story + plan in the BMAD tree) rather than
   forcing it.
4. Read the upstream changes touching alerts or notifications:
   `git log --oneline <old-tag>..<new-tag> -- app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AlertPlayer.java app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/Notifications.java app/src/main/java/com/eveningoutpost/dexdrip/services/MissedReadingService.java app/src/main/java/com/eveningoutpost/dexdrip/services/SnoozeOnNotificationDismissService.java`
   If any touch the code our hooks sit in, re-check that each hook still runs where intended.
5. Run the full suite: `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest`. All tests must
   pass, including `AscendingOtherAlertsTest`, whose canary test fails if upstream changed the glucose
   alerts' ascending formula (then update `AscendingOtherAlerts.volumeFrac` to match and note it in
   `DECISIONS.md`), and `AscendingShortDelayTest`, whose canary fails if the "Delay only 1 minute" hook in
   `AlertPlayer.VibrateNotifyMakeNoise` is no longer right after upstream's volume formula and right before
   its limits (then put the hook back there as `FORK-CHANGES.md` describes; never loosen the test).
5b. Run `bmad-code-review` (thorough, non-interactive) on the merged upstream diff
   (`git diff <master-before> sync/<tag>`), with the sync ticket's plan as the plan file (D16). Fix or record
   every finding before merging; guard alarm-relevant upstream changes with fork-only tests.
5c. If any upstream change touches alert, snooze, notification or sound behaviour, re-check the matching
   parts of `ALERTS-GUIDE.md` (its intro names the commit each part was checked at) and update them in the
   same sync ticket. The owner relies on that guide.
6. Merge into `master` (`git checkout master && git merge --no-ff sync/<tag>`), push `master` and the
   fork tag (Task 2 creates it).
7. Do Task 2 (release build). Close the watch issue with a comment linking the release.
8. Tell the owner, in a few plain lines: what changed upstream that they might notice, whether the phone
   checklist is needed (it is after **any** change to alert, notification or sound code, upstream or
   fork), and where to download.

## Task 2: Build and publish a release

1. Tag first: `git tag -a fork-<upstream-tag>[-N] -m "..." && git push origin master fork-<...>`. Then
   `tools/fork/build-release.sh fork-<...>`: refuses a dirty tree or a non-annotated tag, builds `prodRelease` at the tag from a clean state,
   runs the full suite, signs with the fork key, verifies the signature, and writes
   `releases/xdrip-fork-<upstream-tag>-<sha>.apk` plus `.sha256` (in the project on D:, git-ignored).
   It builds the exact committed state in the mirror, so uncommitted edits can never reach a release.
   It prints the app's version name, which must start with the tag (Obtainium matches on it).
2. If the build fails, fix on master, delete the unpublished tag (`git tag -d`, `git push origin :refs/tags/<tag>`), re-tag.
3. Publish as **Latest**, not pre-release (the owner updates with Obtainium):
   `gh release create fork-<...> <apk> <apk>.sha256 --repo jmb496/xDrip --latest --title "..." --notes "..."`.
   Notes: upstream tag, fork features included, whether the phone checklist is required. No folder
   locations or user name of the owner's PC in release notes (D21).
   If the release adds, removes or changes a fork feature, the note at the top of the root `README.md` must
   already say so (FORK-CHANGES.md, "The GitHub front page").
4. Optionally send the APK to the owner directly as well.

## Task 3: Phone alarm check (owner, after any alert-related change)

`PHONE-TEST-CHECKLIST.md`. Remind the owner; record their result in the Log.

## Task 4: Keep the toolchain working

- `tools/fork/env.sh` points at JDK 17 and `~/Android/Sdk`. If upstream raises `compileSdk` or
  the Gradle plugin needs a newer JDK, install the missing piece with
  `tools/fork/setup-toolchain.sh` (edit the versions there first) and note it in the Log.
- If a sync fails only because of the toolchain, fix the toolchain; do not change upstream build files.

## Task 5: Signing key safety (check once per release)

- `cmp ~/.xdrip-signing/xdrip-fork.jks /mnt/d/CodeProjects/xdrip-signing-backup/xdrip-fork.jks` (and the
  same for `keystore.properties`) must report no difference. The D: copy is the owner's chosen backup (D13).

- `~/.xdrip-signing/xdrip-fork.jks` and `keystore.properties` must exist. The owner was asked to keep a
  backup copy outside this PC as well.
- Where the two copies are, for the owner (the fork README no longer says, D21):
  - **The key:** in Windows Explorer open `\\wsl.localhost\Ubuntu\home`, open the one folder inside it,
    then `.xdrip-signing`.
  - **The backup:** `D:\CodeProjects\xdrip-signing-backup`. If the key is ever lost, every future
  build needs a different key, so the owner must export settings, uninstall, install, and re-import.
  Avoid that at all costs.

## Task 6: Keep BMAD current (optional, quarterly)

`npx bmad-method status -d /mnt/d/CodeProjects/xdrip`. Note `_bmad/method/` and `_bmad/scripts/` are
git-ignored by BMAD's installer, so they exist only in this folder (backed up with D:); a fresh clone
needs `npx bmad-method install`. Update only if something is broken; BMAD is planning tooling and
not part of the app.

## Task 7: Virtual phone check (Claude, optional, falling fast only so far)

`docs/fork/EMULATOR.md`. `tools/fork/emulator.sh` runs a virtual Android phone on this PC, installs a fork
APK and plays a forced falling fast alert, so Claude can read the alarm volume the real app sets. Run it
after `build-release.sh` and before asking the owner for the phone check, when a change touches falling fast
or the shared ramp. It is an extra check: it does not replace the owner's phone check (Task 3) and is not a
release step (D22). Stop it when done (`tools/fork/emulator.sh stop`). A new PC needs
`tools/fork/emulator.sh setup` once and the owner's one-time `kvm` command (`setup-toolchain.sh` does not
install the emulator).

## Known things to watch

- **Time since last reading in the notification** (upstream discussion #4880): fixed upstream in #4884,
  included since `fork-2026.12.05`. If a later upstream sync brings back `setShowWhen(false)` in
  `XdripNotification.java`, flag it to the owner.
- Upstream is actively reworking alert sound code (priority system, notification channels). Sync
  conflicts in `AlertPlayer.java` / `Notifications.java` are the most likely ones.

## Log

| Date | Task | Result |
|---|---|---|
| 2026-12-05 | Setup | Fork created from upstream `master` at `2026.11.30`. Toolchain installed. Baseline upstream build: 1363 tests passed. |
| 2026-12-05 | Feature + Task 2 | Ascending volume for missed reading / falling fast (plan 01). Independent review: 6 issues fixed (DECISIONS D9). Clean build: 1387 tests, 0 failures. Released `fork-2026.11.30` (APK `xdrip-fork-2026.11.30-1a4fc2dbe.apk`, cert SHA-256 a1019999…1f3814). Phone checklist: **pending owner**. Open questions Q1, Q2 in DECISIONS.md. |
| 2026-12-05 | Move + tracking | Project moved to `D:\CodeProjects\xdrip`; builds via mirror `~/xdrip-build` (D10). Full suite from new location: 1387 tests, 0 failures. BMAD ticket tree + `STATUS.md` added (D11). |
| 2026-12-05 | BMAD review + fix + Task 2 | BMAD code review of the ramp (story 2.3): 18 real findings, none high. Fixed in story 2.5 via `bmad-build-auto` (D12). Clean release build: 1410 tests, 0 failures. Released `fork-2026.11.30-2` (APK `xdrip-fork-2026.11.30-8eb6a52fe.apk`, same cert a1019999…1f3814). `fork-2026.11.30` marked "do not install". Phone checklist: **pending owner** (on -2). |
| 2026-12-05 | Task 5 + Task 2 | Owner chose key backup at `D:\CodeProjects\xdrip-signing-backup` (D13); copies verified identical. Release script now builds from an annotated fork tag; `fork-2026.11.30-2` rebuilt from the same commit (1410 tests, 0 failures) so its version is `fork-2026.11.30-2-2026.12.05`; asset replaced (sha256 5b1eb7de…6e2b) and release set to Latest for Obtainium. |
| 2026-12-05 | Story 4.1, 2.6 + Task 2 + Task 5 | Alerts guide written (4.1). Guide review found the shared other-alert swipe action could stop the falling fast ramp (D14); fixed in story 2.6. Released `fork-2026.11.30-3` (1416 tests, 0 failures, version `fork-2026.11.30-3-2026.12.05`, Latest). Key backup on D: matches. Phone checklist: **pending owner** (on -3). |
| 2026-12-06 | Planning (story 3.1) | Upstream nightly `2026.12.05` contains the #4880 fix (#4884). No FORK-hook files changed upstream. Story 3.1 unblocked; sync + release `fork-2026.12.05` is the next session's first job (owner request, D15). Owner advised to install that build instead of -3 if not switched yet. |
| 2026-12-06 | Task 1 + Task 2 + Task 5 (story 3.1) | Synced upstream nightly `2026.12.05` (clean merge, 13 files, no FORK hook files; only alert/notification change is #4884, the notification time-since fix). Full suite: 1437 tests, 0 failures. Released `fork-2026.12.05` (APK `xdrip-fork-2026.12.05-9f3f495e5.apk`, same cert a1019999…1f3814, version `fork-2026.12.05-2026.12.06`, Latest); `-3` retitled replaced. No watcher issue open. Key backup on D: matches. Phone checklist: **pending owner** (on 2026.12.05). |
| 2026-12-06 | Review (story 3.1) | Thorough `bmad-code-review` of the 2026.12.05 merge, done after release at the owner's prompt; Task 1 now includes it (step 5b, D16). No alarm made quieter or later. Added `XdripNotificationTimeTest` (checked against the old bug) and `SnoozeActivityIndefiniteConfirmTest`; checklist A3/A5. Full suite 1443 tests, 0 failures. Test-only change, so `fork-2026.12.05` stays the release. Q3 (report upstream bug) to the owner. |
| 2026-12-06 | Story 4.1 closed | Owner read the alerts guide on the phone ("Makes sense"); 4.1 done. |
| 2026-12-06 | Owner answers (D17) | Q2: keep the falling fast delay (2.4 done). Q1: nightlies, at most weekly (1.9 done, watcher unchanged). Q3: don't report upstream (3.2 dropped). |
| 2026-12-06 | Board tidy | 1.5 and 1.6 done (verified this session); 4.2 blocked on the owner's settings export; 2.2 reason names A3/A5; STATUS.md matches `tickets.py next`. |
| 2026-12-06 | Story 4.2 | Owner shared settings export (kept out of the repo, D18). ALERTS-GUIDE.md section 8 written; BMAD review (quick + code fact-check) found 13 issues, all fixed. Built; waiting for the owner to confirm it matches the phone. |
| 2026-12-06 | Story 1.7 support | Owner saw Android's low-targetSdk warning while installing via Obtainium; expected (upstream targetSdk 26). README updated. |
| 2026-12-06 | Story 1.7 | Owner installed fork-2026.12.05 with Obtainium; phone checklist (2.2) in progress. |
| 2026-12-06 | Docs sweep | ALERTS-GUIDE: commit note + snooze confirmation (2026.12.05); MAINTENANCE Task 1 step 5c (re-check the guide after alert changes, closes the 4.1 deferred item); README example version; STATUS refreshed; first-release briefing archived. |
| 2026-12-06 | Story 5.1 (build + review) | New switch **Delay only 1 minute** (D19, owner request): low/high alerts sound after 1 minute instead of 3; off by default. Built with BMAD (`bmad-build-auto`), reviewed with `bmad-code-review` in three passes (56 raw findings, none high; 47 fixed, 2 deferred, 7 rejected). Review added: a quiet ramp step never replaces another alert's sound. Full suite: 1,490 tests, 0 failures. Upstream `BlueReaderTest` failed once in an early run and passed since (deferred-work.md). |
| 2026-12-06 | Task 2 + Task 5 (story 5.1) | Released `fork-2026.12.05-2` at 3567b6e2d from a clean tree: 1,490 tests, 0 failures; signed with the fork key (same certificate as `fork-2026.12.05`); published as Latest with APK and checksum; older release retitled. Key backup compared: identical. Phone check required for the new switch: checklist section E (owner). |
| 2026-12-06 | Story 5.1, 1.7 (owner) | Owner updated the phone to `fork-2026.12.05-2` with Obtainium: "i installed and it seems to be working well so far". First Obtainium update, so the signing key and update path work. Not yet a checklist result: 5.1 stays built until section E is reported, 2.2 until sections A to D. STATUS.md, README example version and the ticket notes updated. |
| 2026-12-06 | Story 1.11 | Owner asked for a note on the GitHub front page; wording approved by the owner (D20). Note added above upstream's `README.md` text (listed in FORK-CHANGES.md), About line and link set with `gh repo edit`. `sync-upstream.sh` now reports whether the note is still on line 1. BMAD code review, four reviewers: 32 raw findings, none high; 23 fixed, 1 open owner question (say that the download link below the note is official xDrip's? recommended no), 1 deferred, 5 rejected. Full suite 1,490 tests, 0 failures. No app change: no release, no phone check. Live page and About line read back from GitHub. |
| 2026-12-07 | Story 1.12 | Owner: "probably don't want to mention things on my pc in the readme" (D21). Fork README: local `releases/` sentence, key folder, backup folder and pointers to them removed; key-safety advice kept. PC user name removed from every tracked file (`STATUS.md`, emulator ticket, archived briefing, one old review file). Task 5 now lists where the key and backup are for the owner. New `tools/fork/check-public-pages.sh` (run by `sync-upstream.sh`, required at workflow step 5). BMAD code review, four reviewers: 32 raw findings, none high; 27 fixed, 1 open owner question (folder names on the working pages and in the public history: recommended to leave), 1 rejected. Full suite 1,490 tests, 0 failures. No app change: no release, no phone check. Live fork README read back from GitHub: no PC paths. |
| 2026-12-07 | Status check (owner request) | Owner: "please ensure documentation and status is current". Checked: `master` = `origin/master`, tree clean; `$T next` matches STATUS.md; `$T trace` clean; `check-public-pages.sh` passes; newest release `fork-2026.12.05-2` is Latest; About line and front-page note live; no open upstream-watch issue. One gap fixed: the two optional owner questions from D20 and D21 were not in DECISIONS.md "Open questions" or on STATUS.md; now listed as Q4 and Q5 (block nothing). No app change, no build. |
| 2026-12-07 | Story 1.10 (spike) | Owner ran the one-time `kvm` command. Virtual Android 14 phone set up (`tools/fork/emulator.sh`, `docs/fork/EMULATOR.md`, D22). Released APK `fork-2026.12.05-2` installed on it (checksum verified) and a falling fast alert forced with made-up readings. Alarm volume steps of 7: stock 3-minute delay = no sound at minutes 0 to 2, then step 2, 4, 7; with **Delay only 1 minute** = step 2 at minute 1, 4 at 2, 7 from 3 (also read from Android itself); fork switch off = one sound at the phone's own volume, no replay (official behaviour). Replays 60 s apart; volume put back after each sound. Learned: 33% and 67% round down to steps 2 and 4 (29%, 57%), official xDrip's own rounding. Limits: no speaker (nobody hears it), no vibration, low/high and missed reading not covered. BMAD review (4 reviewers): one high finding, the script could have acted on a real phone plugged into the PC; fixed before commit, every command now names the virtual phone. Full suite 1,490 tests, 0 failures. Not a release step; the owner's checklist is unchanged. No app change, no build. |
| 2026-12-07 | Owner answer Q6 + status check | Owner: "I don't need to see the virtual phone" and "please update documentation and status to current". Recorded on ticket 1.10 and in D22: the virtual phone stays hidden and silent. Q6 removed from the open questions (two optional ones left, Q4 and Q5); `STATUS.md` and `EMULATOR.md` updated. Checked: `$T next` matches STATUS.md (ready: none; waiting on the owner: 5.1, 2.2, 4.2); `$T trace` clean; `check-public-pages.sh` passes; `fork-2026.12.05-2` is Latest; newest upstream tag `2026.12.05` is already merged; no open issue; virtual phone stopped. Docs and ticket notes only: no app, test or script file changed since the 1,490-test run for story 1.10, so no new test run, no build, no phone check. |
