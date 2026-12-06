---
title: "The guide explains what the owner's own settings do"
type: chore
ticket: '2'
created: '2026-12-06'
status: built
baseline_revision: 'e70c9a8fedb0d5fe42cbb21f2ba1560cb51b9f23'
route: oneshot
route_source: auto
risk: low
review: quick
review_source: pinned
lenses_ran: [quick, code-fact-check]
review_loop_iteration: 0
context: ['docs/fork/ALERTS-GUIDE.md']
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** E04-REQ-06

**Problem:** The owner shared the settings export from official xDrip on their phone (2026-12-06). The
guide explains settings in general but not what *their* alerts will do, and which of their choices might
surprise them.

**Approach:** Add a section 8 to `docs/fork/ALERTS-GUIDE.md`, "Your settings", built from the export and
checked against the fork's code: one plain-language block per alert they have on (low, high, missed reading,
falling fast) with a minute-by-minute picture, the alerts that are off, the general settings that change
what they hear, and "worth knowing" notes. It also says what changes after switching to the fork (fork
switches start off; turn off automatic updates).

**Always:** No secrets or identifying data in the repo: never the Dexcom Share user name, password, sync
key, or the child's name (the repo is public). The export file itself never enters the repo. Statements
trace to code (E04-REQ-04 style). Describe, don't change: no setting or code change; anything the owner may
want to change is phrased as an option with its menu path.

</frozen-after-approval>

## Implementation Notes

Oneshot: one new documentation section (~100 lines) in one existing file, no code. Settings read from the
owner's export (kept outside the repo, in Claude's upload folder). Code facts checked this session:
`Notifications.OtherAlert` (falling fast sound/override/vibrate inheritance), `AlertPlayer.triggerSoundAndVibration`
(media vs alarm stream, silent/vibrate mode), `AlertPlayer.playFile` (empty sound = xDrip default sound),
`BgReading.checkForDropAllert` (falling_bg_val 2 = 2 mg/dL per minute), `Home.onKeyDown` (volume buttons
snooze), `AlertPlayer` 587 (no alarms during calls), disabled-until timestamps (all in the past).
Per the CLAUDE.md working agreement the owner does not approve plans; checkpoints treated as approved.

Files changed: `docs/fork/ALERTS-GUIDE.md` (new section 8, intro line and contents). First draft rewritten
after review: 13 findings fixed (below). The export stays in Claude's upload folder; a redacted copy (login,
password, sync key, names removed) was given to the fact-check reviewer in the session scratchpad only.

## Review Triage Log

Pass 1 (2026-12-06), lenses quick + code-fact-check. Verdicts: 4 medium, 9 low, 0 false; 2 process findings.
All patched in the guide (section 8 rewritten) except where noted.

| # | Finding | Verdict | Action / evidence |
|---|---|---|---|
| 1 | Smart Alerting/Snoozing described as "rising fast"; a high is held back on any fall > 1 mg/dL | medium (safety: could expect an alarm that won't sound) | Patched: exact thresholds; high's strict test called out. `BgReading.trendingToAlertEnd` 2165-2176 |
| 2 | Smart Snoozing pauses a sounding low on every repeat, not only after a snooze | medium (safety) | Patched in 0:05 row. `Notifications.java` 254-256, `AlertPlayer.ClockTick` 302-306 |
| 3 | Phone calls: falling fast during a call is lost for that drop; only ordinary calls count | medium (safety) | Patched. `OtherAlert` records before sounding; `notSilencedDueToCall` |
| 4 | Missed reading gives up after 6 h and skips 15 min after restart | medium (safety) | Patched. `MissedReadingService` 120-127, 139-142 |
| 5 | Missed reading fires ~11 min after the reading's sensor time (exact timer), not 11-16 | low (errs louder) | Patched, plus the Share-delay effect. `MissedReadingService` 144-153 |
| 6 | Fork falling-fast switch delays the first sound ~3 min vs stock | low | Patched; same for missed reading (~0:14) |
| 7 | Other Alerts sound "" means the owner picked Silent; xDrip plays its sound anyway | low | Patched. `RingtonePickerPreference` 78, `AlertPlayer.playFile` |
| 8 | Volume buttons restart a running snooze | low | Patched. `Home.onKeyDown` |
| 9 | Start Snoozed row contradicted the 3 vibrate-only minutes; table mixed glucose-only settings | low | Patched: split into "low and high" and "every alert" tables |
| 10 | Percentages are of the phone's maximum; Do Not Disturb caveat missing | low | Patched in section intro |
| 11 | Low/High Value also set Forecasted Low / Persistent High defaults and stats | low | Patched |
| 12 | Missed reading "full sound"; notification stays after readings return | low | Patched (at least 60 %; swipe the leftover notification) |
| 13 | Missing menu paths for phone-call setting and fork switches; only low had a timeline | low | Patched: paths added; missed reading timeline added |
| P1 | Unblock not recorded (epic Notes, DECISIONS, STATUS, MAINTENANCE log); blocked status cleared by hand | low (process) | Recorded in this commit (D18, epic Notes, STATUS, Log); status set with `tickets.py mark` |
| P2 | Verification results not recorded | low (process) | Recorded below |

## Verification

**Manual checks:**
- Every number in section 8 matches the export; every behaviour matches section 1–6 of the guide or the code cited. Result: the fact-check reviewer confirmed every value; behaviour fixes above.
- `grep` the repo diff for the Share user name, password and sync key: no match. Result: 0 matches (2026-12-06), confirmed by both reviewers.

Follow-up 2026-12-06: the 4.1 deferred item (guide drifts after upstream syncs, no maintenance step) is closed by
MAINTENANCE.md Task 1 step 5c. The guide intro now names the commit each part was checked at, and section 4
mentions the 2026.12.05 "Until you re-enable" confirmation.
