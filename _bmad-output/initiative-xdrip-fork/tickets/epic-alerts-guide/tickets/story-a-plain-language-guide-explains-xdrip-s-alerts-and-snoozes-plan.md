---
title: 'A plain-language guide explains xDrip''s alerts and snoozes'
type: chore
ticket: '1'
created: '2026-12-05'
status: built
baseline_revision: 'b9ff3f08cfff53e9123110d0df3e8dd47504609e'
route: full
route_source: pinned
risk: low
review: thorough
review_source: pinned
lenses_ran: [blind-hunter, edge-case-hunter, verification-gap, intent-alignment, code-fact-check-1, code-fact-check-2]
review_loop_iteration: 0
followup_review_recommended: true
context: ['docs/fork/DECISIONS.md']
warnings: [oversized]
deferred:
  - summary: >-
      All other-alert notifications share one swipe action, so swiping forecasted low, persistent high, rising fast or missed reading during a ramping falling fast episode silences falling fast until the drop ends.
    evidence: |-
      Notifications.java:1042-1046 builds every other-alert delete intent with request code 0 and FLAG_UPDATE_CURRENT, so the latest raise's extras win; the fork re-raises falling fast every minute (AscendingOtherAlerts.java:103-105) and treats an accepted swipe as a dismissal (SnoozeOnNotificationDismissService.java:66, AscendingOtherAlerts.java:214-228). Quieter than the owner chose (safety rule 2). Needs its own ticket and a DECISIONS.md entry; this story may not change code or DECISIONS.md. The guide warns about it in section 6.
    location: >-
      app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/Notifications.java:1042
    severity: medium
  - summary: >-
      The guide's file:line citations will drift on the next upstream sync, and nothing links the guide from README.md, STATUS.md or MAINTENANCE.md.
    evidence: |-
      Citations are pinned to b9ff3f0; MAINTENANCE.md Task 1 has no step to re-check ALERTS-GUIDE.md after alert-code changes. The owner forbade edits to README, STATUS and MAINTENANCE in this run because they are editing them in parallel.
    location: >-
      docs/fork/ALERTS-GUIDE.md
    severity: low
---

<intent-contract>

## Intent

**Traces:** E04-REQ-01, E04-REQ-02, E04-REQ-03, E04-REQ-04, E04-REQ-05

**Problem:** The owner (a non-developer parent following a child through Dexcom Share) no longer trusts their own picture of xDrip's alerts; settings such as "Start Snoozed" make no sense to them, and they must answer open questions Q1 and Q2.

**Approach:** Write `docs/fork/ALERTS-GUIDE.md` from the fork's code at the baseline revision: one section per topic (alerts, snoozing with timelines, volume, fork differences, open questions), app labels taken verbatim from `strings.xml`, a "Where this comes from" note per section, and "Worth knowing" notes for surprising behaviour.

## Boundaries & Constraints

**Always:** Every behavioural statement is traceable to a file in the Code Map. Menu labels match `strings.xml` / `strings_fork.xml` exactly. No code identifiers in the main text (file names only in "Where this comes from"). Neutral on Q1/Q2.

**Never:** Change any code, setting, `STATUS.md`, `README.md`, `DECISIONS.md`, `MAINTENANCE.md` or any other file except the guide, this plan and review artifacts beside it. No recommendation on Q1/Q2. Do not describe the owner's own settings (ticket 4.2 covers E04-REQ-06). No commit or push.

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| E04-REQ-01 | Reader looks up an alert | Any alert in Alarms and Alerts | Row gives when it fires, repeat, how to stop, menu path | Alerts not usable with Share follower marked as such |
| E04-REQ-02 | Low alert fires, parent swipes | Default new-alert settings | Minute-by-minute timeline incl. snooze end and re-sound | Swipe within 2 s and recovery-during-snooze cases shown |
| E04-REQ-02 | "Start Snoozed" on | Glucose crosses threshold | Explains silent first check, sounds at re-raise time if still out of range; why use it | Notes Ascending forces 1-minute re-raise |
| E04-REQ-03 | Phone on vibrate/silent or volume 0 | Override Silent off/on | Table of what is heard per alert family | Profile Silent/Vibrate only beats Override |
| E04-REQ-05 | Fork switches on | Missed reading / falling fast | Exact ramp table and conditions, D1-D4, D8, D12 linked | Conditions where switch has no effect stated |

</intent-contract>

## Code Map

All under `app/src/main/java/com/eveningoutpost/dexdrip/` unless noted.
- `utilitymodels/AlertPlayer.java` -- glucose alert start/replay/snooze/pre-snooze (175-297), volume profiles + ramp (553-689), volume set/restore (471-506), other-alert sound (764-814), priorities (823-842).
- `models/ActiveBgAlert.java` -- one active glucose alert; snooze, ready-to-alarm, ramp restart after snooze (44-182).
- `models/AlertType.java` -- picking the most extreme alert, disable-until checks (157-237), re-raise forced to 1 min under Ascending (556-563).
- `utilitymodels/Notifications.java` -- glucose alert decision flow (190-308), disable-all early return (323), wake-up timer (472-531), other alerts (919-1074).
- `services/MissedReadingService.java`, `MissedReadingActivity.java` -- missed reading conditions, repeat, snooze minutes.
- `services/SnoozeOnNotificationDismissService.java` -- what a swipe does per alert; 2-second guard.
- `SnoozeActivity.java`, `EditAlertActivity.java`, `Home.java` (volume keys 3619-3640), `ui/dialog/DidYouCancelAlarm.java`.
- `models/BgReading.java` (drop/rise 2011-2105, smart trend 2153-2182), `evaluators/PersistentHigh.java`.
- `utilitymodels/AscendingOtherAlerts.java` -- fork ramp; `docs/fork/DECISIONS.md` D1-D4, D8, D9, D12, Q1, Q2.
- `app/src/main/res/xml/pref_notifications.xml`, `res/values/strings.xml`, `strings_fork.xml`, `arrays.xml` -- labels and defaults.

## Tasks & Acceptance

**Execution:**
- [x] `docs/fork/ALERTS-GUIDE.md` -- create the guide: intro + quick map, glucose level alerts, other alerts table, snoozing (forms, timelines, Start Snoozed, pre-snooze, disable), volume and sound, fork differences, "Your two open questions, explained" -- the owner's requested explanation.
- [x] This plan -- record review triage.

**Acceptance Criteria:**
- E04-REQ-01: WHEN the owner looks up low, high, "urgent", persistent high, missed reading, falling fast, rising fast or another listed alert, the guide shall state when it fires, how often it repeats, how to stop it and its menu path.
- E04-REQ-02: WHEN the owner reads the snooze section, the guide shall show a minute-by-minute timeline of a low alert being swiped and explain "Start Snoozed", pre-snooze, default snooze, re-raise and disabling.
- E04-REQ-03: WHEN the owner reads the volume section, the guide shall explain each profile, Delay Ascending Volume, Ascend to medium, Override Silent Mode, phone volume/ringer/Do Not Disturb interaction and overlapping alerts.
- E04-REQ-04: WHEN a reviewer checks any factual claim, the guide shall cite a source file under that section that supports it.
- E04-REQ-05: WHEN the guide describes the two fork switches, it shall mark them as fork-only and link the decisions.

## Implementation Notes

2026-12-05: Guide written to `docs/fork/ALERTS-GUIDE.md` (7 sections, ~430 lines). Code unchanged between the
baseline `b9ff3f0` and HEAD `50afa47` (docs only), so line numbers hold. Facts found beyond the planning notes:
- The XML defaults (`pref_notifications.xml`, applied at start-up by `xdrip.java:225`) override the Java fallbacks:
  Alert Volume Profile defaults to **High** (not Ascending), Buttons silence alarms on, Alert buttons off,
  falling/rising rate 3 mg/dL/min. The timeline uses High with an Ascending column.
- Start Snoozed with the 1-minute re-raise usually re-checks the same 5-minute Share reading, so it mostly just
  delays the first sound by about a minute.
- Choosing "Silent" as an alert sound still plays xDrip's default sound (`RingtonePickerPreference` stores "",
  `AlertPlayer.playFile` treats "" as default).
- The Snooze screen's picker has no 35, so a 35-minute default shows as 30 minutes; a swipe gives 35.
- A swipe within 2 s of an *other* alert still opens "Cancel Alarm?", whose "Yes Cancel" snoozes the glucose alert.
Verification: every bold label grepped against `strings.xml` / `strings_fork.xml` (all labels match; the re-raise
label has line breaks in the string); every DECISIONS/section anchor resolves; `tickets.py trace` clean for 4.1;
`git status` shows only the guide and this plan as new.

2026-12-05 (review patch round): the implementer applied the 2026-12-05 review pass's patch list to the guide (now 453 lines). The orchestrator re-checked: every bold menu label against strings.xml / strings_fork.xml (all remaining non-matches are prose emphasis; the re-raise label differs only by the app's line breaks), every section and DECISIONS.md anchor resolves, code identifiers appear only in "Where this comes from" notes, and `git status` shows only the guide and this plan as new.

## Plan Change Log

## Review Triage Log

**Implementer self-check (before step 4).** Fresh-context subagent fact-checked every claim, line range and label against the code (2026-12-05). No high
findings; all line ranges and labels confirmed.
- **R1 (medium; safety-relevant, fork):** all other-alert notifications share one swipe intent
  (`Notifications.java:1042-1046`), and a ramping falling fast alert is re-raised every minute, so swiping a
  Forecasted Low / Persistent High / rising fast / missed reading notification during a falling fast episode
  is handled as a falling fast dismissal and silences it until the drop ends. D9 calls this rare; with forecasted
  low on it is not. **Fixed in guide** (section 6 Worth knowing). **Follow-up needed:** this makes a fork alert
  quieter than the owner chose (safety rule 2); needs its own ticket and a DECISIONS entry. Out of scope here
  (this story may not change code or DECISIONS.md).
- **R2 (medium):** persistent high threshold linked to High Value is read once at class load
  (`PersistentHigh.java:33`). Fixed in guide (section 3).
- **R3 (medium):** persistent high stops after 24 h continuously high (`PersistentHigh.java:120-124`). Fixed in guide.
- **R4 (low):** swipe of any other alert stops whatever is playing; volume button re-snoozes an already snoozed
  alert and stops other-alert sound. Fixed in guide (section 4 table and Worth knowing).
- **R5-R7 (low):** threshold uniqueness only when times overlap; forecast needs >1 min ahead; persistent high
  accepts readings at the threshold. Fixed in guide.

### 2026-12-05 — Review pass
Lenses: blind-hunter, edge-case-hunter, verification-gap, intent-alignment, plus two code fact-checkers (sections 1-3, 4-7) added because the owner's brief requires the guide's factual claims to be checked against the code. Each `[high|medium|low]` row was verified by the orchestrator against the cited code; all fixes went to the implementer as one patch message and were re-checked.
- verdicts: 57 findings — high 0, medium 11, low 39, false 7, maybe-false 0 (lens findings; 3 lows rejected, plus 1 orchestrator finding listed last)
- findings:
  - blind-hunter
    - `[low]` `[patch]` "The notification itself always appears" overstated (Android can hide a blocked channel) — reworded to "xDrip always posts the notification".
    - `[low]` `[patch]` Picking the phone's own default sound plays xDrip's sound (`AlertPlayer.java:386-389,414`) — added to the Silent bullet.
    - `[low]` `[patch]` Force Speaker only half explained — added: xDrip sets that volume itself; off = media channel.
    - `[low]` `[patch]` Disable All clears Disable Low/High timers (`SnoozeActivity.java:77-81`); disable end not on a timer (`Notifications.java:481-501` commented) — added.
    - `[medium]` `[patch]` Glucose alerts during a Share outage not explained: alert repeats on the last reading however old; Suppress setting removes it; 6-minute floor (`Notifications.java:194-257`, `AlertType.java:178-189`) — added Worth-knowing bullet.
    - `[medium]` `[patch]` Persistent high missing 10-minute freshness and 15-minute average-gap conditions; threshold toggle keeps custom value (`PersistentHigh.java:37-39,51,139-143`) — added.
    - `[low]` `[reject]` Legacy built-in 55 alert ignores Vibrate only (`AlertPlayer.java:600-605`) — real but its creation is commented out (`IdempotentMigrations.java:78`); only an old install has it; ticket 4.2 reads the owner's export and will catch it.
    - `[low]` `[patch]` Remote snoozes via xDrip sync not listed (`AlertPlayer.java:262,269`; `xdrip_plus_prefs.xml:959-975`) — added row, marked not used by Share following alone.
    - `[low]` `[patch]` Volume buttons work only on the main screen, mute key too (`Home.java:3619-3640`) — reworded.
    - `[low]` `[patch]` Glucose Alerts Settings table omits Wake Screen / Use Camera Light — added.
    - `[low]` `[patch]` Q1 date undated and confusable with D13 fork "Latest" releases — dated and clarified.
    - `[low]` `[patch]` Missed-reading ramp skips steps with re-raise > 60 s; Q2 stock row omits softer notification sound and silence at volume 0 — added.
    - `[low]` `[defer]` Line ranges will drift on upstream sync; guide not linked from README/STATUS/MAINTENANCE — owner forbade edits to those files in this run; recorded in `deferred`.
    - `[false]` `[reject]` Plan records inconsistent (status/lenses/deferred) — plan-only, no defect in the guide; frontmatter is set by this step (R1 now in `deferred`).
  - edge-case-hunter
    - `[medium]` `[patch]` Overlap table wrong for glucose alerts: start/repeat calls stopAlert first, so a glucose sound cuts off any rank (`AlertPlayer.java:186,312,196-220`) — §5 corrected, citation widened. (Grouped with the claim finding below.)
    - `[medium]` `[patch]` Suppress on + outage removes an active alert's notification — grouped with the outage bullet above.
    - `[medium]` `[patch]` Suppress off + outage: alert keeps repeating on stale reading — grouped with the outage bullet above.
    - `[low]` `[patch]` Threshold: High Value off→on keeps custom threshold — grouped with persistent high above.
    - `[medium]` `[patch]` Persistent high skipped or stuck with sparse Share data — grouped with persistent high above.
    - `[low]` `[patch]` Falling/rising half-rate check skipped when last two readings > 7 min apart (`BgReading.java:2095-2098`) — added.
    - `[low]` `[reject]` Built-in 55 alert under Vibrate only — same as blind-hunter row; rejected for the same reason.
    - `[false]` `[reject]` Default Snooze 0 makes volume button / Yes Cancel snooze 0 min — the edit screen refuses a Default Snooze not above re-raise (≥1) (`EditAlertActivity.java:519-525`), so 0 is unreachable from the app.
    - `[low]` `[patch]` A ≤14 mg/dL reading also stops an alert already going (`AlertType.java:164-166`) — added.
    - `[medium]` `[patch]` Claim: overlap citation 332-347 doesn't support the glucose case — same root cause as the first edge row; citation fixed.
  - verification-gap: no findings.
  - intent-alignment
    - `[false]` `[reject]` Verify line (owner understanding) not tested by the diff — by ticket design the owner verifies after reading; nothing in the diff can test it.
    - `[medium]` `[patch]` Falling fast described three ways (stops / episode continues / stops) — §3, §6, §7 now use "alert stops" vs "ramp remembers its level for 30 minutes".
    - `[low]` `[patch]` Sensor Expiry Notifications missing; settings table incomplete — Sensor Expiry added as not usable with Share (`g5model/SensorDays.java:143-145,258-260`); table extended.
    - `[false]` `[reject]` Commit hash and DECISIONS.md in main text are "code identifiers" — they are a version and a document name; the brief bans code identifiers (classes, methods), and the plan allows file names.
    - `[false]` `[reject]` Do Not Disturb answered at code level only — the code never checks it (`Notifications.java:760-783` unused); the guide says so and gives a test, as the plan's design decided.
    - `[false]` `[reject]` No review evidence in the diff — this pass is that evidence (this log, `lenses_ran`).
    - `[medium]` `[defer]` R1 shared swipe intent safety follow-up only recorded in plan — this story may not change code or DECISIONS.md; recorded in `deferred` for a new ticket.
    - `[low]` `[patch]` Q2 slight nudge ("your D1 answer") — reframed neutrally; Skip-delay's quieter first sound added.
    - `[false]` `[reject]` Q1 facts come from DECISIONS.md, not code — Q1 is a release policy with no code; the brief names DECISIONS.md as the source for Q1.
  - code-fact-check sections 4-7
    - `[medium]` `[patch]` Timeline 0:37 and "repeats every minute" omit Smart Snoozing — condition added.
    - `[medium]` `[patch]` "Snooze Alert" button presented as present; default off — qualified.
    - `[low]` `[patch]` Volume button main screen only — grouped with blind-hunter row.
    - `[low]` `[patch]` "below 70" should be "70 or lower" (`AlertType.java:540`) — fixed.
    - `[low]` `[patch]` No per-alert vibration switch for fork alerts; Other Alerts → Vibrate on alert — fixed.
    - `[low]` `[patch]` "30 minutes without it sounding" → "without it being raised" (`AscendingOtherAlerts.java:120,125`) — fixed.
    - `[low]` `[patch]` Q2 vibration-off: minutes 0-3 at 33 %, first rise minute 4 (`AscendingOtherAlerts.java:153-155`) — fixed.
    - `[low]` `[patch]` Q1 "within days" vs weekly default — fixed.
    - `[low]` `[patch]` Checklist trigger is any alert/notification/sound code change — fixed.
    - `[low]` `[patch]` Q2 balance: Skip-delay's 33 % can be quieter than stock's ≥40 % — added.
    - `[low]` `[patch]` 2-second swipe: Yes Cancel only snoozes a glucose alert, not falling fast — added.
    - `[low]` `[reject]` Break-through to a more extreme alert held back by Smart Alerting still loses the old snooze — needs glucose to fall past a lower threshold while counted as rising; not met in everyday use, and the note would lengthen the guide.
    - `[low]` `[patch]` §6 sources omit the missed-reading switch files — added.
  - code-fact-check sections 1-3
    - `[low]` `[patch]` New alert's tone shows "xDrip Default" (`EditAlertActivity.java:789-790`) — fixed.
    - `[low]` `[patch]` "Vibrates each time it sounds" — reworded to each repeat.
    - `[low]` `[patch]` Force Speaker slider impression — grouped with blind-hunter row.
    - `[low]` `[patch]` "Once per drop" overstates (episode ends at first failed check; ~6 h repeat) — fixed.
    - `[low]` `[patch]` Wake-up at snooze end only for glucose snooze — qualified.
    - `[low]` `[patch]` Volume buttons main screen + mute — grouped.
    - `[low]` `[patch]` Swipe citation misses `AscendingOtherAlerts.java:214-228` — added.
    - `[low]` `[patch]` Sensor Expiry omitted — grouped with intent-alignment row.
    - `[low]` `[patch]` Persistent high extra conditions, follower "rising" = numerically higher — grouped with persistent high.
    - `[low]` `[patch]` Forecasted low also needs Forecast Lows on — added.
    - `[low]` `[patch]` Threshold limits 40–400 and highs above overlapping lows — added.
  - orchestrator check
    - `[low]` `[patch]` "for every other alert it is off" wrong for calibration (default on, `pref_notifications.xml:285-289`) — qualified.

## Design Notes

Plain Markdown, tables before prose, short sentences, as short as completeness allows. Each section ends with "Where this comes from" (files, with line ranges, for maintainers) and, where the code is surprising or risky for a follower, a "Worth knowing" note. mg/dL figures are given as the code computes them. Do Not Disturb: the code never checks it (`Notifications.isSoundBlockedBySystem` is unused), so the guide says so and suggests a test. Settings path root: Settings → Alarms and Alerts. There is no separate "urgent" alert: it is a second glucose level alert with a more extreme threshold.

Verified during planning (re-check each before use; file:line at baseline):
- Start Snoozed: the first crossing is recorded as snoozed with no sound or notification; it sounds at the alert's re-raise time if still out of range. Ascending forces re-raise to 1 minute (`AlertPlayer.java:175-191`, `AlertType.java:556-563`).
- A snooze survives recovery: glucose back in range keeps the snooze; a new dip in the same snooze window stays silent (`Notifications.java:226-229`, `ActiveBgAlert.java:160-168`). A more extreme alert in the same direction, or any alert in the opposite direction, breaks through; snoozing (or pre-snoozing) the most extreme low also silences milder lows (`Notifications.java:262-292`).
- Smart Alerting / Smart Snoozing (both on by default) skip a low while it rises >4 mg/dL per reading or >10 over two, and a high while it falls >1 or >2 (`BgReading.java:2153-2182`).
- "Don't alarm during phone calls" (default on) stops sound and vibration during a call (`AlertPlayer.java:586-588`).
- Glucose alerts: xDrip sets the media volume (alarm volume with Force Speaker) to the profile level and restores it; at volume 0 it stays silent unless Override Silent Mode (`AlertPlayer.java:440, 471-506, 660-672`). Other alerts play at the current volume, raised to 40 % (60 % missed reading / persistent high), silent at 0 unless override (`AlertPlayer.java:764-813`, `Constants.java:92-93`).
- Profiles Silent / Vibrate only also silence the other alerts and beat Override (`AlertPlayer.java:774-791`, `Preferences.java:1073-1089`).
- Swipe: glucose alert snoozes for its Default Snooze; within 2 s xDrip asks "Cancel Alarm?". Other alerts: swipe only stops the sound, except missed reading / noisy with re-raise on (snooze) and the fork's falling fast (`SnoozeOnNotificationDismissService.java:39-82`). Other-alert swipes share one dismiss intent (D9).
- Missed reading: needs 15 min uptime, stops after 6 h without readings, its notification is never removed by code, its vibration follows Other Alerts → Vibrate on alert (`MissedReadingService.java:111-154`, `Notifications.java:1011`).
- Persistent high sounds only on a rising reading (`PersistentHigh.java:59`). Noisy-reading alerts never apply to a Share follower (`BgReading.java:2116-2124`, `DexCollectionType.java:101,211`).
- Disable All alerts blocks every alert including missed reading; "Until you re-enable" is 10 years (`SnoozeActivity.java:56-100`, `Notifications.java:323`, `MissedReadingService.java:141`).
- Priority: missed 95, low 90, persistent high 87, high 85, forecast low 80, falling/rising 75 (`AlertPlayer.java:823-842`).

## Verification

**Manual checks (if no CLI):**
- Every menu label in the guide appears verbatim in `strings.xml`/`strings_fork.xml` (grep each).
- Every "Where this comes from" line range points at the cited behaviour at the baseline revision.
- `git status` shows only the guide and files beside this plan as new/changed.

## Auto Run Result

Status: built

**Summary:** `docs/fork/ALERTS-GUIDE.md` written from the code at `b9ff3f0`. It is a plain-language guide in seven sections: quick map; glucose level alerts; the other alerts; snoozing, with a minute-by-minute low-alert timeline, Start Snoozed, pre-snooze and disable; volume and sound, with profiles, ramp, phone-state table, Do Not Disturb and overlap; fork changes, linking D1-D4, D8, D9 and D12; and "Your two open questions, explained" (Q1, Q2, neutral). Each section has "Where this comes from" and "Worth knowing" notes.

**Files changed:**
- `docs/fork/ALERTS-GUIDE.md`: new guide.
- This plan: plan, triage log, result.

No code, settings or other docs changed.

**Review findings** (thorough: four standard lenses plus two code fact-checkers, 57 findings, no high):
- **Patched:** 46 triage rows (10 medium, 36 low, including my own calibration-override finding), grouped by root cause. The medium groups are: the overlap rule for glucose alerts, glucose alerts during a Share outage, persistent high conditions, falling-fast wording, Smart Snoozing in the timeline, and the Snooze Alert button default.
- **Deferred (2):**
  - The shared swipe action can silence the fork's ramping falling fast alert (safety rule 2). This needs a new ticket and a DECISIONS.md entry.
  - Citation drift, and no links to the guide from README, STATUS or MAINTENANCE. The owner forbade editing those files in this run.
- **Rejected (10):**
  - 3 lows: the legacy built-in 55 alert, reported twice (its creation is commented out, and ticket 4.2 will check the owner's export), and the snooze loss when Smart Alerting holds a break-through alert (not reachable in everyday use).
  - 7 false: a 0-minute Default Snooze (impossible to set in the app); owner understanding untestable in the diff (by design); a commit hash or document name counted as a code identifier; Do Not Disturb described at code level (the code never checks it); review evidence (supplied by this pass); Q1 facts from DECISIONS.md (it is a policy, not code); plan frontmatter consistency (plan-only).

**Follow-up review recommendation:** true. 6 medium entries were patched (high 0, medium 6, low 26). The specific unverified risk is that the patch-round additions were checked only by the implementer and my spot check, not by a fresh fact-checker. Those additions are: the Share-outage behaviour, the glucose-alert overlap rule, the persistent high freshness and gap conditions, and the falling-fast repeat wording.

**Verification:**
- `tickets.py trace`: clean, and 4.1 covers E04-REQ-01..05.
- Manual checks from `## Verification`: labels grepped, anchors resolved by script, and `git status` shows only the guide and plan as new.
- No build: this is documentation only.

**Residual risks:**
- Line-number citations drift on the next upstream sync.
- Do Not Disturb behaviour depends on the phone and needs the suggested test.
- The guide does not describe the owner's own settings (ticket 4.2).
- Not committed: the owner's brief said do not commit or push, which overrides the workflow's commit step.

