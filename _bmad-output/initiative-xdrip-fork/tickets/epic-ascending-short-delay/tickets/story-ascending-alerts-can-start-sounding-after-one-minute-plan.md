---
title: 'Ascending alerts can start sounding after one minute'
type: feature
ticket: '1'
created: '2026-12-06'
status: built
baseline_revision: 'f50202b92901a2fed79c46e58989bf20bc0d0247'
route: 'full'
route_source: 'auto'
risk: 'high'
review: 'thorough'
review_source: 'pinned'
lenses_ran: [quick, blind-hunter, edge-case-hunter, verification-gap, intent-alignment]
review_loop_iteration: 3
followup_review_recommended: false
context:
  - docs/fork/FORK-CHANGES.md
  - docs/fork/ALERTS-GUIDE.md
  - docs/fork/PHONE-TEST-CHECKLIST.md
  - CLAUDE.md
warnings: []
deferred:
  - summary: >-
      Upstream BlueReaderTest.processNewTransmitterData_NormalBg_BatteryLifeTest failed once in a full run and passed on rerun.
    evidence: |-
      ~/xdrip-logs/story5.1-full-1.log: "batteryLevel: 4450, expected 95 but was 100". The test sends 25 packets in a tight loop; one was not processed. Unrelated to fork code; passes in every other run. Recorded in deferred-work.md.
    location: >-
      app/src/test/java/com/eveningoutpost/dexdrip/models/BlueReaderTest.java:558
    severity: low
  - summary: >-
      The quiet-step rule does not fire when a third, soundless alert has cleared the sound lock while an earlier alarm's tone still plays.
    evidence: |-
      AscendingOtherAlerts.adjustVolume reads AlertPlayer.activeTag; upstream clears it at AlertPlayer.java:806 and 810 when an alert has no sound to play. The ramp step then plays at its ramp volume, as before story 5.1. Needs three alerts in the same few seconds.
    location: >-
      app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java:161
    severity: low
---

<intent-contract>

## Intent

**Traces:** E05-REQ-01, E05-REQ-02, E05-REQ-03, E05-REQ-04, E05-REQ-05, E05-REQ-06, E05-REQ-07, E05-REQ-08, E05-REQ-09, E05-REQ-10, INV-1, INV-2, INV-3, INV-4

**Problem:** With the Ascending profile and "Delay Ascending Volume" on, a Low or High alert only vibrates for 3 minutes. The owner wants sound after 1 minute, with the same 1-minute steps (DECISIONS D19).

**Approach:** A new switch `fork_delay_ascending_1min` (off by default). When it and `delay_ascending_3min` are on, the volume at minute *m* is the larger of upstream's volume and `m/3`. One hook in the glucose volume code; the fork's other-alert ramp reads the same switch.

## Boundaries & Constraints

**Always:** INV-1, INV-2, INV-3, INV-4. The switch can only raise a volume, never lower it (`max(stock, short)`). Upstream's later clamps (0..1, "Ascend to medium", Medium profile) stay after the hook and still apply. All fork logic in fork-only files; each upstream change is one line marked `FORK:` and listed in `FORK-CHANGES.md` in the same commit.

**Never:** No new timer or wake-up; no change to when an alert repeats, to snooze, swipe or vibration; no change when `delay_ascending_3min` is off; no edit to upstream strings, tests or the wear module; no upstream test skipped or loosened.

## I/O & Edge-Case Matrix

Volumes are fractions of maximum. "Both on" = `delay_ascending_3min` and `fork_delay_ascending_1min`.

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| E05-REQ-01 | Short ramp, glucose alert | Both on, Ascending, minutes 0, 1, 2, 3, 6 | 0 (no sound), 1/3, 2/3, 1, 1 | No error expected |
| E05-REQ-02, INV-1 | Switch off | New switch off, minutes 0–6 | Upstream: 0, 0, 0, 1/3, 2/3, 1, 1 | No error expected |
| E05-REQ-03 | Delay off | New switch on, `delay_ascending_3min` off, minutes 0–4 | Upstream no-delay: 0.333, 0.5, 0.667, 0.833, 1 | No error expected |
| E05-REQ-04, INV-2 | Never quieter | Minutes -1..10 × delay on/off × to-medium on/off | With switch on ≥ with switch off, every cell | Negative minutes give 0, as upstream |
| E05-REQ-05 | Ascend to medium | Both on, to-medium on, Ascending, minutes 1, 2, 3, 6 | 1/3, 2/3, 0.7, 0.7 | No error expected |
| E05-REQ-06 | Other profiles | Both on; High, Medium, Vibrate-only, Silent; minute 0 | 1, 0.7, no sound, no sound | No error expected |
| E05-REQ-07 | Missed reading and falling fast ramps | Fork ramp switch on, both on, episode 0, 1, 2, 3 min old | 0, 1/3, 2/3, 1 | Ramp not applying (re-raise slow): stock volume |
| E05-REQ-08 | Vibration off | As REQ-07, "Vibrate on alert" off, minute 0 | 1/3 (first audible step), not 0 and not 1 | No error expected |
| E05-REQ-09 | The switch | Preference XML and golden defaults | Key under `ascending_volume_settings`, default false, `dependency="delay_ascending_3min"` | No error expected |

</intent-contract>

## Code Map

- `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AlertPlayer.java` -- upstream. `VibrateNotifyMakeNoise` (~590): volume block ~643–656. Stock computes `volumeFrac`, then the `if (!Pref.getBoolean("delay_ascending_3min", true)) {…}` block, then clamps, medium cap, Medium profile. For a non-Ascending profile `minsFromStartPlaying` is forced to `MAX_ASCENDING_MINUTES`, so `m/3` ≥ 1 there and the hook is inert. Constants `MAX_VIBRATING_MINUTES = 2`, `MAX_ASCENDING_MINUTES = 5` (package-private). Existing fork hooks are in `triggerSoundAndVibration` only; do not touch them.
- `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java` -- fork-only. `adjustVolume` (~134–160) calls `volumeFrac(minutes, delay, toMedium)` and, when volume is 0 and vibration is off, uses minute `MAX_VIBRATING_MINUTES + 1` as the first audible step. `volumeFrac` is a pinned copy of upstream's formula: keep its signature and body.
- `app/src/main/res/xml/pref_notifications.xml` -- upstream. `ascending_volume_settings` screen (~123): `delay_ascending_3min`, then `ascending_volume_to_medium`.
- `app/src/main/res/values/strings_fork.xml` -- fork-only strings.
- `app/src/test/resources/settings/defaults-golden.txt` -- sorted `key=Type:value` list checked by `utils/settings/SettingsDefaultsTest`; `SettingsXml` parses the preference XML.
- `app/src/test/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlertsTest.java`, `AscendingOtherAlertsPlayerTest.java` -- patterns to reuse: `RobolectricTestWithConfig`, Truth `assertWithMessage`, the media-player harness (`ShadowMediaPlayer`, `volumeForThisAlert`, `alarmSteps`), pref reset in `@Before`/`@After`, the source-text canary `glucoseAlertFormulaUpstreamIsUnchanged`.
- `docs/fork/FORK-CHANGES.md`, `DECISIONS.md`, `ALERTS-GUIDE.md` (ramp tables ~281, ~360; section 8 ~455), `PHONE-TEST-CHECKLIST.md`, `README.md`, `CLAUDE.md` ("Fork feature code" row) -- docs to update.

## Tasks & Acceptance

**Execution:**
- [x] `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingShortDelay.java` -- new fork-only class: `PREF`, `enabled()` (both prefs), `adjustVolume(float stock, int minutes)` = stock when not enabled, else `max(stock, shortFrac(minutes))`, `shortFrac`, `firstAudibleMinute()` -- one place for the rule.
- [x] `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AlertPlayer.java` -- one line after the no-delay `if` block, before the clamps: `volumeFrac = AscendingShortDelay.adjustVolume(volumeFrac, minsFromStartPlaying); // FORK: …` -- glucose alerts.
- [x] `app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingOtherAlerts.java` -- `adjustVolume` applies the short delay to the ramp value, re-applies the medium cap, and takes its first audible step from `firstAudibleMinute()` -- other alerts follow, never jump to full.
- [x] `app/src/main/res/xml/pref_notifications.xml`, `app/src/main/res/values/strings_fork.xml`, `app/src/test/resources/settings/defaults-golden.txt` -- the switch "Delay only 1 minute", marked `<!-- FORK: -->`, plus its golden line.
- [x] `app/src/test/java/com/eveningoutpost/dexdrip/utilitymodels/AscendingShortDelayTest.java`, `AscendingShortDelayPlayerTest.java`, additions to `AscendingOtherAlertsTest.java` / `AscendingOtherAlertsPlayerTest.java` -- one test per matrix row; player tests drive `VibrateNotifyMakeNoise` and fail if the hook is removed or moved below the clamps; canary pins the hook's neighbours.
- [x] `docs/fork/FORK-CHANGES.md`, `docs/fork/DECISIONS.md` (D19), `docs/fork/ALERTS-GUIDE.md`, `docs/fork/PHONE-TEST-CHECKLIST.md`, `docs/fork/README.md`, `CLAUDE.md` -- hooks, decision, guide, checklist section, feature-code row.
- [x] story file Verification table -- fill in the test names (orchestrator, after the build).

**Acceptance Criteria:**
- INV-3: WHEN the change is complete, `git grep -n "FORK:" -- app/` shall list each new hook, and `FORK-CHANGES.md` shall describe each.
- INV-4: WHEN `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest` runs, the build shall report 0 failures.
- E05-REQ-10: WHEN the release is published, the phone checklist shall contain a section the owner can run for the 1-minute delay.

## Implementation Notes

- **Rule** (`AscendingShortDelay`): `enabled()` = `fork_delay_ascending_1min` (default false) and `delay_ascending_3min` (default true, read as upstream reads it). `adjustVolume` returns its argument untouched when not enabled, else `max(stock, minutes / 3)`. `firstAudibleMinute()` is 1 when enabled, else upstream's 3.
- **Glucose hook**: `AlertPlayer.java` line 648, between the no-delay `if` block and `Math.max(volumeFrac, 0)`. No other upstream Java line changed.
- **Other alerts**: `AscendingOtherAlerts.adjustVolume` now goes through a private `rampVolume` = `volumeFrac` (pinned copy, unchanged) → `AscendingShortDelay.adjustVolume` → `min(…, 1)` → to-medium cap. With the switch off `rampVolume` equals `volumeFrac` (both limits are idempotent). The vibration-off floor uses `rampVolume(firstAudibleMinute())`, so it is 33 % with either delay, never full.
- **Switch**: `pref_notifications.xml` lines 131-137, directly under `delay_ascending_3min`, `dependency="delay_ascending_3min"`; strings `fork_delay_ascending_1min_title` / `_summary` in `strings_fork.xml`; golden line `fork_delay_ascending_1min=Boolean:false`.
- **Tests** (all in `app/src/test/java/com/eveningoutpost/dexdrip/utilitymodels/`):
  - E05-REQ-01: `AscendingShortDelayPlayerTest.bothSwitchesOnSoundFromMinuteOneAndFullAtMinuteThree` (real player and media player), `.exactVolumesWithTheSwitchOnAndOff`; rule: `AscendingShortDelayTest.shortRampIsAThirdPerMinuteFromMinuteOne`, `.shortRampIsUpstreamsDelayRampTwoMinutesEarlier`, `.bothSwitchesOnRaiseTheVolumeToTheShortRamp`.
  - E05-REQ-02 / INV-1: `AscendingShortDelayPlayerTest.switchOffPlaysUpstreamsThreeMinuteDelay` (real player; switch off and never set), `.exactVolumesWithTheSwitchOnAndOff`; `AscendingShortDelayTest.switchOffReturnsTheStockVolumeUntouched`, `.theSwitchIsOffUntilTheOwnerTurnsItOn`; every pre-existing `AscendingOtherAlerts*Test` still passes unchanged.
  - E05-REQ-03: `AscendingShortDelayPlayerTest.delayAscendingVolumeOffKeepsUpstreamsNoDelayRamp`; `AscendingShortDelayTest.delayAscendingVolumeOffMakesTheSwitchDoNothing`; `AscendingOtherAlertsTest.oneMinuteDelaySwitchDoesNothingWithTheDelayOff`.
  - E05-REQ-04 / INV-2: `AscendingShortDelayPlayerTest.neverQuieterThanUpstreamInAnyCell` (minutes -1..10 × delay × to-medium × all five profiles, switch on against switch off through upstream's own code; also asserts the 8 cells where it is louder); `AscendingShortDelayTest.theRuleNeverLowersAVolume`, `.negativeMinutesStayAtOrBelowZero`; `AscendingOtherAlertsTest.oneMinuteDelayNeverMakesTheForkRampQuieter`.
  - E05-REQ-05: `AscendingShortDelayPlayerTest.ascendToMediumCapsTheShortRampAtSeventyPercent`; `AscendingOtherAlertsTest.oneMinuteDelayStopsAtMediumWithAscendToMedium`.
  - E05-REQ-06: `AscendingShortDelayPlayerTest.otherProfilesPlayAsUpstream` (real player), `.otherProfilesExactVolumes`.
  - E05-REQ-07: `AscendingOtherAlertsTest.missedReadingFollowsTheOneMinuteDelay`, `.fallingFastFollowsTheOneMinuteDelay`, `.oneMinuteDelayLeavesAnAlertThatIsNotRampingAtStockVolume`; `AscendingOtherAlertsPlayerTest.oneMinuteDelayPlaysAThirdAtMinuteOne`, `.oneMinuteDelayStillOnlyVibratesAtMinuteZero`.
  - E05-REQ-08: `AscendingOtherAlertsPlayerTest.oneMinuteDelayWithVibrationOffPlaysAThirdAtMinuteZero` (real player); `AscendingOtherAlertsTest.oneMinuteDelayWithVibrationOffStartsAtAThird`.
  - E05-REQ-09: `AscendingShortDelayTest.theSwitchSitsUnderDelayAscendingVolumeOffByDefault` (preference XML: screen, place, default, dependency, strings); `utils/settings/SettingsDefaultsTest.defaultsMatchGolden`.
  - INV-3 canary: `AscendingShortDelayTest.glucoseHookSitsBetweenUpstreamsFormulaAndItsLimits`.
- **Exact volumes**: the alarm stream has 15 steps under Robolectric, where 2/3 and 70 % are the same step. The table tests therefore use `RecordingPlayer`, a test subclass of `AlertPlayer` that overrides only `playFile` to record the volume upstream's `VibrateNotifyMakeNoise` asks for. REQ-01, REQ-02 and REQ-06 also run through the unmodified player with the media player harness.
- **Mutation check** (2026-12-06, in the build mirror, working tree restored after each and compared byte for byte): hook removed (5 tests fail); hook moved below all of upstream's limits (7); hook moved between the 0..1 limits and the medium caps (6); other alerts' floor taken from minute 3, which jumps to full (2); other alerts' medium cap not re-applied (2); `enabled()` ignoring `delay_ascending_3min` (5). Every mutation is caught by both a unit test and a player test, and the hook mutations also by the canary.
- **Verification run** (2026-12-06): targeted command, 68 tests, all pass (`~/xdrip-logs/story5.1-targeted-1.log`). Full `assembleProdRelease testProdReleaseUnitTest` on the final tree: BUILD SUCCESSFUL, 1473 tests, 0 failures (`~/xdrip-logs/story5.1-full-2.log`). `git grep -n "FORK:" -- app/` shows the two new hooks (`AlertPlayer.java:648`, `pref_notifications.xml:131`); both are in `FORK-CHANGES.md`. `$T trace` clean.
- **Upstream test flake seen once**: the first full run (`story5.1-full-1.log`) had 1 failure of 1473, `models/BlueReaderTest.processNewTransmitterData_NormalBg_BatteryLifeTest` ("batteryLevel: 4450, expected 95 but was 100"). It is an upstream test of the blueReader bridge battery, in code this change does not touch; it passed in the four earlier full-suite logs and in the second run here. Not skipped or edited (INV-4). Worth a line in `deferred-work.md`.
- **Docs**: `FORK-CHANGES.md` (new files, new feature section with the three upstream-file changes), `DECISIONS.md` D19, `ALERTS-GUIDE.md` (quick map, sections 4, 5, 6 with a new "Delay only 1 minute" part, 7, 8, line references), `PHONE-TEST-CHECKLIST.md` (new section E; sections A to D keep their letters because the owner is part-way through them for ticket 2.2), `README.md`, `CLAUDE.md`.
- **Left as upstream** (no upstream string edited): the "Delay Ascending Volume" summary still says "3 minutes"; `EditAlertActivity` still toasts "…delayed ascending means it will start silent" on Test alert. Both documented in the guide and D19.
- **Correction and review round (2026-12-06, appended)**: the note above saying 8 tests were added to `AscendingOtherAlertsTest.java` was wrong; the first round added 7 (and 3 to `AscendingOtherAlertsPlayerTest.java`). After this round the counts added by this story are: `AscendingOtherAlertsTest` 8 (40 in the class), `AscendingOtherAlertsPlayerTest` 3 (7), `AscendingShortDelayPlayerTest` 16, `AscendingShortDelayTest` 14. Changes in this round:
  - `AscendingOtherAlerts.adjustVolume` reads "short delay in force" once per sounding (`AscendingShortDelay.enabled(delay)`, from the `delay` value it has already read) and passes it to `rampVolume` and `firstAudibleMinute(boolean)`; the pure forms `AscendingShortDelay.adjustVolume(float, int, boolean)` and `firstAudibleMinute(boolean)` read no settings. The glucose hook `adjustVolume(float, int)` keeps its signature and place.
  - The glucose hook writes one debug line (tag `AscendingShortDelay`: minute, upstream's volume, result, both as limited to 0..1) only when it makes the sounding louder. Tests: `AscendingShortDelayTest.theHookLogsOnlyWhenItRaisesTheVolume`, `.theRuleWithAGivenFlagIgnoresTheStoredSettings`.
  - Where the minute comes from (`startAlert` → `ClockTick` → `ActiveBgAlert.getAndUpdateAlertingMinutes`, saved `AlertType`, time moved back in the stored `ActiveBgAlert`): `AscendingShortDelayPlayerTest.startAlertAndClockTickFollowTheShortRamp`, `.startAlertAndClockTickWithTheSwitchOffFollowUpstreamsRamp`, `.alertReturningAfterASnoozeStartsAgainFromMinuteZero`, `.lateWakeUpPlaysTheStepForTheElapsedTime`.
  - Vibration at minute 0 (the vibrator shadow does observe it): `.minuteZeroStillVibratesAndPlaysNoSound`. Legacy `LOW_ALERT_55` under Vibrate only: `.legacyLowAlertUnderVibrateOnlyFollowsTheProfileUpstreamGivesIt`. Upstream's priority lock against a ramping falling fast replay, real player: `.lowAlarmSoundingAtMinuteOneMakesAFallingFastReplayWait`, `.lowAlarmVibrateOnlyStepLetsAFallingFastReplaySound`.
  - Fork ramps under a non-Ascending glucose profile: `AscendingOtherAlertsTest.oneMinuteDelayAppliesToTheForkRampsWhateverTheGlucoseProfile`.
  - `AscendingShortDelayPlayerTest` now stops the real player in `@After` with `stopAlert(ctx, false, false, false)`.
  - Docs: D19, `FORK-CHANGES.md` (section moved below the first feature's paragraphs, rows fixed), `ALERTS-GUIDE.md`, `README.md`, `PHONE-TEST-CHECKLIST.md` corrected as the review asked (scope of "never quieter", priority rule, legacy alert exception, watch app, upstream summary text, any-profile and late wake-up sentences, checklist timings and section E conditions).
  - Run: `tools/fork/gradle.sh :app:testProdReleaseUnitTest --tests '*AscendingShortDelay*' --tests '*AscendingOtherAlerts*'`, 77 tests, all pass (`~/xdrip-logs/story5.1-round2-1.log`). Nothing wider was run in this round.
- **Second review round (2026-12-06, appended)**:
  - New rule in `AscendingOtherAlerts.adjustVolume` (lines 161-167), after the ramp volume and the vibration-off floor: an audible step below `stockVolumeFrac` returns `stockVolumeFrac` while `AlertPlayer.activeTag` is set to another alert, with one debug line. A quiet ramp step never replaces another alert's sound (D19). Unchanged: a vibrate-only step (0), falling fast under a higher-priority sound (that check is still first), the alert's own earlier tone, no other sound active. No upstream file changed; `AlertPlayer.java` is byte-identical to the previous round.
  - Tests added: `AscendingOtherAlertsTest.quietMissedReadingStepPlaysAtStockVolumeWhileAnotherAlertSounds` (minutes 1, 2 with the short delay and 3, 4 without; lock = low alarm, empty, own type), `.stepsAtOrAboveStockAndVibrateOnlyStepsAreUnchangedWhileAnotherAlertSounds`, `.quietFallingFastStepPlaysAtStockVolumeOverALowerRankedSound` (reminder → stock, low alarm → 0, own type and empty → ramp); `AscendingOtherAlertsPlayerTest.quietStepThatReplacesTheLowAlarmSoundPlaysAtStockVolume` (real player: 0.6 minimum, not 1/3, lock becomes missed reading's); `AscendingShortDelayPlayerTest.officialFallingFastRightAfterTheLowAlarmsMinuteOneSoundsAtItsNormalVolume` and `.officialFallingFastRightAfterAVibrateOnlyMinuteOneSoundsAtTheSameVolume` (the owner's setup, fork falling fast ramp off, real player). The media player shadow does hold the "loading, not yet playing" state: the low tone's `prepareAsync` callback only runs when the test idles the main looper, so the first of the two tests runs falling fast before that, exactly as the same pass does. It also asserts the vibration: on after the low alarm's minute 1, off after falling fast took over (switch on); falling fast's own vibration present (switch off).
  - Counts after this round: `AscendingOtherAlertsTest` 43 (11 added by this story), `AscendingOtherAlertsPlayerTest` 8 (4), `AscendingShortDelayPlayerTest` 18, `AscendingShortDelayTest` 14.
  - Glucose hook debug line reworded ("ramp value … raised to … (before Ascend to medium, silent mode and phone call rules)"); the log was not moved and takes no new parameters. `AscendingShortDelayTest.theHookLogsOnlyWhenItRaisesTheVolume` follows the new wording. `AscendingShortDelay` class Javadoc now limits "never quieter" to the low/high alert it adjusts.
  - **Mutation check repeated on the current code** (in the build mirror; the working tree was changed only while the mirror was being copied, restored at once, and after the last run the three source files matched their saved copies, the mirror and their checksums from before the check, byte for byte). 83 tests ran each time:
    - hook removed: 11 fail (10 in `AscendingShortDelayPlayerTest`, plus the canary);
    - hook moved below all of upstream's limits: 9 fail (8 player tests, plus the canary);
    - vibration-off floor taken from minute 3: 2 fail (`AscendingOtherAlertsTest.oneMinuteDelayWithVibrationOffStartsAtAThird`, `AscendingOtherAlertsPlayerTest.oneMinuteDelayWithVibrationOffPlaysAThirdAtMinuteZero`);
    - `enabled()` ignoring `delay_ascending_3min`: 6 fail (2 in each of `AscendingShortDelayTest`, `AscendingShortDelayPlayerTest`, `AscendingOtherAlertsTest`);
    - the new quiet-step rule removed: 4 fail (the three new unit tests and the new player test);
    - also tried, the rule's two guards: the alert's own tone counted as another sound, 2 fail; a vibrate-only step raised too, 3 fail (including the pre-existing `vibrateOnlyStepPlaysNothingAndKeepsTheLowAlarmLock` and `oneMinuteDelayStillOnlyVibratesAtMinuteZero`).
  - Docs: D19 (other alerts in the same moment: each case with its code lines; the owner's official falling fast in the same pass; the quiet-step decision; how to see the debug line), `FORK-CHANGES.md`, `ALERTS-GUIDE.md` sections 5 and 6 (no more "wait"; the fork ramps do read the profile for "Ascend to medium"; `AscendingOtherAlerts` line references re-based), `README.md`, `PHONE-TEST-CHECKLIST.md` A4 and section E.
  - Checked against the code before writing the checklist: a snoozed higher alert stays in charge while the reading is back in range because the no-alert path calls `stopAlert(context, false, true)`, which keeps a running snooze (Notifications.java:226-230, then 277-285 with `AlertType.HigherAlert`). Repeats are gated by the **Smart Snoozing** setting, not Smart Alerting: `trendingToAlertEnd(context, false, …)` at Notifications.java:256 returns early only when `smart_snoozing` is off (lines 303-306); Smart Alerting gates the start of an alert. Both use `BgReading.trendingToAlertEnd`. The checklist names each setting for its own case.
  - Run on the final tree: same command, 83 tests, all pass (`~/xdrip-logs/story5.1-round3-2.log`). Nothing wider was run in this round.
- **Third review round (2026-12-06, appended; tests and docs only, no production code, no mutation runs)**:
  - Correction: the alarm stream under Robolectric has 7 steps, not 15 as the "Exact volumes" note above says (2/3 and 70 % are still the same step, so that note's conclusion stands). With 7 steps falling fast's 0.4 minimum and the low tone's 1/3 are the same step (2), so the volume assertion in `officialFallingFastRightAfterTheLowAlarmsMinuteOneSoundsAtItsNormalVolume` could not tell them apart. Both that test and its switch-off twin now set the alarm stream to its maximum first (helper `alarmStreamAtFullSoFallingFastDiffersFromAThird`), so falling fast's stock volume is the top step, and the helper asserts that this step differs from the step of 1/3 before either test uses it.
  - Docs: D19 and `ALERTS-GUIDE.md` section 6 no longer say official falling fast in the same pass always finds the low tone still loading. The pass runs on the Notifications service thread (`Notifications.java:134`); the tone is created on the main thread (`MediaPlayerCreaterHelper`, `AlertPlayer.java:56-104`) and started from its prepared callback there, while falling fast's check first reads the database (`BgReading.java:2071`). Both outcomes are stated as possible: (a) tone still loading, falling fast's sound plays and nothing vibrates; (b) tone already playing, falling fast is not heard or felt for that drop. The two tests pin (a) and its switch-off twin.
  - Docs: the quiet-step rule is described as it is: the volume is official xDrip's for that moment (the stream as the sounding alarm set it, raised to the alert's minimum), any audible step below it is raised (so above 70 % with "Ascend to medium" is possible), and it covers one order only (the other sound first, the ramp second). D19 also records the known gap: a soundless notification of a third alert can clear the lock while the first tone still plays (`AlertPlayer.java:806`, `810`), and the step then plays at its ramp volume as before this change.
  - Run: `tools/fork/gradle.sh :app:testProdReleaseUnitTest --tests '*AscendingShortDelayPlayerTest'`, 18 tests, all pass (`~/xdrip-logs/story5.1-round4-1.log`). Nothing wider was run.

## Plan Change Log

## Review Triage Log

### 2026-12-06 — Review pass

`review: thorough` is pinned by the project's `CLAUDE.md` (step 4), which overrides bmad-build-auto's default
`quick`: the quick lens ran first, then bmad-code-review's four lenses, all from fresh contexts. Full table
with locations: [review-2026-12-06-bmad-code-review.md](review-2026-12-06-bmad-code-review.md).

- verdicts: 35 findings — high 0, medium 4, low 25, false 6, maybe-false 0
- findings:
  - `[medium]` `[patch]` (quick) Glucose alarm holds upstream's audio priority lock from minute 1, so a lower-ranked alert in the same moment yields two minutes sooner; docs said "never quieter" without limit — no code change (upstream's rule, D8); D19, guide, README reworded; tests `lowAlarmSoundingAtMinuteOneMakesAFallingFastReplayWait`, `lowAlarmVibrateOnlyStepLetsAFallingFastReplaySound`; epic Decision; owner told with the release.
  - `[low]` `[patch]` (quick) "55" low alert under Vibrate only is raised by the switch — kept (louder, sooner); test `legacyLowAlertUnderVibrateOnlyFollowsTheProfileUpstreamGivesIt`; D19, FORK-CHANGES, guide row; epic Decision on REQ-06.
  - `[low]` `[patch]` (quick) FORK-CHANGES section split the older feature's section; stale golden-row sentence — section moved, rows fixed.
  - `[low]` `[patch]` (quick) "Both stay true for the first minute" wrong for upstream's "by 3 minutes" text; guide header — corrected in D19, FORK-CHANGES, guide intro.
  - `[low]` `[patch]` (quick) Checklist E time understated; intro time — corrected.
  - `[low]` `[patch]` (quick) Story Verification table, STATUS.md, MAINTENANCE log, flake note missing — table filled; flake in `deferred-work.md`; STATUS and Log written at finalize.
  - `[false]` `[reject]` (quick) INV-4 not confirmable by inspection — not a defect; full suite log checked and re-run after the fixes.
  - `[low]` `[patch]` (blind-hunter) "55" low alert — same root as above.
  - `[medium]` `[patch]` (blind-hunter) No test of where the minute comes from or of the restart after a snooze — tests `startAlertAndClockTickFollowTheShortRamp`, `startAlertAndClockTickWithTheSwitchOffFollowUpstreamsRamp`, `alertReturningAfterASnoozeStartsAgainFromMinuteZero`, `lateWakeUpPlaysTheStepForTheElapsedTime`. Its sub-claim (33% after 30 s) is false: `ClockTick` plays only after `next_alert_at`.
  - `[low]` `[patch]` (blind-hunter) Wear module ignores the switch, undocumented — stated in D19, FORK-CHANGES, guide.
  - `[low]` `[patch]` (blind-hunter) Hook logs nothing — one debug line when it raises the volume; test `theHookLogsOnlyWhenItRaisesTheVolume`.
  - `[low]` `[patch]` (blind-hunter) FORK-CHANGES section and rows — same root as above.
  - `[low]` `[patch]` (blind-hunter) "Both stay true" — same root as above.
  - `[low]` `[patch]` (blind-hunter) MAINTENANCE Task 1 step 5 does not name the new canary; Log; STATUS — step 5 extended; Log and STATUS at finalize.
  - `[low]` `[patch]` (blind-hunter) Checklist E uses a high alert, ticket says low — checklist explains; ticket texts say "low or high"; epic Decision.
  - `[medium]` `[patch]` (blind-hunter) Checklist E's made-up alert cannot fire at or above the owner's high — range condition added.
  - `[low]` `[patch]` (blind-hunter) Checklist intro, section D, A4 stale — corrected.
  - `[false]` `[reject]` (blind-hunter) Plan front matter and logs incomplete — the review was in progress when the diff was taken; closed by this entry.
  - `[low]` `[defer]` (blind-hunter) Upstream `BlueReaderTest` flake unexplained — looked at (tight packet loop, one packet not processed, unrelated code); recorded in `deferred-work.md`.
  - `[low]` `[patch]` (blind-hunter) Guide intro: commit for line numbers, sections list — corrected.
  - `[low]` `[patch]` (blind-hunter) Guide: fork ramps follow the switch under any profile; no test — sentence added; test `oneMinuteDelayAppliesToTheForkRampsWhateverTheGlucoseProfile`.
  - `[low]` `[patch]` (blind-hunter) `rampVolume` hides a preference read; several reads per sounding — read once in `adjustVolume`, flag passed down.
  - `[low]` `[patch]` (blind-hunter) Player test leaves a media player in the shared player; harness duplicated — player stopped in `@After`; duplication left (the older class has the same shape, a refactor is not a direct fix).
  - `[low]` `[patch]` (edge-case-hunter) Settings change between two reads could give one silent sounding with vibration off — same root as the single-read fix; test `theRuleWithAGivenFlagIgnoresTheStoredSettings`.
  - `[low]` `[patch]` (edge-case-hunter) Notes say 8 tests added to `AscendingOtherAlertsTest`, diff had 7 — corrected in Implementation Notes.
  - `[low]` `[patch]` (verification-gap, other) "55" low alert — same root as above. The lens found no verification gap in E05-REQ-01 … REQ-09.
  - `[medium]` `[patch]` (intent-alignment) Timing surface untested; late replay skips steps — same root as the minute-source tests; late wake-up sentence added to the guide.
  - `[low]` `[patch]` (intent-alignment) "Vibrates at once" not asserted for low/high — test `minuteZeroStillVibratesAndPlaysNoSound`.
  - `[low]` `[patch]` (intent-alignment) Low versus high in the phone check — same root as above.
  - `[false]` `[reject]` (intent-alignment) REQ-04 for other alerts tested against switch-off, not upstream — the fork ramp's quiet start is the owner's earlier choice (D1, D17); this change can only raise it.
  - `[low]` `[patch]` (intent-alignment) "55" low alert — same root as above.
  - `[low]` `[reject]` (intent-alignment) "Greyed out" checked on the XML only — Android applies `android:dependency` itself; the owner sees it in checklist E; a rendered-screen test is more than a direct fix.
  - `[false]` `[reject]` (intent-alignment) Real loudness depends on the phone's volume steps — upstream's unchanged code; checked on the phone.
  - `[false]` `[reject]` (intent-alignment) Upstream texts mention the old timing — left on purpose, documented.
  - `[false]` `[reject]` (intent-alignment) XML hook is a block, not one line — the accepted form of the existing fork checkbox in that file.

### 2026-12-06 — Follow-up review pass

After the first round of fixes: `quick` on the whole change and `edge-case-hunter` on the fixes, fresh
contexts. Full suite on that tree before the pass: BUILD SUCCESSFUL, 1,484 tests, 0 failures
(`~/xdrip-logs/story5.1-full-3.log`).

- verdicts: 14 findings — high 0, medium 4, low 10, false 0, maybe-false 0
- findings:
  - `[medium]` `[patch]` (quick) The fork's missed reading ramp outranks a low/high alarm; a quiet ramp step (33 %, 67 %) sounding while the low alarm's tone plays stops that tone and plays the quieter one; with the switch on those steps come at minutes 1-2 — code: an audible ramp step below stock volume plays at stock volume while another alert's sound is active (`AscendingOtherAlerts.adjustVolume`); tests `quietMissedReadingStepPlaysAtStockVolumeWhileAnotherAlertSounds`, `stepsAtOrAboveStockAndVibrateOnlyStepsAreUnchangedWhileAnotherAlertSounds`, `quietFallingFastStepPlaysAtStockVolumeOverALowerRankedSound`, `quietStepThatReplacesTheLowAlarmSoundPlaysAtStockVolume`; D19.
  - `[medium]` `[patch]` (quick) Checklist E: made-up alert stays quiet while a snooze of the real high alert runs; repeats pause on a reading heading back to range — both added (Smart Alerting for the start, Smart Snoozing for repeats).
  - `[low]` `[patch]` (quick) Debug line reaches the event log only with the extra log tag; reports the value before upstream's cap — line reworded; D19 and FORK-CHANGES say how to see it.
  - `[low]` `[patch]` (quick) Full-suite evidence and mutation check predate the fixes; stale plan sentences — suite re-run (above and after this round); mutation check repeated on the final code (Implementation Notes).
  - `[low]` `[patch]` (quick) STATUS.md, MAINTENANCE Log not in the diff — written at finalize, same commit.
  - `[low]` `[patch]` (edge-case-hunter) Log says "raised to 1.0" where 0.7 is played — same root as the debug line.
  - `[low]` `[patch]` (edge-case-hunter) Log written when nothing is then played — same root as the debug line.
  - `[medium]` `[patch]` (edge-case-hunter) A once-only lower-ranked alert that fires while the minute-1/2 low tone is still loading takes over the sound and no vibration happens — verified, and not rare for official falling fast (same pass, right after the glucose alert). Sound is as official xDrip; the vibration of that one sounding is lost. Upstream's rule, same from minute 3 today; part of the first pass's priority decision. Tests `officialFallingFastRightAfterTheLowAlarmsMinuteOneSoundsAtItsNormalVolume`, `officialFallingFastRightAfterAVibrateOnlyMinuteOneSoundsAtTheSameVolume`; D19; owner told with the release.
  - `[low]` `[patch]` (edge-case-hunter) A higher-ranked official alert sounding during the minute-1/2 low tone takes the alarm volume the low alarm set — upstream's rule; stated in D19.
  - `[low]` `[patch]` (edge-case-hunter) Checklist A4: Test alert does nothing with "Vibrate on alert" off — added.
  - `[low]` `[patch]` (edge-case-hunter) Guide: "they never look at the profile" wrong — reworded.
  - `[low]` `[patch]` (edge-case-hunter) Class comment keeps the unlimited "never quieter" — reworded.
  - `[medium]` `[patch]` (edge-case-hunter, claim) "Waits" is wrong: upstream drops the lower-ranked sound and vibration with no retry — D19, guide, README say "skipped" and what that means for a once-only alert.
  - `[low]` `[patch]` (edge-case-hunter, claim) "Can be checked from the logs" needs the extra log tag — same root as the debug line.

### 2026-12-06 — Third review pass

After the second round of fixes: `edge-case-hunter` on that round, asked to walk every path through the
new quiet-step rule and the sound lock. Full suite on that tree: 1,490 tests, 0 failures
(`~/xdrip-logs/story5.1-full-4.log`).

- verdicts: 7 findings — high 0, medium 1, low 6, false 0, maybe-false 0
- findings:
  - `[low]` `[defer]` (edge-case-hunter) A soundless notification of a third alert clears the sound lock while an earlier alarm's tone still plays; the quiet-step rule then does not fire — upstream clears the lock there; the step plays as it did before this change; known gap in D19, recorded in `deferred-work.md`.
  - `[low]` `[patch]` (edge-case-hunter) Test could not tell falling fast's 0.4 from the low tone's 1/3 (same stream step) — both tests now use a stream setting where the steps differ and assert that first.
  - `[medium]` `[patch]` (edge-case-hunter, claim) "The low tone is always still loading when same-pass falling fast runs" is not certain; if it is already playing, falling fast is dropped for that drop — D19, guide, FORK-CHANGES state both outcomes; owner told with the release.
  - `[low]` `[patch]` (edge-case-hunter, claim) Quiet-step rule "plays at your alarm volume" — corrected: the volume the sounding alarm has set, raised to the alert's minimum.
  - `[low]` `[patch]` (edge-case-hunter, claim) Rule described as raising "33 % or 67 %" — corrected: any audible step below official xDrip's volume, also the 70 % limit.
  - `[low]` `[patch]` (edge-case-hunter, claim) "A quiet tone never takes the place of a louder alarm" covers one order only — corrected.
  - `[low]` `[patch]` (edge-case-hunter, claim) "With no other sound active" — corrected to "while another alert holds the sound lock".

## Design Notes

`shortFrac(m) = (m - SHORT_VIBRATING_MINUTES) / (MAX_ASCENDING_MINUTES - MAX_VIBRATING_MINUTES)` with `SHORT_VIBRATING_MINUTES = 0`: upstream's delay formula moved two minutes earlier, built from upstream's own constants so the canary catches a change. `max(stock, short)` makes "never quieter" true by construction, including negative minutes (clock moved back) and any future upstream formula.

The glucose hook sits before upstream's clamps on purpose: "Ascend to medium" and the Medium profile then cap the result exactly as they cap stock. For other alerts the fork ramp already ignores the Medium profile (D12 F11), so `adjustVolume` re-applies only the to-medium cap after the short delay.

Screen text: title "Delay only 1 minute"; summary says sound starts after 1 minute instead of 3, then louder each minute, needs "Delay Ascending Volume" on, and also applies to the fork's ascending missed reading and falling fast alerts.

## Verification

**Commands:**
- `tools/fork/gradle.sh :app:testProdReleaseUnitTest --tests '*AscendingShortDelay*' --tests '*AscendingOtherAlerts*' --tests '*SettingsDefaultsTest'` -- expected: all pass
- `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest` -- expected: BUILD SUCCESSFUL, 0 failures
- `git grep -n "FORK:" -- app/` -- expected: new hooks present, each in `FORK-CHANGES.md`

## Code Review

### 2026-12-06

Three passes (5 lenses, then 2, then 1), 56 raw findings: 0 high, 9 medium, 41 low, 6 false. 47 patched,
2 deferred, 7 rejected. No finding shows the low or high alarm quieter or later than official xDrip.
Full tables: [review-2026-12-06-bmad-code-review.md](review-2026-12-06-bmad-code-review.md).

- [x] [Review][Patch] Other alerts in the same moment follow upstream's priority rule from minute 1; docs overstated "never quieter" [docs/fork/DECISIONS.md D19]
- [x] [Review][Patch] No test of the alert's own clock or the restart after a snooze [AscendingShortDelayPlayerTest.java]
- [x] [Review][Patch] Checklist E: when the made-up alert stays quiet (reading at or above the real high, a running snooze, a reading heading back to range) [docs/fork/PHONE-TEST-CHECKLIST.md]
- [x] [Review][Patch] Built-in "55" low alert under Vibrate only is raised by the switch [AlertPlayer.java:600]
- [x] [Review][Patch] "Short delay in force" read several times per sounding [AscendingOtherAlerts.java:153]
- [x] [Review][Patch] Hook leaves no log; then its wording and how to see it [AscendingShortDelay.java:54]
- [x] [Review][Patch] A quiet missed reading ramp step could replace a louder low/high tone [AscendingOtherAlerts.java:161]
- [x] [Review][Patch] Same-pass official falling fast: both outcomes stated and one pinned by tests [docs/fork/DECISIONS.md D19]
- [x] [Review][Patch] FORK-CHANGES order and rows, D19 and guide statements, watch app, checklist A4/D/intro, class comment [docs/fork/]
- [x] [Review][Patch] Vibration at minute 0 not asserted; test left a media player behind; weak volume assertion [AscendingShortDelayPlayerTest.java]
- [x] [Review][Patch] Story Verification table, STATUS.md, MAINTENANCE step and Log, test counts [docs/fork/]
- [x] [Review][Defer] Upstream `BlueReaderTest` failed once, passed on every other run [app/src/test/java/com/eveningoutpost/dexdrip/models/BlueReaderTest.java:558] — deferred: pre-existing upstream test, unrelated code
- [x] [Review][Defer] Quiet-step rule does not fire when a third, soundless alert cleared the sound lock [AscendingOtherAlerts.java:161] — deferred: upstream clears the lock; behaviour as before this change

Rejected: INV-4 "not confirmable by inspection" (logs checked, suite re-run three times); plan front
matter incomplete (review was in progress); REQ-04 for other alerts tested against switch-off (the ramp's
quiet start is the owner's earlier choice); "greyed out" checked on the XML only (Android's own
`android:dependency`; owner sees it in checklist E); loudness depends on the phone's volume steps
(upstream's code); upstream texts mention the old timing (left on purpose, documented); XML hook is a
block (the accepted form in that file).

## Auto Run Result

- Status: built
- Summary: New fork switch "Delay only 1 minute" (`fork_delay_ascending_1min`, off by default, needs "Delay Ascending Volume" on). With it on, an Ascending low/high alert vibrates at minute 0 and plays 33 %, 67 %, 100 % at minutes 1, 2, 3 (upstream: 3, 4, 5). The volume is the larger of upstream's and the short ramp, applied before upstream's limits. The fork's missed reading and falling fast ramps follow the same switch. Added during review: a ramp step below upstream's volume plays at upstream's volume while another alert holds the sound lock.
- Files changed:
  - `app/src/main/java/.../utilitymodels/AscendingShortDelay.java` — new: the rule, its switch, one debug line.
  - `app/src/main/java/.../utilitymodels/AlertPlayer.java` — one `// FORK:` line (648) between upstream's formula and its limits.
  - `app/src/main/java/.../utilitymodels/AscendingOtherAlerts.java` — ramps follow the switch; one read per sounding; quiet-step rule.
  - `app/src/main/res/xml/pref_notifications.xml`, `res/values/strings_fork.xml`, `test/resources/settings/defaults-golden.txt` — the switch and its default.
  - `app/src/test/.../AscendingShortDelayTest.java` (14 tests), `AscendingShortDelayPlayerTest.java` (18), `AscendingOtherAlertsTest.java` (+11, 43), `AscendingOtherAlertsPlayerTest.java` (+4, 8).
  - `docs/fork/` DECISIONS (D19), FORK-CHANGES, ALERTS-GUIDE, PHONE-TEST-CHECKLIST (section E), README, MAINTENANCE, STATUS; `CLAUDE.md`; ticket tree; `deferred-work.md`.
- Review findings: 56 raw in three passes; patched 47 (medium 9, low 38), deferred 2 (low), rejected 7 (6 false, 1 low; reasons above). Patched this last pass: medium 1, low 5.
- Follow-up review recommendation: false. The last pass was a follow-up pass and patched no `high`; its one `medium` was a wording correction. The second round's code change (quiet-step rule) was itself reviewed by the third pass.
- Verification: full `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest` on the final tree: BUILD SUCCESSFUL, 1,490 tests, 0 failures, 0 skipped (`~/xdrip-logs/story5.1-full-5.log`); also green after each fix round (`-full-3`, `-full-4`). Mutation check on the final production code: 7 mutations, each caught by 2 to 11 tests (Implementation Notes). `git grep -n "FORK:" -- app/`: the two new hooks (`AlertPlayer.java:648`, `pref_notifications.xml:131`) are in `FORK-CHANGES.md`. `tickets.py trace`: clean.
- Residual risks: (1) Real loudness and timing on the owner's phone are unverified until checklist section E. (2) With the switch on, upstream's priority rule applies at minutes 1 and 2 of a low/high alert: another alert in the same moment may be skipped or play at a different volume, and in the owner's setup (official falling fast) one of the two is not heard and a vibration can be lost for that sounding; the owner is told and chooses whether to turn the switch on. (3) The two deferred items. (4) The watch app keeps the 3-minute delay.
