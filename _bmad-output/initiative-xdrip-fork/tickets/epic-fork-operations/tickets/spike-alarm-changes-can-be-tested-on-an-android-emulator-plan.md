---
title: "Alarm changes can be tested on an Android emulator"
type: chore
ticket: 10
created: '2026-12-07'
status: done
baseline_revision: '087c8b1f69e996264f8527934d2c580f527c30fa'
route: oneshot
route_source: auto
risk: low
review: thorough
review_source: pinned
lenses_ran: [blind-hunter, edge-case-hunter, verification-gap, intent-alignment]
review_loop_iteration: 0
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** INV-2

**Problem:** Claude can only check alarm volumes with unit tests. Alarms that cannot be triggered safely on the
owner's real data, such as falling fast, are never played on a device before the owner's phone check.

**Approach:** A spike. Run an Android emulator on this PC (the owner gave the account the `kvm` permission on
2026-12-07), install a signed fork release on it, feed it made-up glucose readings, and find out whether a
forced falling fast alert plays and ramps up. Keep what works as a fork-only script and a short page saying
what the emulator can and cannot show. Success signal: an emulator boots, runs the fork, and a forced falling
fast alert ramps up, observed on the device.

Decisions (Claude, under the working agreement):
- The emulator is an extra check for Claude. It never replaces the owner's phone checklist and never gates a
  release until a later story decides so.
- No app code changes. The spike touches only `tools/fork/`, `docs/fork/` and the ticket tree.
- The made-up readings go only to the emulator. Nothing is sent to the owner's phone, Dexcom or Nightscout.

</frozen-after-approval>

## Implementation Notes

Oneshot route: no app code, one fork-only script and docs; the work is finding out what the emulator can do,
which cannot be handed to a coding subagent blind. Plan approved by Claude under the working agreement in
`CLAUDE.md` (the owner does not review plans).

- 2026-12-07 Owner ran `sudo usermod -aG kvm $USER`; `/dev/kvm` usable through `sg kvm` without restarting.
- Installed SDK packages `emulator` (37.3.10) and `system-images;android-34;google_apis;x86_64`; AVD
  `xdrip-fork` (Pixel 5 profile). Boots headless in about 30 s. `google_apis` image chosen so `adb root` works.
- Released APK `releases/xdrip-fork-2026.12.05-3567b6e2d.apk` (= `fork-2026.12.05-2`), checksum verified,
  installed unchanged. No debug build, no app change.
- Readings: upstream's `NS_EMULATOR` broadcast (`NSEmulatorReceiver`, registered in `xdrip.java`), data
  source pref `dex_collection_method` = `NSEmulator`. Back-dated readings are accepted.
- Surprises: (1) `Notifications.start()` is rate-limited to once per 10 s, so four readings sent 2 s apart
  ran the alert check only on the first; (2) a reading 110 s after the previous one is dropped as a
  duplicate (`readingNearTimeStamp`). Both are upstream behaviour; `emulator.sh falling` allows for them.
- Settings: prefs XML edited as root with the app stopped. Low/high alerts are rows in the app database
  (`AlertType`), not prefs, and a fresh install has `bg_notifications` false: not covered by this spike.
- Emulator runs with `-no-audio` so alarms never play on the owner's PC. Evidence is the app's log:
  ramp step, `playFile: called`, `Adjusted volume to: N` (STREAM_ALARM, max 7), restore after ~2.5 s.
- Results (three runs, fresh install each, falling fast forced with 220/190/160/130):
  - fork switch on, `delay_ascending_3min` on: minutes 0-2 volume 0.0 (no playFile), minute 3 0.333 → step 2,
    minute 4 0.667 → step 4, minute 5 and 6 1.0 → step 7. Replays exactly 60 s apart.
  - plus `fork_delay_ascending_1min`: minute 0 0.0, minute 1 0.333 → 2, minute 2 0.667 → 4, minutes 3, 4 1.0 → 7.
  - fork switch off: `reraiseSec = 21474` (stock one-shot), one `playFile`, no replay in 150 s.
- "Audibly" in the ticket's verify line: nobody heard it. What was observed is the volume the app set and
  that playback started and ended. Recorded as a limit in `docs/fork/EMULATOR.md` and D22.
- Files: `tools/fork/emulator.sh` (new), `docs/fork/EMULATOR.md` (new), `docs/fork/MAINTENANCE.md` (Task 7,
  Log), `docs/fork/DECISIONS.md` (D22), `CLAUDE.md` (two pointer lines), `docs/fork/STATUS.md`.

- After the review (same day): `emulator.sh` rewritten. Every adb call names `emulator-5554` and checks it is
  the `xdrip-fork` AVD; `watch` reads Android's own alarm volume (`dumpsys audio`, STREAM_ALARM); `install`
  sets a known starting alarm volume (6, or `START_VOLUME`); `falling` and `bg` fail loudly on a dropped or
  refused reading. Two more runs with the final script:
  - switch off, starting volume 3: `before playing volumeBeforeAlert 3 volumeForThisAlert 3`, one sound, so
    stock falling fast plays at the phone's own alarm volume (6 → 6 in the earlier run).
  - ramp + Delay only 1 minute, `watch` transcript (Android's volume, not the app's log):
    `07:37:06 6`, `07:38:22 2`, `07:38:25 6`, `07:39:22 4`, `07:39:25 6`, `07:40:22 7`, `07:40:25 6`,
    `07:41:22 7`, `07:41:25 6`; app log minute 1 → 0.333, minute 2 → 0.667, minutes 3, 4 → 1.0.
- 33% and 67% become steps 2 and 4 of 7 (29%, 57%): upstream's `(int) (maxVolume * volumeFrac)`. Not a fork
  change; recorded in D22, `EMULATOR.md` and `deferred-work.md` (one sentence for the alerts guide).
- Deviation from the frozen "touches only `tools/fork/`, `docs/fork/` and the ticket tree": two pointer
  lines were added to the root `CLAUDE.md` so the next session finds the script. No app file changed.
- `type: chore` here because the plan template has no `spike` type; the ticket entry stays `type = "spike"`.
- Full suite (INV-4): 1,490 tests, 0 failures, before the review fixes (`~/xdrip-logs/story1.10-full.log`)
  and again on the final files (`~/xdrip-logs/story1.10-full-2.log`).

## Review Triage Log

BMAD code review, thorough, non-interactive, 2026-12-07. Lenses: blind-hunter (18), edge-case-hunter (30),
verification-gap (5), intent-alignment (10): 63 raw → 27 after merging. Verdicts: 1 high, 8 medium, 17 low,
1 false. No lens failed.

| F | Verdict | Finding (lenses) | Route and outcome |
|---|---|---|---|
| F1 | high | No adb call named the emulator: with a real phone on adb, `install` would uninstall xDrip from it, `prefs` would stop it, readings would be broadcast to it (all four) | patch: `adb -s emulator-5554` everywhere, `need_emulator` checks state and AVD name. No real phone was connected during the runs |
| F2 | medium | `setup` exits on `yes`' broken pipe under `pipefail`, before creating the AVD (blind, edge) | patch: `pipefail` off around that line |
| F3 | medium | Script printed success without checking: "sent" for dropped readings, "Settings changed" with no read-back, "should fire now", "stopped" (verification, blind, edge) | patch: dropped/refused readings fail, settings read back, `falling` checks the alert fired, `stop` waits and checks |
| F4 | low | `start` failed silently on timeout, mis-handled a still-booting emulator, could hang after `adb root` (verification, blind, edge) | patch: explicit FAIL lines, boot wait always runs, root checked with a timeout |
| F5 | medium | Default APK could be a `REPLACED-do-not-install` file; checksum skipped silently; missing APK noticed after uninstall (intent, verification, blind, edge) | patch: glob `xdrip-fork-*.apk`, NOTE when unverified, existence check first |
| F6 | medium | Docs said "33% (step 2)", "67% (step 4)"; the steps are 29% and 57% (upstream truncation) (blind) | patch: docs give steps and say so; guide sentence deferred |
| F7 | medium | Evidence was the app's own log after its `setStreamVolume` call, and the starting volume was uncontrolled (intent, blind) | patch: `watch` reads Android's volume; `install` sets it; run repeated |
| F8 | medium | "Runs without sound" holds only if this script booted the emulator (verification) | patch: NOTE when one is already running; docs say so |
| F9 | low | `falling` only valid after a fresh install; duplicate and recent-points rules described loosely (blind, edge) | patch: fails with the reason; rules stated (4 minutes, 26 minutes, 10 seconds) |
| F10 | low | `log` exited 1 when empty; ring buffer could wrap (verification, blind, edge) | patch: message instead; buffer 16M |
| F11 | low | Usage printed `set -euo pipefail`, failed from another folder; `bg`/`prefs` without arguments (blind, edge) | patch |
| F12 | low | `prefs`: no spec validation before force-stop, temp file leak, `.bak` restore, hidden chown errors, silent launch failure (blind, edge) | patch |
| F13 | medium | D22 pointed to a `deferred-work.md` entry that did not exist; `STATUS.md` still asked the owner for the `kvm` command (all four) | patch: both updated in this change |
| F14 | medium | Verify line says "audibly"; nobody heard it and the line was not renegotiated (intent, verification, blind) | patch: dated decision in the ticket entry and D22; Android's volume read back; hearing it is Q6 |
| F15 | low | Optional owner choice (window with sound) not listed as an open question (intent, blind) | decision_needed, recorded as Q6 (optional, blocks nothing; recommended: leave hidden) |
| F16 | low | Wording broader than what was shown: falling fast only (intent, blind) | patch: `CLAUDE.md`, Task 7, `EMULATOR.md` |
| F17 | low | Plan Verification was a placeholder; scope line vs `CLAUDE.md`; `chore` vs `spike` (intent, blind, edge) | patch: Verification rewritten; deviations noted above |
| F18 | low | Doc gaps: commands for the other two runs, 150 s limit, minute 6, new-PC setup, when to run, README row (blind) | patch |
| F19 | low | INV-2 traced but no fallback case played on the emulator (intent) | rejected: INV-2 binds the spike as a constraint (no app change, never a gate); fallbacks stay covered by unit tests |
| F20 | low | Settings written as root, screens not exercised; vibration unchecked (intent) | defer: `deferred-work.md`; the phone checklist covers both |
| F21 | low | Evidence narrated, no transcript (intent) | patch: `watch` transcript in the notes above |
| F22 | low | `$CMD` unquoted if the SDK path had a space; fixed memory and cores (blind, edge) | rejected: the SDK path is fixed by `env.sh`; this PC has 31 GB and 16 cores |
| F23 | low | Emulator version not pinned (blind) | rejected: the tool is not a gate; `setup` installs the current one |
| F24 | low | `log` filter not tied to the app's process; listed `VibrateNotify` though vibration is not shown (blind) | patch (line dropped); process filter rejected, a restart would lose lines |
| F25 | false | `adb devices \| grep -q` could misread under `pipefail` (blind) | not reproduced; that line is gone anyway (`adb get-state`) |
| F26 | low | Another alert check within 10 s could swallow the fourth reading's check (edge) | patch: `falling` fails and says to send one more reading |
| F27 | low | `stop` then `start` is not a fresh phone (edge) | patch: docs say run `install` before every run |

## Code Review

- Result: 1 high, fixed before commit; nothing left open in the script. One optional owner question (Q6; answered 2026-12-07: it stays hidden and silent).
- Deferred: low/high and missed reading on the virtual phone; one sentence on rounding for the alerts guide;
  screens and vibration stay with the phone checklist.
- INV-2: no app code changed. The emulator is an extra check, never a gate, and never moves an owner-wait
  ticket to done.

## Verification

**Commands** (the virtual phone, about 8 minutes; run 2026-12-07 with the results above):
- `tools/fork/emulator.sh start` -- expected: "Virtual phone is up (Android 14)."
- `tools/fork/emulator.sh install` -- expected: "Installed versionName=fork-…", checksum verified.
- `tools/fork/emulator.sh prefs dex_collection_method:string:NSEmulator falling_alert:boolean:true other_alerts_override_silent:boolean:true fork_ascending_bg_fall_alert:boolean:true fork_delay_ascending_1min:boolean:true` -- expected: "Settings changed and read back".
- `tools/fork/emulator.sh falling` then `tools/fork/emulator.sh watch 290` -- expected: "Falling fast fired"; alarm volume 2, 4, 7, 7 one minute apart, back to 6 between.
- `tools/fork/emulator.sh stop` -- expected: "Virtual phone stopped."
- `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest` -- expected: 0 failures (INV-4).
- `tools/fork/check-public-pages.sh` -- expected: OK.
- `uv run -q _bmad/method/scripts/tickets.py --project-root . trace` -- expected: `clean: true`.
